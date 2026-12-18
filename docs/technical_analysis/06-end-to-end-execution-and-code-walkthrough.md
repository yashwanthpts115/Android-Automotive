# 06. End-to-End Execution Flow & File-by-File Code Walkthrough

---

## 1. Chronological End-to-End Execution Flow (25 Steps)

| Step | Stage | Status | Exact Execution Detail in `EV_Dashboard` |
| :--- | :--- | :--- | :--- |
| 1 | **Application launch** | `[IMPLEMENTED]` | Android OS creates process `com.example.ev_dashboard` with default `Application` (no custom `Application` class). |
| 2 | **`MainActivity` creation** | `[IMPLEMENTED]` | OS calls `MainActivity.onCreate(savedInstanceState)` and `enableEdgeToEdge()`. |
| 3 | **`setContent()`** | `[IMPLEMENTED]` | `MainActivity` sets Compose root and wraps UI in `EV_DashboardTheme`. |
| 4 | **Compose initialization** | `[IMPLEMENTED]` | `Scaffold` initializes `TopBarComponent` (`rememberLiveTopBarStatus` registers `BroadcastReceiver` + `NetworkCallback`), `BottomBarComponent`, and content `Box`. |
| 5 | **Navigation setup** | `[IMPLEMENTED]` | `rememberNavController()` creates `NavHostController`; `AppNavHost` configures `Screen.Dashboard` as `startDestination`. |
| 6 | **ViewModel creation** | `[IMPLEMENTED]` | `val dashboardViewModel: DashboardViewModel = viewModel()` creates (or retrieves on rotation) the single `DashboardViewModel` instance. |
| 7 | **Repository initialization** | `[IMPLEMENTED]` | `DashboardViewModel` constructs `CarRepository(application.applicationContext)`, which instantiates all 5 domain repositories and `MutableStateFlow`s. |
| 8 | **`Car` object creation** | `[IMPLEMENTED]` | `CarRepository.init` calls `connectToCarService()`, invoking `Car.createCar(context)` (sync) with `Car.createCar(context, serviceConnection)` async fallback. |
| 9 | **`CarService` connection** | `[IMPLEMENTED]` | Returns connected `carInstance` synchronously or triggers `serviceConnection.onServiceConnected`. |
| 10 | **`CarPropertyManager` retrieval** | `[IMPLEMENTED]` | `initializeCarPropertyManager(car)` calls `car.getCarManager(Car.PROPERTY_SERVICE) as? CarPropertyManager`. |
| 11 | **Property configuration** | `[IMPLEMENTED]` | `TyrePressureRepository`, `VehicleCheckRepository`, and `EnvironmentRepository` inspect `getCarPropertyConfig(propId)` (`areaIds`, `access`, `changeMode`, `min/maxSampleRate`). (`GearRepository` checks config on `setGear`; `SpeedRepository` checks `isPropertyAvailable`.) |
| 12 | **Callback registration** | `[IMPLEMENTED]` | All 5 repositories register their `CarPropertyEventCallback` via `registerCallback(...)` or `subscribePropertyEvents(...)` (API 35+ in Tyre & Environment repos). |
| 13 | **Initial property retrieval** | `[IMPLEMENTED]` | All 5 repositories perform synchronous reads (`getIntProperty`, `getFloatProperty`, `getProperty`) during `register(manager)`. |
| 14 | **`StateFlow` update (Repo)** | `[IMPLEMENTED]` | Initial reads and incoming `onChangeEvent` callbacks update each repository's private `MutableStateFlow`. |
| 15 | **ViewModel state update** | `[IMPLEMENTED]` | 9 `.onEach { ... }.launchIn(viewModelScope)` collectors update `_uiState` atomically via `.update { copy(...) }` and recompute `isTyresOk` / `vehicleHealthStatus`. |
| 16 | **`collectAsState()`** *(Note)* | `[PARTIALLY IMPLEMENTED]` | `MainActivity` and screens use `collectAsState()` (**NOT** `collectAsStateWithLifecycle()`). |
| 17 | **Compose recomposition** | `[IMPLEMENTED]` | Compose snapshot system recomposes only cards/texts whose read `uiState` fields changed. |
| 18 | **User interaction** | `[IMPLEMENTED]` | Tapping gear pill (`CurrentSpeedCard`), `-`/`+` limit buttons (`ChargingLimitCard`), or bottom nav tabs (`BottomNavigationBar`). |
| 19 | **ViewModel function execution** | `[IMPLEMENTED]` | `cycleDriveMode()` or `updateChargingLimit(limit)` runs on `DashboardViewModel`. |
| 20 | **Repository operation** | `[IMPLEMENTED]` | `cycleDriveMode()` calls `carRepository.setGear(nextMode)` -> `gearRepository.setGear(nextMode)`. (`updateChargingLimit` is ViewModel-local only.) |
| 21 | **`setProperty()`** | `[PARTIALLY IMPLEMENTED]` | `GearRepository.setGear()` checks `config.access`. On standard AAOS, `GEAR_SELECTION` is `READ_ONLY` so `setProperty()` is intentionally skipped; only OEM writable configs execute `manager.setProperty(...)`. |
| 22 | **Vehicle-side property change** | `[IMPLEMENTED]` | Emulator / CAN / VHAL updates a property (e.g., speed, tyre pressure, ambient temp, gear, door/seatbelt). |
| 23 | **Callback execution** | `[IMPLEMENTED]` | `CarService` -> `CarPropertyManager` invokes `onChangeEvent(CarPropertyValue<*>)` on the repository callback. |
| 24 | **Updated UI** | `[IMPLEMENTED]` | Repository `MutableStateFlow` -> `DashboardViewModel._uiState` -> `collectAsState()` -> recomposed Compose UI. |
| 25 | **Cleanup & lifecycle termination** | `[IMPLEMENTED]` | When Activity finishes: `TopBarComponent`'s `DisposableEffect.onDispose` unregisters system listeners; `DashboardViewModel.onCleared()` cancels `viewModelScope` and calls `carRepository.disconnect()` -> 5x `unregister()` -> `carInstance?.disconnect()`. *(Automatic reconnection on `onServiceDisconnected` is `[NOT IMPLEMENTED]`.)* |

---

## 2. Mermaid Sequence Diagram (End-to-End Flow)

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant MA as MainActivity
    participant DVM as DashboardViewModel
    participant CR as CarRepository
    participant Repos as Domain Repositories (5x)
    participant CPM as CarPropertyManager
    participant CS as CarService / VHAL

    User->>MA: Launch App
    MA->>MA: onCreate() -> setContent() -> EV_DashboardTheme
    MA->>DVM: viewModel() creates DashboardViewModel
    DVM->>CR: CarRepository(applicationContext)
    CR->>Repos: Instantiate Gear, Speed, Tyre, Check, Env Repos
    DVM->>CR: 9x StateFlow.onEach(...).launchIn(viewModelScope)
    CR->>CPM: Car.createCar(context) -> getCarManager(PROPERTY_SERVICE)
    CR->>Repos: *.register(manager)
    Repos->>CPM: getCarPropertyConfig + isPropertyAvailable + get*Property
    CPM->>CS: Binder IPC Initial Reads
    CS-->>CPM: Initial Values
    Repos->>Repos: Update MutableStateFlows
    Repos->>CPM: registerCallback / subscribePropertyEvents
    CPM-->>DVM: Initial StateFlows -> _uiState.update(...)
    DVM-->>MA: collectAsState() -> Compose renders DashboardComponent

    Note over CS,MA: Live Telemetry Update
    CS->>CPM: VHAL property changed (e.g., PERF_VEHICLE_SPEED)
    CPM->>Repos: speedCallback.onChangeEvent(CarPropertyValue)
    Repos->>Repos: convertMsToKmh() -> _currentSpeedKmh.value = kmh
    Repos-->>DVM: StateFlow emits kmh
    DVM->>DVM: _uiState.update { copy(speedKmh = kmh) }
    DVM-->>MA: Snapshot invalidation -> CurrentSpeedCard recomposes

    Note over User,CS: User Interaction (Gear Pill Tap)
    User->>MA: Tap Gear Pill in CurrentSpeedCard
    MA->>DVM: cycleDriveMode()
    DVM->>CR: setGear(nextMode) -> GearRepository.setGear()
    CR->>CPM: getCarPropertyConfig(GEAR_SELECTION)
    alt Standard AAOS (READ_ONLY)
        CR->>CR: Log warning & return (no fake state update)
    else OEM Writable Config
        CR->>CPM: setProperty(GEAR_SELECTION, rawCode)
        CPM->>CS: Write request -> VHAL
    end

    Note over User,CS: Permanent Exit / Cleanup
    User->>MA: Close App (onDestroy)
    MA->>DVM: ViewModelStore.clear() -> onCleared() + cancel viewModelScope
    DVM->>CR: disconnect()
    CR->>Repos: *.unregister() -> unregisterCallback / unsubscribePropertyEvents
    CR->>CPM: carInstance?.disconnect()
```

---

## 3. Complete File-by-File Code Walkthrough

### 3.1 Entry & Navigation
1. **[`MainActivity.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/MainActivity.kt)**
   - **Purpose:** Single Activity hosting the Compose root.
   - **Class:** `MainActivity : ComponentActivity()`.
   - **Execution (`onCreate`):** Calls `super.onCreate(savedInstanceState)`, `enableEdgeToEdge()`, `setContent`. Inside `EV_DashboardTheme`: creates `navController = rememberNavController()`, `dashboardViewModel: DashboardViewModel = viewModel()`, collects `uiState`, builds `topBarStatus = rememberLiveTopBarStatus(uiState.outsideTemperatureText)`, and renders `Scaffold` with `TopBarComponent` (using `statusBarsPadding()`), `BottomBarComponent` (using `navigationBarsPadding().height(52.dp)`), and a `BackgroundBlue` `Box` wrapping `AppNavHost`.
2. **[`Screen.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/navigation/Screen.kt)**
   - **Purpose:** Defines navigation destinations.
   - **Symbols:** `sealed class Screen(val route: String, val title: String)` with `object Dashboard`, `Battery`, `Trips`, `Status`, and `val bottomNavScreens`.
3. **[`AppNavigation.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/navigation/AppNavigation.kt)**
   - **Purpose:** Maps routes to screen composables.
   - **Function:** `AppNavHost(navController, modifier, dashboardViewModel)` sets `startDestination = Screen.Dashboard.route` and binds the 4 `composable(...)` destinations sharing `dashboardViewModel`.

### 3.2 ViewModel & State
4. **[`DashboardUiState.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/viewmodel/DashboardUiState.kt)**
   - **Purpose:** Immutable UI state model and gear enum.
   - **Symbols:** `enum class DriveMode(val label: String)` (`PARK`, `REVERSE`, `NEUTRAL`, `DRIVE`) and `data class DashboardUiState(...)` containing telemetry fields (`speedKmh`, `driveMode`, `isDoorsLocked`, `isTyresOk`, `vehicleHealthStatus`, `outsideTemperatureText`, 4 `TyrePressureData`s, `vehicleCheckItems`) and static/local fields (`batteryPercent`, `estimatedRangeKm`, `chargingStatus`, `isConnected`, `chargingLimitPercent`, `todayTripDistance*`, `weeklyDistances`, `recentTrips`).
5. **[`DashboardViewModel.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/viewmodel/DashboardViewModel.kt)**
   - **Purpose:** Bridges `CarRepository` to UI state and handles UI actions.
   - **Key Members:** `carRepository = CarRepository(application.applicationContext)`, `_uiState` / `uiState`, `init` (9 `launchIn(viewModelScope)` collectors), `updateTyreUiState()`, `resolveVehicleHealthStatus()`, `cycleDriveMode()`, `updateChargingLimit(limit)`, `onCleared()`.

### 3.3 Repositories (AAOS Car API Layer)
6. **[`CarRepository.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/CarRepository.kt)**
   - **Purpose:** Manages `Car` connection, `CarPropertyManager` lifecycle, and domain repository registration.
   - **Key Members:** `connectionLock`, `carInstance`, `carPropertyManager`, `isDisconnected`, 5 repository instances, `serviceConnection`, `connectToCarService()`, `initializeCarPropertyManager()`, `unregisterAllRepositories()`, `getGear()`, `setGear()`, `disconnect()`.
7. **[`GearRepository.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/GearRepository.kt)**
   - **Purpose:** Subscribes to `CURRENT_GEAR` & `GEAR_SELECTION`, maps `VehicleGear` ints <-> `DriveMode`, safely guards `setGear()`.
8. **[`SpeedRepository.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/SpeedRepository.kt)**
   - **Purpose:** Subscribes to `PERF_VEHICLE_SPEED`, converts `m/s` -> `km/h` (`convertMsToKmh`), publishes `currentSpeedKmh`.
9. **[`TyrePressureRepository.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/TyrePressureRepository.kt)**
   - **Purpose:** Subscribes to `TIRE_PRESSURE`, `TIRE_PRESSURE_DISPLAY_UNITS`, and `CRITICALLY_LOW_TIRE_PRESSURE` across 4 `VehicleAreaWheel` IDs; prevents duplicate registrations (`registrationLock`); handles API 35+ callbacks; formats PSI/kPa/bar; evaluates critical low thresholds.
10. **[`VehicleCheckRepository.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/VehicleCheckRepository.kt)**
    - **Purpose:** Subscribes to 7 vehicle safety/body properties (`DOOR_POS`, `DOOR_LOCK`, `WINDOW_POS`, `HEADLIGHTS_STATE`, `SEAT_BELT_BUCKLED`, `PARKING_BRAKE_ON`, `BRAKE_PEDAL_COMPRESSION_PERCENTAGE`), aggregates `items` (`List<VehicleCheckItem>`) and `isDoorsLocked`.
11. **[`EnvironmentRepository.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/EnvironmentRepository.kt)**
    - **Purpose:** Subscribes to `ENV_OUTSIDE_TEMPERATURE` with `isAreaReadable`, API 35+ branching, range validation (`-100f..100f`), and `formatTemperatureText()` (`"--°C"` fallback).

### 3.4 Shared Chrome & Theme
12. **[`TopBarComponent.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/TopBarComponent.kt)**: Renders `"VOLT / EV"` + live status string; hosts `rememberLiveTopBarStatus`, `rememberSystemTimeText` (`BroadcastReceiver`), and `rememberNetworkStatusText` (`ConnectivityManager.NetworkCallback`).
13. **[`BottomBarComponent.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/BottomBarComponent.kt)**, **[`BottomNavigationBar.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/BottomNavigationBar.kt)**, **[`NavigationItem.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/NavigationItem.kt)**: Manages tab selection, backstack preservation, and spring-animated cyan top indicator bar.
14. **[`TopComponent.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/TopComponent.kt)**: Reusable title/subtitle block used by all 4 screens.
15. **[`ui/theme/Color.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/ui/theme/Color.kt)**, **[`Theme.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/ui/theme/Theme.kt)**, **[`Type.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/ui/theme/Type.kt)**: Palette constants, `EV_DashboardTheme`, and `Typography`.

### 3.5 Screen Components
16. **Dashboard (`components/dashboard/`):**
    - [`DashboardComponent.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/dashboard/DashboardComponent.kt), [`CurrentSpeedCard.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/dashboard/CurrentSpeedCard.kt) (custom `Canvas` oval + 4 arcs), [`CurrentBatteryCard.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/dashboard/CurrentBatteryCard.kt), [`TripCard.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/dashboard/TripCard.kt), [`VehicleHealthCard.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/dashboard/VehicleHealthCard.kt).
17. **Battery (`components/battery/`):**
    - [`BatteryComponent.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/battery/BatteryComponent.kt), [`CurrentChargingStatus.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/battery/CurrentChargingStatus.kt), [`ChargingLimitCard.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/battery/ChargingLimitCard.kt).
18. **Trips (`components/trip/`):**
    - [`TripComponent.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/trip/TripComponent.kt), [`WeeklyDistanceCard.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/trip/WeeklyDistanceCard.kt), [`TodayTripCard.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/trip/TodayTripCard.kt), [`RecentTripsCard.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/trip/RecentTripsCard.kt), [`RecentTripItem.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/trip/RecentTripItem.kt), [`TripData.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/trip/TripData.kt).
19. **Status (`components/status/`):**
    - [`VehicleStatusComponent.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/VehicleStatusComponent.kt), [`StatusComponent.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/StatusComponent.kt), [`VehicleStatusHeader.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/VehicleStatusHeader.kt), [`VehicleCheckCard.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/VehicleCheckCard.kt), [`VehicleStatusRow.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/VehicleStatusRow.kt), [`StatusPill.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/StatusPill.kt), [`TyrePressureCard.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/TyrePressureCard.kt), [`TyrePressureGrid.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/TyrePressureGrid.kt), [`TyrePressureItemBox.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/TyrePressureItemBox.kt).

### 3.6 Configuration & Tests
20. **[`AndroidManifest.xml`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/AndroidManifest.xml)** & **[`automotive_app_desc.xml`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/res/xml/automotive_app_desc.xml)**: Automotive feature, 11 permissions, `distractionOptimized="true"`.
21. **[`app/build.gradle.kts`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/build.gradle.kts)**, **[`build.gradle.kts`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/build.gradle.kts)**, **[`gradle/libs.versions.toml`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/gradle/libs.versions.toml)**: SDK 37, Compose BOM, Navigation Compose, `useLibrary("android.car")`.
22. **Unit Tests (`app/src/test/java/com/example/ev_dashboard/repository/`):** [`GearRepositoryTest.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/test/java/com/example/ev_dashboard/repository/GearRepositoryTest.kt), [`SpeedRepositoryTest.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/test/java/com/example/ev_dashboard/repository/SpeedRepositoryTest.kt), [`TyrePressureRepositoryTest.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/test/java/com/example/ev_dashboard/repository/TyrePressureRepositoryTest.kt), [`VehicleCheckRepositoryTest.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/test/java/com/example/ev_dashboard/repository/VehicleCheckRepositoryTest.kt), [`EnvironmentRepositoryTest.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/test/java/com/example/ev_dashboard/repository/EnvironmentRepositoryTest.kt).
