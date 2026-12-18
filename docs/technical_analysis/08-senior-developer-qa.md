# 08. Senior Developer Questions & Answers (38 Q&As)

> **Labeling Standard:** Answers explicitly state how `EV_Dashboard` implements a concept today, and mark any unimplemented or general AAOS behavior as **[Theoretical / Not Implemented in EV_Dashboard]**.

---

### 1. What is the overall architecture of EV_Dashboard?
It is a single-activity MVVM app (`MainActivity` -> Compose UI screens -> `DashboardViewModel` -> `CarRepository` -> 5 domain repositories -> `android.car.CarPropertyManager`). All 4 screens share one `DashboardViewModel` instance scoped to `MainActivity`.

### 2. Why did you create `CarRepository` plus 5 separate domain repositories instead of one repository?
Putting 14 VHAL properties, wheel-area logic, unit conversions, and vehicle-check aggregations in one class would create a god-object. Splitting `GearRepository`, `SpeedRepository`, `TyrePressureRepository`, `VehicleCheckRepository`, and `EnvironmentRepository` keeps each domain focused, readable, and independently unit-testable in JVM tests (`app/src/test`).

### 3. Why does `DashboardViewModel` extend `AndroidViewModel` instead of `ViewModel`?
Because `Car.createCar(context)` requires an Android `Context` to bind to `CarService`. Extending `AndroidViewModel` gives access to `application.applicationContext` without passing an `Activity` reference into the ViewModel.

### 4. What happens if you pass an `Activity` `Context` to `Car.createCar()` instead of `applicationContext`?
Because `DashboardViewModel` outlives `MainActivity` across configuration changes, holding an `Activity` context inside `CarRepository` or `Car` would leak the destroyed `MainActivity` and its entire view hierarchy. Passing `application.applicationContext` avoids this leak.

### 5. Explain how `Car.createCar(context)` works vs `Car.createCar(context, serviceConnection)`.
In `CarRepository.connectToCarService()`, `Car.createCar(context)` tries to connect synchronously to `CarService` (fast when `CarService` is already booted). If it returns `null`, `CarRepository` falls back to `Car.createCar(context, serviceConnection)`, which binds asynchronously and delivers readiness via `ServiceConnection.onServiceConnected()`.

### 6. What is the role of `CarService` in Android Automotive OS?
`CarService` (`com.android.car`) is a privileged system service running in its own process. It acts as the security gatekeeper and broker between apps (`CarPropertyManager`) and the native Vehicle HAL (`IVehicle`), enforcing permissions and caching/multiplexing property subscriptions.

### 7. What is VHAL and can an Android app communicate with it directly?
VHAL (Vehicle Hardware Abstraction Layer) is the native AIDL/HIDL HAL interface bridging Android to vehicle ECUs/CAN buses (or the emulator's simulated sensors). Standard Android apps **never** call VHAL directly; they communicate via `CarPropertyManager` -> Binder IPC -> `CarService` -> VHAL.

### 8. What is `CarPropertyManager` and how does `EV_Dashboard` obtain it?
`CarPropertyManager` is the framework API used to query configs, read/write vehicle properties, and subscribe to property events. `CarRepository.initializeCarPropertyManager(car)` retrieves it via `car.getCarManager(Car.PROPERTY_SERVICE) as? CarPropertyManager`.

### 9. What are `VehiclePropertyIds` and how are area IDs encoded or used?
`VehiclePropertyIds` are unique integer constants representing vehicle signals (e.g., `PERF_VEHICLE_SPEED = 0x11600207`). Properties are scoped to areas: `VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL` (`0`) for whole-vehicle metrics like speed, or specific area bitmasks like `VehicleAreaWheel` (`WHEEL_LEFT_FRONT`, etc.) for tyres and `DOOR`/`WINDOW`/`SEAT` areas for body checks.

### 10. What is `CarPropertyValue<*>` and how long does it live in `EV_Dashboard`?
`CarPropertyValue<*>` is the immutable-like wrapper delivered to `onChangeEvent(event)` containing `propertyId`, `areaId`, `status` (`propertyStatus` on API 35+), `timestamp`, and `value`. It is ephemeral: repositories extract and convert its fields immediately without caching the `CarPropertyValue` object itself.

### 11. Why does `EV_Dashboard` use callbacks (`registerCallback`/`subscribePropertyEvents`) instead of polling?
Polling `getProperty()` on a timer wastes CPU/Binder IPC and adds latency. Event-driven callbacks let `CarService` push updates only when VHAL values change (or at the negotiated sample rate for continuous properties like speed).

### 12. Why do `TyrePressureRepository` and `EnvironmentRepository` check `Build.VERSION.SDK_INT >= VANILLA_ICE_CREAM`?
In Android 15 (API 35, `VANILLA_ICE_CREAM`), `registerCallback`, `unregisterCallback`, and `CarPropertyValue.status` were deprecated in favor of `subscribePropertyEvents`, `unsubscribePropertyEvents`, and `propertyStatus`. Those two repositories support both API 34 and API 35+ cleanly. (Note: `GearRepository`, `SpeedRepository`, and `VehicleCheckRepository` still use `registerCallback` directly.)

### 13. Why does `SpeedRepository` convert `PERF_VEHICLE_SPEED` by multiplying by `3.6f`?
AAOS VHAL specifies `PERF_VEHICLE_SPEED` in SI units: meters per second (`m/s`). Multiplying by `3.6f` (`3600 seconds / 1000 meters`) and calling `roundToInt()` converts `m/s` to `km/h`, with a guard returning `0` for negative or `NaN` values.

### 14. Explain `CURRENT_GEAR` vs `GEAR_SELECTION` in `GearRepository`.
`CURRENT_GEAR` (`0x11400401`) reports the actual engaged transmission gear, whereas `GEAR_SELECTION` (`0x11400400`) reports the driver's shift lever position. `GearRepository` reads `CURRENT_GEAR` first (falling back to `GEAR_SELECTION`) and listens to both callbacks, mapping AOSP `VehicleGear` ints (`4=PARK`, `2=REVERSE`, `1=NEUTRAL`, `8/16/32/64/128=DRIVE`) to `DriveMode`.

### 15. Why doesn't tapping the gear pill change the gear on a standard AAOS emulator?
Because in standard AOSP AAOS, `GEAR_SELECTION` and `CURRENT_GEAR` have `READ_ONLY` access. `GearRepository.setGear()` explicitly checks `CarPropertyConfig.access` (`WRITE` or `READ_WRITE`); when it sees `READ_ONLY`, it logs a warning and returns without calling `setProperty()` and without faking local state.

### 16. How does `TyrePressureRepository` convert pressure units and handle display units?
VHAL `TIRE_PRESSURE` always arrives in kilopascals (`kPa`). `TyrePressureRepository` also subscribes to `TIRE_PRESSURE_DISPLAY_UNITS`, storing `currentDisplayUnit` (`PSI`, `KILOPASCAL`, or `BAR`) and formatting via `formatPressureText()` (e.g., `kPa * 0.145038f` for PSI, `kPa * 0.01f` for bar).

### 17. How does `TyrePressureRepository` prevent duplicate callback registrations?
It uses `registrationLock`, `@Volatile isCallbackRegistered`, and `registeredPropertyIds`. If `register(manager)` is called again with the exact same `CarPropertyManager` (`===`), it ignores the call. If a *different* manager is passed, it calls `unregisterInternal()` first.

### 18. Why isn't `isPropertyAvailable()` alone enough before reading a VHAL property?
`isPropertyAvailable()` only tells you whether a sensor is currently reporting `STATUS_AVAILABLE`; it does not tell you whether the property or specific `areaId` allows `READ` vs `WRITE` access. That is why `isAreaReadable()` in `TyrePressureRepository`, `VehicleCheckRepository`, and `EnvironmentRepository` checks `areaId in config.areaIds`, `config.getAreaIdConfig(areaId)?.access ?: config.access`, and `isPropertyAvailable()`.

### 19. How does `EV_Dashboard` handle `CarPropertyValue` unavailability or error events?
In `TyrePressureRepository` and `EnvironmentRepository`, if `status != CarPropertyValue.STATUS_AVAILABLE` or a value is invalid/NaN/out-of-range, they reset the exposed state to `"--"` or `null` (`"--°C"` in UI). Every callback also overrides `onErrorEvent(...)` to log the hex property ID and area ID.

### 20. Why do `StateFlow` and `MutableStateFlow` fit MVVM in Jetpack Compose?
`StateFlow` is a hot, conflated flow that always has a current value (matching Compose's need for synchronous initial state). Keeping `MutableStateFlow` `private` and exposing `.asStateFlow()` enforces encapsulation so UI layers can only observe state and cannot mutate it directly.

### 21. Why does `DashboardViewModel` use `_uiState.update { current -> current.copy(...) }` instead of `_uiState.value = _uiState.value.copy(...)`?
`MutableStateFlow.update` uses an atomic compare-and-set (CAS) loop. If two repository flows emit concurrently, `.update` guarantees neither update is overwritten by a stale `current` snapshot.

### 22. Does `EV_Dashboard` use `collectAsStateWithLifecycle()`?
No. All screens and `MainActivity` currently use `androidx.compose.runtime.collectAsState()`. **[Theoretical / Improvement]:** Switching to `collectAsStateWithLifecycle()` from `androidx.lifecycle.compose` would pause flow collection automatically when the Activity reaches `ON_STOP` (e.g., when another full-screen app covers the dashboard).

### 23. How does Compose recomposition behave when `speedKmh` updates 10 times a second?
`DashboardViewModel` emits a new `DashboardUiState` copy with only `speedKmh` changed. Compose compares arguments passed to each child card: `CurrentSpeedCard` receives a new `speed` and recomposes, while `CurrentBatteryCard`, `TripCard`, and `VehicleHealthCard` receive identical parameters and are skipped.

### 24. What happens to `DashboardViewModel` and `CarRepository` during Activity recreation (e.g., screen rotation)?
`MainActivity` is destroyed and recreated, running `TopBarComponent`'s `DisposableEffect.onDispose` and re-creating `NavHostController` via `rememberSaveable`. Meanwhile, `DashboardViewModel` survives in `ViewModelStore`, keeping `CarRepository`, `Car`, `CarPropertyManager`, and all 5 VHAL callback registrations uninterrupted.

### 25. Which coroutine scope and dispatcher does `EV_Dashboard` use, and are background `Dispatchers.IO` threads used?
`DashboardViewModel` uses `viewModelScope` (`SupervisorJob() + Dispatchers.Main.immediate`) with 9 `.onEach { ... }.launchIn(viewModelScope)` collectors. `Dispatchers.IO` and `suspend` functions are **not** used anywhere in the project; `CarPropertyManager` delivers callbacks on the main looper because `Car.createCar(context)` was called without a custom `Handler`.

### 26. When are the coroutines in `DashboardViewModel` cancelled?
When `MainActivity` finishes permanently, `ViewModelStore.clear()` cancels `viewModelScope` and invokes `DashboardViewModel.onCleared()`, cancelling all 9 flow collection jobs simultaneously.

### 27. How does `EV_Dashboard` prevent memory leaks from `CarPropertyEventCallback` and system listeners?
1) `CarRepository` receives `applicationContext` instead of `Activity`. 2) `DashboardViewModel.onCleared()` calls `carRepository.disconnect()`, which calls `unregister()` on all 5 repositories before `carInstance?.disconnect()`. 3) `TopBarComponent` unregisters its `BroadcastReceiver` and `ConnectivityManager.NetworkCallback` inside `DisposableEffect`'s `onDispose`.

### 28. Who owns the lifecycle of `Car`, `CarPropertyManager`, `DashboardUiState`, and `NavHostController`?
`DashboardViewModel` owns `CarRepository` (which manages `Car` and `CarPropertyManager` connections) and `DashboardUiState`. AndroidX `ViewModelStore` owns `DashboardViewModel`. `MainActivity`'s Compose `Composition` owns `NavHostController` (persisted via `rememberSaveable`).

### 29. What happens if `CarService` disconnects unexpectedly at runtime?
`CarRepository.serviceConnection.onServiceDisconnected()` runs under `connectionLock`, unregisters all 5 domain repositories, and nulls `carPropertyManager`. **Gap in current implementation:** Automatic reconnection / exponential backoff retry is **not implemented**; reconnecting would require restarting the app/ViewModel.

### 30. What is the difference between `normal` and `signature|privileged` permissions in AAOS?
`normal` car permissions (e.g., `CAR_POWERTRAIN`, `CAR_EXTERIOR_ENVIRONMENT`, `CAR_EXTERIOR_LIGHTS`) are granted at install time to any app declaring them. `signature|privileged` permissions (e.g., `CONTROL_CAR_POWERTRAIN`, `CONTROL_CAR_DOORS`, `CONTROL_CAR_SEATS`) are **never** granted to regular `/data/app` APKs—they require platform signing and installation under `/system/priv-app` with a privapp-permissions allowlist.

### 31. Why does `VehicleCheckRepository` catch `SecurityException` on some properties?
Because `EV_Dashboard` installs as a normal debug APK, while `DOOR_POS`/`DOOR_LOCK` (`CONTROL_CAR_DOORS`) and `SEAT_BELT_BUCKLED` (`CONTROL_CAR_SEATS`) are privileged, and `WINDOW_POS`/`BRAKE_PEDAL_COMPRESSION_PERCENTAGE` lack corresponding permissions in `AndroidManifest.xml`. Catching `SecurityException` ensures the app degrades gracefully using default values instead of crashing.

### 32. What does `distractionOptimized="true"` in `AndroidManifest.xml` do?
It tells AAOS's `CarPackageManager` / UX Restrictions system that `MainActivity` is safe to remain visible while the vehicle is driving (`D`), rather than being blocked by the driving-lockout overlay. **[Theoretical]:** Runtime `CarUxRestrictionsManager` observation is not yet wired in `EV_Dashboard`.

### 33. Are Battery and Charging screens reading real VHAL data?
No. Currently `batteryPercent`, `estimatedRangeKm`, `chargingStatus`, and `isConnected` are static defaults in `DashboardUiState`. Only `chargingLimitPercent` is interactive, updated locally in `DashboardViewModel.updateChargingLimit()` via `ChargingLimitCard`'s `-`/`+` buttons. **[Theoretical]:** Real integration would observe `EV_BATTERY_LEVEL`, `INFO_EV_BATTERY_CAPACITY`, and `EV_CHARGE_PORT_CONNECTED` with `CAR_ENERGY` / `CAR_ENERGY_PORTS`.

### 34. How is HVAC implemented in `EV_Dashboard`?
**HVAC is NOT implemented in `EV_Dashboard`** (no `HVAC_AC_ON`, `HVAC_TEMPERATURE_SET`, repository, or UI controls exist). **[Theoretical]:** In AAOS, HVAC properties use zone/seat area IDs (`VEHICLE_AREA_TYPE_SEAT`), `Float`/`Boolean`/`Int` types, and require privileged `android.car.permission.CONTROL_CAR_CLIMATE`.

### 35. How does `TopBarComponent` update time and network status without a ViewModel?
`rememberLiveTopBarStatus` in `TopBarComponent.kt` uses two `DisposableEffect` blocks: one registers a `BroadcastReceiver` for `ACTION_TIME_TICK` / `TIME_CHANGED` / `TIMEZONE_CHANGED`, and one registers a `ConnectivityManager.NetworkCallback` (`Wi-Fi`, `LTE`, `ETH`, `Offline`). Only `outsideTemperatureText` comes from `DashboardViewModel`.

### 36. What is the difference between `StatusComponent` and `VehicleStatusScreen`?
`VehicleStatusScreen` (in `VehicleStatusComponent.kt`) is the actual destination used in `AppNavHost` for `Screen.Status`. `StatusComponent` (in `StatusComponent.kt`) is simply a legacy 1-line wrapper delegating to `VehicleStatusScreen`.

### 37. How are `Repository` unit tests able to run on the JVM without an Android device or Robolectric?
The pure helper methods (`mapRawToDriveMode`, `convertMsToKmh`, `formatPressureText`, `isCriticallyLowPressure`, `evaluateDoorsLocked`, `formatTemperatureText`) contain no Android framework calls, and `EnvironmentRepository`, `TyrePressureRepository`, and `VehicleCheckRepository` wrap `android.util.Log` calls in `try { Log.d(...) } catch (_: RuntimeException) {}` so unmocked JVM tests don't crash with `"Method d in android.util.Log not mocked"`.

### 38. Why does `TyrePressureRepository` track `latestPressuresKpa` and `criticalLowThresholdsKpa` in `ConcurrentHashMap`s?
Because `TIRE_PRESSURE`, `CRITICALLY_LOW_TIRE_PRESSURE`, and `TIRE_PRESSURE_DISPLAY_UNITS` arrive as **independent** VHAL events. Storing raw kPa readings and per-wheel thresholds in `ConcurrentHashMap` allows `refreshWheelState(areaId)` or `refreshAllWheelStates()` to re-format PSI/kPa/bar and re-evaluate critical warnings immediately whenever *any* of the three properties updates.
