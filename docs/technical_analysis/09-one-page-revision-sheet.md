# 09. One-Page Technical Revision Sheet — EV_Dashboard

## 1. Identity & Stack
* **App:** `com.example.ev_dashboard` | **Platform:** AAOS (API 34 min / 37 target & compile)
* **Stack:** Kotlin `2.2.10` • Jetpack Compose (BOM `2026.02.01`) • Material 3 (`1.4.0`) • Navigation Compose (`2.8.8`) • `useLibrary("android.car")`
* **Architecture:** Single-Activity (`MainActivity`) -> 4-Screen `AppNavHost` -> Shared `DashboardViewModel` (`AndroidViewModel`) -> `CarRepository` -> 5 Domain Repositories -> `CarPropertyManager` -> `CarService` -> `VHAL` -> ECUs.

---

## 2. Core Object Ownership & Lifecycle
* **`MainActivity`:** OS-created; recreated on config changes; hosts `Scaffold` (`TopBarComponent`, `BottomBarComponent`, `AppNavHost`).
* **`DashboardViewModel`:** Retained in `ViewModelStore` across rotation; owns `CarRepository(applicationContext)`, `_uiState`, and 9 `viewModelScope` flow collectors; `onCleared()` cancels `viewModelScope` and calls `carRepository.disconnect()`.
* **`CarRepository`:** Connects `Car.createCar(context)` (sync) -> fallback `Car.createCar(context, serviceConnection)` (async) -> `car.getCarManager(Car.PROPERTY_SERVICE)`; registers/unregisters 5 domain repositories; `disconnect()` unregisters all callbacks before `carInstance?.disconnect()`.
* **`CarPropertyValue<*>`:** Ephemeral framework payload in `onChangeEvent` (converted immediately, never cached).
* **Compose Collectors:** `collectAsState()` (Composition-scoped; `collectAsStateWithLifecycle()` is not used). `TopBarComponent` uses `DisposableEffect` for `BroadcastReceiver` (time) and `ConnectivityManager.NetworkCallback` (network).

---

## 3. VHAL Integration Reality Check

| Domain | Repo | Properties (`VehiclePropertyIds`) | Units / Transform | Status |
| :--- | :--- | :--- | :--- | :--- |
| **Speed** | `SpeedRepository` | `PERF_VEHICLE_SPEED` (`0x11600207`) | `Float` m/s × `3.6f` -> `Int` km/h | **Live VHAL** |
| **Gear** | `GearRepository` | `CURRENT_GEAR` (`0x11400401`), `GEAR_SELECTION` (`0x11400400`) | `Int` `VehicleGear` -> `DriveMode` (`P/R/N/D`) | **Live Read** (`setGear` guarded by `READ_ONLY`) |
| **Tyres** | `TyrePressureRepository` | `TIRE_PRESSURE` (`0x17600309`), `TIRE_PRESSURE_DISPLAY_UNITS` (`0x11400602`), `CRITICALLY_LOW_TIRE_PRESSURE` (`0x1760030A`) | `Float` kPa -> PSI/kPa/bar across 4 `VehicleAreaWheel`s | **Live VHAL** (API 35+ & dup-guard) |
| **Vehicle Check** | `VehicleCheckRepository` | `DOOR_POS`, `DOOR_LOCK`, `WINDOW_POS`, `HEADLIGHTS_STATE`, `SEAT_BELT_BUCKLED`, `PARKING_BRAKE_ON`, `BRAKE_PEDAL_COMPRESSION_PERCENTAGE` | Aggregated `items` + `isDoorsLocked` | **Live VHAL** (privileged props degrade safely) |
| **Environment** | `EnvironmentRepository` | `ENV_OUTSIDE_TEMPERATURE` (`0x11600703`) | `Float` °C -> `"24°C"` / `"--°C"` | **Live VHAL** (API 35+ & `isAreaReadable`) |
| **Battery / Charging** | *None* | *None* | Defaults in `DashboardUiState` (`85%`, `320 km`, `"Not connected"`, local `50–100%` limit stepper) | **Static / Local UI** |
| **Trips** | *None* | *None* | Defaults in `DashboardUiState` / `SampleTripData` | **Static UI** |
| **HVAC** | *None* | *None* | Not implemented | **Not Implemented** |

---

## 4. Essential Rules & Talking Points
1. **Sync Initial Read + Event-Driven Callbacks:** Repositories validate `CarPropertyConfig` + `areaAccess` + `isPropertyAvailable()`, read initial state synchronously, then subscribe to `onChangeEvent` (API 35+ `subscribePropertyEvents` / API 34 `registerCallback`).
2. **Thread Model:** `viewModelScope` runs on `Dispatchers.Main.immediate`; `CarPropertyManager` dispatches callbacks on Main Looper (no `Dispatchers.IO` or `suspend` functions used).
3. **Safety-First Gear Handling:** Standard AAOS gear properties are `READ_ONLY`; `GearRepository.setGear()` never fakes local UI state if `config.access` is not writable.
4. **Permissions:** Normal APK in `/data/app` gets normal car permissions (`CAR_SPEED`, `CAR_POWERTRAIN`, `CAR_EXTERIOR_ENVIRONMENT`, `CAR_EXTERIOR_LIGHTS`) but **not** `signature|privileged` permissions (`CONTROL_CAR_DOORS`, `CONTROL_CAR_SEATS`, `CONTROL_CAR_POWERTRAIN`).
5. **Known Gaps:** No battery/trip/HVAC VHAL wiring, no `CarService` auto-reconnect, no `collectAsStateWithLifecycle()`, and `res/values/strings.xml` only holds `app_name` (UI labels are hardcoded in Composables).
