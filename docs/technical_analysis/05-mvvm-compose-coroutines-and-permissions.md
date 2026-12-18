# 05. MVVM, Compose Data Flow, Coroutines & Permissions

---

## 1. MVVM and Jetpack Compose Data Flow

### How Layers Connect
1. **ViewModel Creation & Sharing:** [`MainActivity.onCreate`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/MainActivity.kt#L38) obtains a single `DashboardViewModel` via `val dashboardViewModel: DashboardViewModel = viewModel()`. That exact instance is observed in `MainActivity` (for `TopBarComponent`) and passed into [`AppNavHost`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/navigation/AppNavigation.kt#L16) -> each of the 4 destination screens.
2. **Repository Access:** `DashboardViewModel` instantiates and holds a private `CarRepository(application.applicationContext)` and accesses its 5 domain repositories (`gearRepository`, `speedRepository`, `tyrePressureRepository`, `vehicleCheckRepository`, `environmentRepository`). Screens never touch repositories directly.
3. **Why `StateFlow` Is Used:**
   - Always holds a current state value (required by Compose UI).
   - Conflates rapid updates and replays the latest state immediately on screen navigation or Activity recreation.
   - `MutableStateFlow` stays `private` inside repositories and `DashboardViewModel`; external consumers only see read-only `StateFlow` via `.asStateFlow()`.
   - Updates in `DashboardViewModel` use atomic `_uiState.update { current -> current.copy(...) }` to avoid lost-update races.
4. **Collection in Compose (`collectAsState` vs `collectAsStateWithLifecycle`):**
   - **Actual Implementation:** `MainActivity`, `DashboardComponent`, `BatteryComponent`, `TripComponent`, and `VehicleStatusScreen` all call `viewModel.uiState.collectAsState()`.
   - **Important Nuance:** `collectAsStateWithLifecycle()` (from `androidx.lifecycle.compose`) is **NOT currently used** in `EV_Dashboard` (and `lifecycle-runtime-compose` is not in `libs.versions.toml`). Therefore, Compose keeps collecting `uiState` as long as the composable is in the composition tree, rather than pausing collection at `ON_STOP`.

### Diagram 1: Vehicle Data -> UI Flow

```mermaid
flowchart LR
    VHAL["VHAL / ECU Sensor Change"] -->|"HAL Event"| CS["CarService"]
    CS -->|"Binder IPC"| CPM["CarPropertyManager"]
    CPM -->|"onChangeEvent(CarPropertyValue)"| CB["Repository CarPropertyEventCallback"]
    CB -->|"convert & validate"| MSF["Repository MutableStateFlow._value"]
    MSF -->|"StateFlow"| COL["DashboardViewModel: .onEach { _uiState.update { copy(...) } }.launchIn(viewModelScope)"]
    COL -->|"StateFlow<DashboardUiState>"| CAS["Screen / MainActivity: viewModel.uiState.collectAsState()"]
    CAS -->|"Snapshot Read"| REC["Compose Recomposition of Leaf Cards (CurrentSpeedCard, VehicleHealthCard, etc.)"]
```

### Diagram 2: UI Interaction -> Vehicle Property / ViewModel Flow

```mermaid
flowchart LR
    subgraph GEAR["Gear Pill Interaction (VHAL-Backed Path)"]
        TAP1["User taps Gear Pill in CurrentSpeedCard"] -->|"onButtonClick"| VM1["DashboardViewModel.cycleDriveMode()"]
        VM1 -->|"setGear(nextMode)"| CR1["CarRepository.setGear() -> GearRepository.setGear()"]
        CR1 -->|"Check config.access"| CHK{"Is GEAR_SELECTION Writable?"}
        CHK -->|"NO (READ_ONLY in AOSP)"| LOG["Log warning & return (UI unchanged)"]
        CHK -->|"YES (OEM Writable)"| SET["CarPropertyManager.setProperty(GEAR_SELECTION, rawCode)"]
        SET -->|"Binder -> CarService -> VHAL"| ACK["VHAL updates & fires onChangeEvent -> UI updates"]
    end

    subgraph LIMIT["Charging Limit Stepper (Local ViewModel Path)"]
        TAP2["User taps - / + in ChargingLimitCard"] -->|"onLimitChange(newLimit)"| VM2["DashboardViewModel.updateChargingLimit(limit)"]
        VM2 -->|"_uiState.update { copy(chargingLimitPercent = limit.coerceIn(50, 100)) }"| UI2["ChargingLimitCard recomposes bar & %"]
    end
```

---

## 2. Kotlin Coroutines and Threading Analysis

### What Is Actually Implemented
A codebase scan of `app/src` confirms the **exact** coroutine constructs in use:
* **`viewModelScope` + `flow.onEach { ... }.launchIn(viewModelScope)`:** Used 9 times inside [`DashboardViewModel.init`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/viewmodel/DashboardViewModel.kt#L27-L76) to collect:
  1. `carRepository.currentGear`
  2. `carRepository.currentSpeedKmh`
  3. `carRepository.tyrePressureRepository.frontLeft`
  4. `carRepository.tyrePressureRepository.frontRight`
  5. `carRepository.tyrePressureRepository.rearLeft`
  6. `carRepository.tyrePressureRepository.rearRight`
  7. `carRepository.vehicleCheckRepository.items`
  8. `carRepository.vehicleCheckRepository.isDoorsLocked`
  9. `carRepository.outsideTemperatureCelsius`
* **Compose `collectAsState()`:** Internally launches a coroutine inside Compose's `Recomposer` scope (`AndroidUiDispatcher.Main`) to collect `DashboardViewModel.uiState`.

### What Is NOT Used (Important Factual Distinction)
* **`Dispatchers.IO` / `Dispatchers.Default`:** Not used anywhere in `EV_Dashboard`.
* **`suspend` functions / `async` / `await`:** Not used in repositories or `DashboardViewModel`.
* **`collectAsStateWithLifecycle()`:** Not used (standard `collectAsState()` is used).

### Threading Contract & Lifecycle Details
1. **Which Scope & Dispatcher?** `viewModelScope` uses `SupervisorJob() + Dispatchers.Main.immediate`. All 9 `.launchIn(viewModelScope)` coroutines run on the main thread, doing only lightweight state copying (`_uiState.update { ... }`) and simple formatting/boolean checks.
2. **Where Does `CarPropertyManager` Run?**
   - `CarRepository` calls `Car.createCar(context)` without passing a custom `Handler` (`Car.createCar(context, serviceConnection, handler)`). By Android Car API contract, when no `Handler` is supplied, `CarPropertyManager` dispatches `CarPropertyEventCallback.onChangeEvent` / `onErrorEvent` on the **Main Looper thread**.
   - `MutableStateFlow.value = ...` is thread-safe anyway, so even if a callback arrived on a Binder/worker thread, `StateFlow` safely handles concurrent writes.
   - Synchronous initial `getProperty`/`getIntProperty`/`getFloatProperty` calls inside `register(manager)` execute synchronously during `DashboardViewModel` creation on the caller thread (Main thread when `viewModel()` initializes in `MainActivity.onCreate`). While fast for cached/local VHAL values, heavy blocking HAL reads in future features could benefit from `Dispatchers.IO`.
3. **Cancellation & Memory Leaks:**
   - Each `.launchIn(viewModelScope)` creates a child `Job` under `viewModelScope`.
   - When `DashboardViewModel` is cleared (`onCleared()`), `viewModelScope` is cancelled automatically by AndroidX `ViewModel`, terminating all 9 flow collection jobs immediately.
   - Because `CarRepository` receives `application.applicationContext` (never an `Activity`) and `DashboardViewModel.onCleared()` calls `carRepository.disconnect()` (unregistering all `CarPropertyEventCallback`s), **no coroutine or Activity memory leak occurs**.

---

## 3. `AndroidManifest.xml`, Gradle Dependencies & Vehicle Permissions

### Gradle Configuration (`app/build.gradle.kts` & `gradle/libs.versions.toml`)
* **Compile / Target / Min SDK:** `compileSdk = 37`, `targetSdk = 37`, `minSdk = 34` (Android 14+).
* **Critical Automotive Directive:** `useLibrary("android.car")` in `app/build.gradle.kts` tells AGP/Android linker to compile against and declare runtime linkage to the platform `android.car` shared library.
* **Key Dependencies:** Kotlin `2.2.10`, AGP `9.5.3`, Compose BOM `2026.02.01`, Material 3 `1.4.0`, Navigation Compose `2.8.8`, Lifecycle Runtime KTX `2.11.0`, Activity Compose `1.13.0`, Core KTX `1.19.1`, JUnit `4.13.2`.

### `AndroidManifest.xml` Configuration
* `<uses-feature android:name="android.hardware.type.automotive" android:required="false" />` — marks automotive support while allowing installation on non-automotive tablets/displays.
* `<meta-data android:name="com.android.automotive" android:resource="@xml/automotive_app_desc" />` — links `res/xml/automotive_app_desc.xml` (`<uses name="template" />`).
* `<activity android:name=".MainActivity" android:exported="true" ...>` with `<meta-data android:name="distractionOptimized" android:value="true" />` — permits the activity to remain visible while the vehicle is in motion under AAOS UX restrictions.

### Declared Permissions & Security Tiers

| Permission in `AndroidManifest.xml` | Protection Level (AAOS) | Purpose in `EV_Dashboard` | Granted to Normal APK? |
| :--- | :--- | :--- | :--- |
| `android.permission.ACCESS_NETWORK_STATE` | `normal` | Used by `ConnectivityManager` in `TopBarComponent` | **Yes** (install-time) |
| `android.car.permission.CAR_POWERTRAIN` | `normal` | Read `CURRENT_GEAR`, `GEAR_SELECTION`, `PARKING_BRAKE_ON` | **Yes** (install-time) |
| `android.car.permission.CONTROL_CAR_POWERTRAIN` | `signature\|privileged` | Attempted write to `GEAR_SELECTION` (also `READ_ONLY` in AOSP) | **No** (requires system/priv-app + platform cert) |
| `android.car.permission.CAR_SPEED` | `normal` (or dangerous on older/custom OEM builds) | Read `PERF_VEHICLE_SPEED` | **Yes** on standard AAOS |
| `android.car.permission.CAR_TIRES` | `normal` / `signature` depending on platform / property | Read `TIRE_PRESSURE`, `CRITICALLY_LOW_TIRE_PRESSURE` | Platform-dependent; AAOS Emulator often allows `CAR_TIRES` or normal car permissions |
| `android.car.permission.READ_CAR_DISPLAY_UNITS` | `normal` / `signature\|privileged` depending on API | Read `TIRE_PRESSURE_DISPLAY_UNITS` | Platform-dependent |
| `android.car.permission.CAR_EXTERIOR_ENVIRONMENT` | `normal` | Read `ENV_OUTSIDE_TEMPERATURE` | **Yes** (install-time) |
| `android.car.permission.CONTROL_CAR_DOORS` | `signature\|privileged` | Read/observe `DOOR_POS` & `DOOR_LOCK` | **No** for normal `/data/app` APK |
| `android.car.permission.CAR_EXTERIOR_LIGHTS` | `normal` | Read `HEADLIGHTS_STATE` | **Yes** (install-time) |
| `android.car.permission.CONTROL_CAR_EXTERIOR_LIGHTS` | `signature\|privileged` | Declared in manifest, **not currently used** in code | **No** for normal APK |
| `android.car.permission.CONTROL_CAR_SEATS` | `signature\|privileged` | Read `SEAT_BELT_BUCKLED` | **No** for normal APK |

### Why Declaring a Permission != Being Granted Access
1. **Manifest Declaration Is Only a Request:** Putting `<uses-permission>` in `AndroidManifest.xml` does **not** grant `signature` or `signature|privileged` permissions to an app installed via standard `adb install` / Android Studio Run (`/data/app`).
2. **How AAOS Enforces Access:** On every `getProperty`, `setProperty`, and `registerCallback` call, `CarPropertyService` (inside `CarService`) checks:
   - Does the calling UID hold the property's read (or write) permission? If not -> throws `SecurityException` (or returns `false` on `registerCallback`).
   - Does `CarPropertyConfig.getAccess()` / `AreaIdConfig.getAccess()` allow the operation (`READ` vs `WRITE`)? Even with `CONTROL_CAR_POWERTRAIN`, `setProperty` fails on a `READ_ONLY` property.
3. **Normal APK vs. Privileged System App:** Currently, `EV_Dashboard` builds and installs as a normal debug APK (no `privapp-permissions` XML or platform signing key is configured in Gradle). Privileged properties (`DOOR_LOCK`, `DOOR_POS`, `SEAT_BELT_BUCKLED`, `GEAR_SELECTION` writes) are safely caught via `SecurityException` / config access checks in `GearRepository` and `VehicleCheckRepository` without crashing the app.
