# 07. Technical Demonstration Script (Junior AAOS Developer -> Senior Developers)

Use this 16-step live walkthrough script when presenting `EV_Dashboard` to senior Android/AAOS engineers. Each step tells you **which file to open**, **what symbol to point at**, **what happens internally**, and **what to say**.

---

## 1. Introduction to EV_Dashboard
* **Open:** `README.md` / `app/build.gradle.kts`
* **Show:** `compileSdk = 37`, `minSdk = 34`, `useLibrary("android.car")`
* **Internally:** Gradle links the platform `android.car` stub library alongside Jetpack Compose and Navigation Compose.
* **Say:** *"EV_Dashboard is a single-activity Android Automotive OS infotainment application built with Kotlin, Jetpack Compose, Material 3, and MVVM. It targets API 34+ and connects directly to AAOS Vehicle HAL telemetry via `android.car` and `CarPropertyManager`."*

## 2. Project Architecture
* **Open:** `app/src/main/java/com/example/ev_dashboard/` project tree & `navigation/AppNavigation.kt`
* **Show:** `AppNavHost`, `Screen` sealed class, `repository/`, `viewmodel/`, `components/`
* **Internally:** Clean separation into UI (`components/`), Navigation (`navigation/`), State (`viewmodel/`), and Vehicle Data (`repository/`).
* **Say:** *"We follow strict unidirectional data flow. Composables never import `android.car`; all VHAL access is isolated inside domain repositories coordinated by `CarRepository`, aggregated in `DashboardViewModel`, and observed as immutable state by our 4 Compose screens."*

## 3. UI and MVVM
* **Open:** `MainActivity.kt` & `viewmodel/DashboardUiState.kt`
* **Show:** `MainActivity.onCreate()`, `val dashboardViewModel: DashboardViewModel = viewModel()`, `DashboardUiState`
* **Internally:** `DashboardViewModel` is scoped to `MainActivity`'s `ViewModelStore` and shared across `TopBarComponent` and all 4 `AppNavHost` destinations so only one `CarRepository` Binder connection is created.
* **Say:** *"Notice we instantiate `DashboardViewModel` once at the `MainActivity` level and pass it into `AppNavHost`. That guarantees `TopBarComponent` and all four tabs share one single `CarService` connection and one immutable `DashboardUiState` source of truth."*

## 4. Car API Integration
* **Open:** `repository/CarRepository.kt`
* **Show:** `val gearRepository`, `speedRepository`, `tyrePressureRepository`, `vehicleCheckRepository`, `environmentRepository`
* **Internally:** `CarRepository` acts as a facade/coordinator over 5 specialized repositories so each VHAL domain stays modular and unit-testable.
* **Say:** *"Instead of putting every VHAL property into one giant class, `CarRepository` manages the shared `Car` connection and delegates property subscriptions to five focused domain repositories."*

## 5. Car Object Initialization
* **Open:** `repository/CarRepository.kt`
* **Show:** `connectToCarService()`
* **Internally:** Calls `Car.createCar(context)` synchronously using `application.applicationContext`, with an asynchronous `Car.createCar(context, serviceConnection)` fallback if `CarService` is still starting.
* **Say:** *"In `connectToCarService()`, we pass `applicationContext`—never an Activity context—to avoid leaks across rotation. We try synchronous `Car.createCar(context)` first for instant AAOS startup, and fall back to `ServiceConnection` if `CarService` isn't ready yet."*

## 6. Car Service Connection
* **Open:** `repository/CarRepository.kt`
* **Show:** `serviceConnection` (`onServiceConnected`, `onServiceDisconnected`) and `connectionLock`
* **Internally:** `synchronized(connectionLock)` and `@Volatile isDisconnected` guard against late asynchronous callbacks arriving after `disconnect()`.
* **Say:** *"Because `onServiceConnected` can arrive asynchronously after a ViewModel is already cleared, we guard connection state with `connectionLock` and an `isDisconnected` flag before initializing `CarPropertyManager`."*

## 7. CarPropertyManager
* **Open:** `repository/CarRepository.kt`
* **Show:** `initializeCarPropertyManager(car)` -> `car.getCarManager(Car.PROPERTY_SERVICE) as? CarPropertyManager`
* **Internally:** Retrieves the Binder proxy to `CarPropertyService` and skips duplicate setup if `carPropertyManager === manager`.
* **Say:** *"Once `Car` is connected, `initializeCarPropertyManager` requests `Car.PROPERTY_SERVICE`, checks for duplicate manager identity, and registers all five domain repositories."*

## 8. Vehicle Property Reading
* **Open:** `repository/SpeedRepository.kt` & `repository/TyrePressureRepository.kt`
* **Show:** `SpeedRepository.register()`, `TyrePressureRepository.isAreaReadable()`
* **Internally:** Repositories first validate `getCarPropertyConfig()`, `areaId in config.areaIds`, `areaAccess`, and `isPropertyAvailable()`, then perform an initial synchronous `getFloatProperty`/`getIntProperty` read.
* **Say:** *"Before reading any property, we don't rely solely on `isPropertyAvailable()`. In `TyrePressureRepository`, `VehicleCheckRepository`, and `EnvironmentRepository`, `isAreaReadable` also verifies property-level and per-area access flags in `CarPropertyConfig`, then performs an initial synchronous read so the UI renders real values immediately."*

## 9. Callback Registration
* **Open:** `repository/TyrePressureRepository.kt`
* **Show:** `subscribeCallbackToProperty()`, `resolveSampleRate()`, `registrationLock`
* **Internally:** Uses `subscribePropertyEvents` on API 35+ (`VANILLA_ICE_CREAM`) and `registerCallback` on API 34, prevents duplicate registrations, and selects `SENSOR_RATE_ONCHANGE` or clamped `SENSOR_RATE_NORMAL` based on `changeMode`.
* **Say:** *"Rather than polling VHAL on a timer, we subscribe event-driven `CarPropertyEventCallback` listeners. On API 35+, we use `subscribePropertyEvents`, and we guard registration with `registrationLock` so callbacks are never registered twice on the same manager."*

## 10. StateFlow and UI Updates
* **Open:** `viewmodel/DashboardViewModel.kt` & `components/dashboard/DashboardComponent.kt`
* **Show:** `init` (`launchIn(viewModelScope)`), `_uiState.update { current.copy(...) }`, and `collectAsState()` in `DashboardComponent`
* **Internally:** Repository callbacks update private `MutableStateFlow`s; `DashboardViewModel` collects them on `viewModelScope` and emits atomic `DashboardUiState` copies; Compose snapshot state invalidates only the cards reading changed fields.
* **Say:** *"Each repository exposes read-only `StateFlow`. `DashboardViewModel` collects those flows in `viewModelScope`, computes composite flags like `isTyresOk` and `vehicleHealthStatus`, and updates `_uiState` atomically. In Compose, `collectAsState()` ensures only affected cards like `CurrentSpeedCard` recompose."*

## 11. Gear Integration
* **Open:** `repository/GearRepository.kt`
* **Show:** `gearCallback`, `mapRawToDriveMode()`, `setGear()`
* **Internally:** Subscribes to both `CURRENT_GEAR` and `GEAR_SELECTION`. `setGear()` checks `config.access` (`WRITE` or `READ_WRITE`) before calling `setProperty()`.
* **Say:** *"In standard AAOS, `CURRENT_GEAR` and `GEAR_SELECTION` are `READ_ONLY`. Even though tapping the gear pill invokes `cycleDriveMode()` -> `setGear()`, `GearRepository` checks `CarPropertyConfig.access` first, logs a warning if read-only, and never fakes local UI state on a failed or disallowed write."*

## 12. Tyre Pressure Integration
* **Open:** `repository/TyrePressureRepository.kt` & `components/status/VehicleStatusComponent.kt`
* **Show:** `WHEEL_AREAS`, `TIRE_PRESSURE`, `TIRE_PRESSURE_DISPLAY_UNITS`, `CRITICALLY_LOW_TIRE_PRESSURE`, `TyrePressureCard`
* **Internally:** Maps 4 `VehicleAreaWheel` constants to 4 independent `StateFlow<TyrePressureData>`s, converts kPa according to vehicle display units (PSI/kPa/bar), and flags critical low pressure in red.
* **Say:** *"`TyrePressureRepository` tracks four separate `VehicleAreaWheel` areas, dynamically respects `TIRE_PRESSURE_DISPLAY_UNITS`, evaluates `CRITICALLY_LOW_TIRE_PRESSURE`, and turns individual tyre tiles red—while also feeding `isTyresOk` back to the main Dashboard's `VehicleHealthCard`."*

## 13. Battery and Trip Screens
* **Open:** `components/battery/BatteryComponent.kt`, `ChargingLimitCard.kt`, `components/trip/TripComponent.kt`, `viewmodel/DashboardUiState.kt`
* **Show:** `DashboardUiState` default values + `updateChargingLimit()`
* **Internally:** Explicitly acknowledge what is **not** VHAL-wired yet.
* **Say:** *"To be completely transparent about project boundaries: Battery SoC, charging connection status, and Trip analytics are currently backed by static defaults in `DashboardUiState`, while `ChargingLimitCard`'s 48dp AAOS stepper buttons update `chargingLimitPercent` locally in `DashboardViewModel`. They are structurally ready for future `EV_BATTERY_LEVEL` and odometer VHAL integration."*

## 14. Permissions and Privileged Access
* **Open:** `app/src/main/AndroidManifest.xml`
* **Show:** `<uses-permission>` declarations & `distractionOptimized="true"`
* **Internally:** `CarService` enforces permission protection levels at IPC time regardless of manifest declarations.
* **Say:** *"Declaring a permission in `AndroidManifest.xml` does not automatically grant it. Normal permissions like `CAR_SPEED` and `CAR_EXTERIOR_ENVIRONMENT` work in a standard APK, whereas privileged ones like `CONTROL_CAR_POWERTRAIN` or `CONTROL_CAR_DOORS` require a platform-signed `/system/priv-app` build. Every repository wraps reads/subscriptions in `SecurityException` handlers so missing privileged permissions degrade gracefully."*

## 15. VHAL Communication
* **Open:** `repository/EnvironmentRepository.kt` & `TopBarComponent.kt`
* **Show:** `ENV_OUTSIDE_TEMPERATURE` -> `outsideTemperatureText` -> `rememberLiveTopBarStatus`
* **Internally:** When ADB or the AAOS Emulator updates VHAL (`cmd car_service set-property-value`), `CarService` notifies `EnvironmentRepository` -> `DashboardViewModel` -> `TopBarComponent`, updating `"--°C"` to e.g. `"24°C"` alongside live `BroadcastReceiver` time and `ConnectivityManager` network status.
* **Say:** *"When we inject an ambient temperature change via Emulator Extended Controls or `adb shell cmd car_service`, the update travels from VHAL through `CarService`, Binder IPC, `EnvironmentRepository`, `DashboardViewModel`, and right into `TopBarComponent` in real time."*

## 16. Object Lifecycle and Cleanup
* **Open:** `viewmodel/DashboardViewModel.kt` (`onCleared`) & `repository/CarRepository.kt` (`disconnect`)
* **Show:** `onCleared()` -> `carRepository.disconnect()` -> `unregisterAllRepositories()` -> `carInstance?.disconnect()`
* **Internally:** Cancels `viewModelScope`, unregisters all 5 `CarPropertyEventCallback` handles from `CarPropertyManager`, disconnects the `Car` Binder session, and nulls references.
* **Say:** *"Because anonymous `CarPropertyEventCallback` objects capture their enclosing repository, leaving them registered would leak memory via `CarPropertyManager`. When `MainActivity` finishes permanently, `onCleared()` cancels `viewModelScope` and calls `carRepository.disconnect()`, unregistering every callback before disconnecting `Car`."*
