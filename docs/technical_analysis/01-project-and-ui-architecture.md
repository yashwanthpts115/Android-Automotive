# 01. Complete Project & Screen-by-Screen UI Architecture

> **Scope & Truthfulness Note:** All findings below are derived strictly from the existing source files in `C:/Users/Acer/AndroidStudioProjects/EV_Dashboard`. Existing source files were not modified. Where a feature is partially implemented or uses static/default values, it is explicitly marked.

---

## 1. Complete Project Folder Structure

```text
EV_Dashboard/
├── AGENTS.md                                      # Master AI engineering governance & standards
├── README.md                                      # Repository overview
├── build.gradle.kts                               # Root Gradle plugin declarations (AGP 9.5.3, Kotlin Compose 2.2.10)
├── settings.gradle.kts                            # Gradle repositories & single-module include(":app")
├── gradle.properties                              # JVM & Gradle properties
├── gradle/
│   └── libs.versions.toml                         # Version catalog (SDK 37, Compose BOM 2026.02.01, Nav 2.8.8)
├── docs/
│   ├── PROJECT_LOG.md                             # Change log & bug tracker
│   ├── TELEMETRY_WIRING_LEARNING_LOG.md           # Record of 5-step telemetry wiring upgrade
│   ├── reference.md & CarAPI/reference.md         # Reusable AAOS Car API developer guide
│   ├── architecture/decisions/README.md           # ADR workflow & index
│   └── technical_analysis/                        # This technical analysis suite
└── app/
    ├── build.gradle.kts                           # Module build config (compileSdk 37, minSdk 34, targetSdk 37, useLibrary("android.car"))
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml                # Automotive feature, Car permissions, MainActivity (distractionOptimized=true)
        │   ├── keepRules/rules.keep               # ProGuard/R8 rules
        │   ├── res/
        │   │   ├── values/strings.xml             # Currently only app_name="EV_Dashboard"
        │   │   ├── values/colors.xml & themes.xml # Base platform XML theme (Theme.Material.Light.NoActionBar)
        │   │   └── xml/automotive_app_desc.xml    # Declares <uses name="template" />
        │   └── java/com/example/ev_dashboard/
        │       ├── MainActivity.kt                # Single Activity entry point; hosts shared DashboardViewModel & Scaffold
        │       ├── navigation/
        │       │   ├── Screen.kt                  # Sealed class destinations + bottomNavScreens list
        │       │   └── AppNavigation.kt           # AppNavHost Composable (NavHost with 4 routes)
        │       ├── viewmodel/
        │       │   ├── DashboardViewModel.kt      # AndroidViewModel aggregating 5 domain repositories into StateFlow
        │       │   └── DashboardUiState.kt        # Immutable DashboardUiState data class + DriveMode enum
        │       ├── repository/
        │       │   ├── CarRepository.kt           # Connects to android.car.Car, retrieves CarPropertyManager, owns 5 domain repos
        │       │   ├── GearRepository.kt          # VHAL CURRENT_GEAR & GEAR_SELECTION
        │       │   ├── SpeedRepository.kt         # VHAL PERF_VEHICLE_SPEED (m/s -> km/h)
        │       │   ├── TyrePressureRepository.kt  # VHAL TIRE_PRESSURE, TIRE_PRESSURE_DISPLAY_UNITS, CRITICALLY_LOW_TIRE_PRESSURE
        │       │   ├── VehicleCheckRepository.kt  # VHAL DOOR_POS, DOOR_LOCK, WINDOW_POS, lights, seat belts, brakes
        │       │   └── EnvironmentRepository.kt   # VHAL ENV_OUTSIDE_TEMPERATURE (°C)
        │       ├── ui/theme/
        │       │   ├── Color.kt                   # Custom EV dashboard hex palette (BackgroundBlue, RockBlue, etc.)
        │       │   ├── Theme.kt                   # EV_DashboardTheme MaterialTheme wrapper
        │       │   └── Type.kt                    # Material 3 Typography (bodyLarge)
        │       └── components/
        │           ├── TopBarComponent.kt         # Persistent top bar + live clock, ConnectivityManager, outside temp
        │           ├── BottomBarComponent.kt      # NavController-connected bottom bar wrapper
        │           ├── BottomNavigationBar.kt     # Animated sliding-indicator 4-tab bar
        │           ├── NavigationItem.kt          # Individual bottom tab pill item
        │           ├── TopComponent.kt            # Reusable screen title + subtitle header
        │           ├── dashboard/
        │           │   ├── DashboardComponent.kt  # Dashboard screen container
        │           │   ├── CurrentSpeedCard.kt    # Custom Canvas oval gauge + pill button (reused by BatteryComponent)
        │           │   ├── CurrentBatteryCard.kt  # Battery % + range + custom Box progress bar
        │           │   ├── TripCard.kt            # Compact today's trip summary card
        │           │   └── VehicleHealthCard.kt   # Reactive health badge ("ALL NORMAL" / "ATTENTION")
        │           ├── battery/
        │           │   ├── BatteryComponent.kt    # Battery screen container
        │           │   ├── CurrentChargingStatus.kt # Charging status card + CONNECTED/IDLE badge
        │           │   └── ChargingLimitCard.kt   # Interactive 50–100% stepper (-/+) + progress bar
        │           ├── trip/
        │           │   ├── TripComponent.kt       # Trips screen container
        │           │   ├── WeeklyDistanceCard.kt  # 7-day bar chart built with Box weights
        │           │   ├── TodayTripCard.kt       # Today's trip distance/duration/energy
        │           │   ├── RecentTripsCard.kt     # List of recent trips
        │           │   ├── RecentTripItem.kt      # Single trip row
        │           │   └── TripData.kt            # DayDistance, RecentTrip, SampleTripData
        │           └── status/
        │               ├── VehicleStatusComponent.kt # VehicleStatusScreen container
        │               ├── StatusComponent.kt     # Legacy wrapper delegating to VehicleStatusScreen
        │               ├── VehicleStatusHeader.kt # Header wrapper calling TopComponent
        │               ├── VehicleCheckCard.kt    # VehicleCheckItem data class + check list card
        │               ├── VehicleStatusRow.kt    # Label/status/divider row
        │               ├── StatusPill.kt          # StatusButton pill badge
        │               ├── TyrePressureCard.kt    # TyrePressureData data class + card shell
        │               ├── TyrePressureGrid.kt    # 2x2 wheel layout grid
        │               └── TyrePressureItemBox.kt # Individual wheel pressure tile
        ├── test/java/com/example/ev_dashboard/    # 25+ local JVM unit tests across 5 repo test files + ExampleUnitTest
        └── androidTest/java/com/example/ev_dashboard/ # Default ExampleInstrumentedTest
```

---

## 2. Package & Component Responsibilities

| Layer / Package | Key Classes / Files | Responsibility |
| :--- | :--- | :--- |
| **Entry Point** | [`MainActivity`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/MainActivity.kt) | Single-Activity host. Enables edge-to-edge, applies `EV_DashboardTheme`, creates the shared `DashboardViewModel`, renders `Scaffold` (`TopBarComponent`, `BottomBarComponent`, `AppNavHost`). No custom `Application` subclass exists. |
| **Theme** | [`Color.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/ui/theme/Color.kt), [`Theme.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/ui/theme/Theme.kt), [`Type.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/ui/theme/Type.kt) | `EV_DashboardTheme` configures Material 3 `colorScheme` (supports dynamic color on Android 12+) and `Typography`. **Important detail:** Individual dashboard cards largely bypass `MaterialTheme.colorScheme` and reference custom hex constants directly from `Color.kt` (`BackgroundBlue`, `DarkMidnightBlue`, `RockBlue`, etc.). |
| **Navigation** | [`Screen`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/navigation/Screen.kt), [`AppNavHost`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/navigation/AppNavigation.kt) | Defines 4 typed route destinations (`dashboard`, `battery`, `trips`, `status`) and maps them inside Jetpack Navigation Compose `NavHost`, passing the shared `dashboardViewModel` down to every destination. |
| **Presentation (MVVM)** | [`DashboardViewModel`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/viewmodel/DashboardViewModel.kt), [`DashboardUiState`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/viewmodel/DashboardUiState.kt) | Subscribes to `CarRepository` `StateFlow`s in `viewModelScope`, computes derived UI states (`isTyresOk`, `vehicleHealthStatus`, `outsideTemperatureText`), handles user intents (`cycleDriveMode()`, `updateChargingLimit()`), and exposes immutable `StateFlow<DashboardUiState>`. |
| **Data / AAOS Repositories** | [`CarRepository`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/CarRepository.kt) + 5 domain repos | `CarRepository` connects to `android.car.Car`, obtains `CarPropertyManager`, and manages registration/unregistration of `GearRepository`, `SpeedRepository`, `TyrePressureRepository`, `VehicleCheckRepository`, and `EnvironmentRepository`. Each domain repo encapsulates VHAL property reading, callbacks, unit conversions, and `StateFlow` publication. |
| **Android System Observers** | [`TopBarComponent.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/TopBarComponent.kt) | `rememberLiveTopBarStatus` observes Android system time broadcasts (`ACTION_TIME_TICK`, etc.) and `ConnectivityManager.NetworkCallback` directly in Compose via `DisposableEffect`, combining them with VHAL `outsideTemperatureText` from `DashboardUiState`. |

---

## 3. Complete Mermaid Architecture Diagram

```mermaid
flowchart TD
    subgraph UI["UI Layer (Jetpack Compose & Material 3)"]
        MA["MainActivity (Single Activity, Scaffold)"]
        TB["TopBarComponent + rememberLiveTopBarStatus"]
        BB["BottomBarComponent -> BottomNavigationBar -> NavigationItem"]
        NAV["AppNavHost (Navigation Compose)"]

        subgraph SCREENS["4 Destination Screens & Stateless Leaf Cards"]
            SCR_D["DashboardComponent"]
            SCR_B["BatteryComponent"]
            SCR_T["TripComponent"]
            SCR_S["VehicleStatusScreen"]

            D_CARDS["CurrentSpeedCard (Canvas), CurrentBatteryCard, TripCard, VehicleHealthCard"]
            B_CARDS["CurrentSpeedCard (reused), CurrentChargingStatus, ChargingLimitCard"]
            T_CARDS["WeeklyDistanceCard, TodayTripCard, RecentTripsCard"]
            S_CARDS["VehicleCheckCard, TyrePressureCard, TyrePressureGrid"]
        end

        MA --> TB
        MA --> BB
        MA --> NAV
        NAV --> SCR_D --> D_CARDS
        NAV --> SCR_B --> B_CARDS
        NAV --> SCR_T --> T_CARDS
        NAV --> SCR_S --> S_CARDS
    end

    subgraph SYSTEM["Android System APIs (TopBar Observers)"]
        BR["BroadcastReceiver (ACTION_TIME_TICK / TIME_CHANGED)"]
        CM["ConnectivityManager.NetworkCallback"]
        TB -.-> BR
        TB -.-> CM
    end

    subgraph VM["Presentation / State Layer (MVVM)"]
        DVM["DashboardViewModel (AndroidViewModel, viewModelScope)"]
        UIS["DashboardUiState (Immutable Data Class + DriveMode Enum)"]
        DVM --> UIS
    end

    subgraph REPO["Data / Repository Layer"]
        CR["CarRepository (ServiceConnection & Lifecycle Coordinator)"]
        GR["GearRepository"]
        SR["SpeedRepository"]
        TR["TyrePressureRepository"]
        VR["VehicleCheckRepository"]
        ER["EnvironmentRepository"]

        CR --> GR
        CR --> SR
        CR --> TR
        CR --> VR
        CR --> ER
    end

    subgraph AAOS["AAOS Platform & Vehicle Hardware"]
        CAR["android.car.Car & CarPropertyManager"]
        CS["CarService (System Process)"]
        VHAL["Vehicle HAL (VHAL)"]
        ECU["Vehicle CAN Bus / ECUs"]

        CAR <-->|"Binder IPC"| CS
        CS <-->|"HIDL / AIDL"| VHAL
        VHAL <-->|"Hardware Signals"| ECU
    end

    MA -->|"creates/hosts single viewModel()"| DVM
    TB -->|"reads uiState.outsideTemperatureText"| UIS
    SCR_D -->|"collectAsState()"| DVM
    SCR_B -->|"collectAsState()"| DVM
    SCR_T -->|"collectAsState()"| DVM
    SCR_S -->|"collectAsState()"| DVM

    DVM -->|"collects StateFlows & calls setGear/disconnect"| CR
    GR -->|"getIntProperty / setProperty / registerCallback"| CAR
    SR -->|"getFloatProperty / registerCallback"| CAR
    TR -->|"getProperty / subscribePropertyEvents"| CAR
    VR -->|"getProperty / registerCallback"| CAR
    ER -->|"getFloatProperty / subscribePropertyEvents"| CAR
```

---

## 4. Screen-by-Screen UI Architecture

All 4 screens live inside [`MainActivity`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/MainActivity.kt)'s `Scaffold`, which renders [`TopBarComponent`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/TopBarComponent.kt) at the top, [`BottomBarComponent`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/BottomBarComponent.kt) at the bottom, and [`AppNavHost`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/navigation/AppNavigation.kt) in the center `Box`.

### Screen 1: Dashboard (`Screen.Dashboard`, route `"dashboard"`)
1. **Main Composable:** [`DashboardComponent`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/dashboard/DashboardComponent.kt#L18)
2. **Reusable Components:**
   - [`TopComponent`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/TopComponent.kt) (`"Drive overview"` / `"Live vehicle metrics and quick status"`)
   - [`CurrentSpeedCard`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/dashboard/CurrentSpeedCard.kt) (custom `Canvas` oval gauge + 4 cyan accent arcs + clickable gear pill)
   - [`CurrentBatteryCard`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/dashboard/CurrentBatteryCard.kt) (custom `Box` progress bar)
   - [`TripCard`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/dashboard/TripCard.kt)
   - [`VehicleHealthCard`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/dashboard/VehicleHealthCard.kt)
3. **ViewModel Connection:** Receives shared `dashboardViewModel` from `AppNavHost`; observes `val uiState by viewModel.uiState.collectAsState()`.
4. **UI State Slice Used:** `speedKmh`, `driveMode`, `batteryPercent`, `estimatedRangeKm`, `todayTripDistanceKm`, `todayTripDuration`, `vehicleHealthStatus`, `isDoorsLocked`, `isTyresOk`.
5. **Data Displayed (Real VHAL vs Static/Default):**
   - **Live VHAL:** `speedKmh` (`PERF_VEHICLE_SPEED`), `driveMode` (`CURRENT_GEAR` / `GEAR_SELECTION`), `isDoorsLocked` (`DOOR_LOCK` + `DOOR_POS`), `isTyresOk` (`TIRE_PRESSURE` vs `CRITICALLY_LOW_TIRE_PRESSURE`), `vehicleHealthStatus` (derived in ViewModel).
   - **Static/Default (`DashboardUiState` defaults):** `batteryPercent = 85`, `estimatedRangeKm = 320`, `todayTripDistanceKm = "24.5"`, `todayTripDuration = "42 min elapsed"`.
6. **User Interactions & State Updates:** Tapping the gear pill in `CurrentSpeedCard` invokes `onButtonClick = { viewModel.cycleDriveMode() }`, which calls `carRepository.setGear(nextMode)`. Note: because `GEAR_SELECTION` is `READ_ONLY` in standard AAOS, the UI only changes if VHAL accepts the write or fires an event; there is no fake local fallback.
7. **Navigation Behavior:** Start destination of `AppNavHost`. Uses `verticalScroll(rememberScrollState())`.
8. **Material 3 Components:** Uses `Text` from `androidx.compose.material3`; surfaces and progress bars are built with Foundation `Box`, `Column`, `Row`, `Canvas`, and `RoundedCornerShape`.
9. **Relationship with Vehicle Data:** Highest density of live VHAL telemetry (speed, gear, door lock/pos, tyre critical status).

---

### Screen 2: Battery (`Screen.Battery`, route `"battery"`)
1. **Main Composable:** [`BatteryComponent`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/battery/BatteryComponent.kt#L21)
2. **Reusable Components:**
   - [`TopComponent`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/TopComponent.kt) (`"Battery & charging"` / `"Energy, range and charging controls"`)
   - [`CurrentSpeedCard`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/dashboard/CurrentSpeedCard.kt) (**reused** as a State-of-Charge gauge with `speed = "${uiState.batteryPercent}%"`, `unit = "${uiState.estimatedRangeKm} km remaining"`, `buttonTitle = uiState.chargingStatus.uppercase()`, `arcColor = ChargeArcColor`, `onButtonClick = null`)
   - [`CurrentChargingStatus`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/battery/CurrentChargingStatus.kt)
   - [`ChargingLimitCard`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/battery/ChargingLimitCard.kt) (with private `ChargingLimitStepperButton`)
3. **ViewModel Connection:** Shared `dashboardViewModel` via `AppNavHost`, `collectAsState()`.
4. **UI State Slice Used:** `batteryPercent`, `estimatedRangeKm`, `chargingStatus`, `isConnected`, `chargingLimitPercent`.
5. **Data Displayed (Real VHAL vs Static/Default):**
   - **Live VHAL:** **None.** No EV battery or charge-port VHAL properties are wired yet.
   - **Static/Default + Local ViewModel State:** `batteryPercent` (`85`), `estimatedRangeKm` (`320`), `chargingStatus` (`"Not connected"`), `isConnected` (`false`), and `chargingLimitPercent` (starts at `80`, mutated in-memory by `viewModel::updateChargingLimit`).
6. **User Interactions & State Updates:** Tapping `-` or `+` `ChargingLimitStepperButton`s (48.dp circles, accessible `contentDescription`) calls `onLimitChange`, invoking `viewModel.updateChargingLimit(limit)` which clamps to `50..100` in `5%` increments inside `_uiState`.
7. **Navigation Behavior:** Accessed from the `"Battery"` tab in `BottomNavigationBar`. (Note: does not wrap root `Column` in `verticalScroll`.)
8. **Material 3 Components:** `Text` from Material 3; buttons and progress bar are custom `Box` + `clickable(role = Role.Button)` + `semantics`.
9. **Relationship with Vehicle Data:** Ready structurally for `EV_BATTERY_LEVEL` / `EV_CHARGE_PORT_CONNECTED`, but currently purely local/static.

---

### Screen 3: Trips (`Screen.Trips`, route `"trips"`)
1. **Main Composable:** [`TripComponent`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/trip/TripComponent.kt#L20)
2. **Reusable Components:**
   - [`TopComponent`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/TopComponent.kt) (`"Trip analytics"` / `"Recent drives and efficiency trends"`)
   - [`WeeklyDistanceCard`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/trip/WeeklyDistanceCard.kt) (7-day bar chart using `fillMaxHeight(barFraction)`)
   - [`TodayTripCard`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/trip/TodayTripCard.kt)
   - [`RecentTripsCard`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/trip/RecentTripsCard.kt) -> [`RecentTripItem`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/trip/RecentTripItem.kt)
3. **ViewModel Connection:** Shared `dashboardViewModel` via `AppNavHost`, `collectAsState()`.
4. **UI State Slice Used:** `weeklyDistances`, `todayTripDistance`, `recentTrips`. (Note: `TodayTripCard` receives `distance = uiState.todayTripDistance`, while `duration` and `energy` fall back to component defaults `"42 min"` and `"7.2 kWh"` because `uiState.todayTripDurationEnergy` is not passed.)
5. **Data Displayed (Real VHAL vs Static/Default):**
   - **Live VHAL:** **None.**
   - **Static/Default:** All trip metrics come from `DashboardUiState` defaults (matching `SampleTripData` in [`TripData.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/trip/TripData.kt)).
6. **User Interactions & State Updates:** Read-only analytics screen; no interactive controls.
7. **Navigation Behavior:** Accessed from the `"Trips"` tab.
8. **Material 3 Components:** `Text` from Material 3; chart bars are `Box` shapes.
9. **Relationship with Vehicle Data:** Future target for odometer / speed-integration / EV energy consumption properties; not currently wired.

---

### Screen 4: Status (`Screen.Status`, route `"status"`)
1. **Main Composable:** [`VehicleStatusScreen`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/VehicleStatusComponent.kt#L20) (Note: [`StatusComponent`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/StatusComponent.kt) is a legacy wrapper that delegates to `VehicleStatusScreen`, kept for compatibility.)
2. **Reusable Components:**
   - [`VehicleStatusHeader`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/VehicleStatusHeader.kt) -> `TopComponent` (`"Vehicle status"` / `"Safety and vehicle condition"`)
   - [`VehicleCheckCard`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/VehicleCheckCard.kt) -> [`StatusButton`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/StatusPill.kt) + [`VehicleStatusRow`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/VehicleStatusRow.kt)
   - [`TyrePressureCard`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/TyrePressureCard.kt) -> [`TyrePressureGrid`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/TyrePressureGrid.kt) -> [`TyrePressureItemBox`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/TyrePressureItemBox.kt)
3. **ViewModel Connection:** Shared `dashboardViewModel` via `AppNavHost`, `collectAsState()`.
4. **UI State Slice Used:** `vehicleCheckItems`, `frontLeftTyre`, `frontRightTyre`, `rearLeftTyre`, `rearRightTyre`.
5. **Data Displayed (Real VHAL vs Static/Default):**
   - **Live VHAL:**
     - `vehicleCheckItems` (`DOOR_POS`, `WINDOW_POS`, `HEADLIGHTS_STATE`, `SEAT_BELT_BUCKLED`, `PARKING_BRAKE_ON`, `BRAKE_PEDAL_COMPRESSION_PERCENTAGE`). Defaults to `"Closed"`, `"Auto"`, `"Fastened"`, `"Normal"` until VHAL events arrive.
     - 4 wheel `TyrePressureData` items (`TIRE_PRESSURE`, `TIRE_PRESSURE_DISPLAY_UNITS`, `CRITICALLY_LOW_TIRE_PRESSURE`). Defaults to `"--"` until VHAL values arrive.
6. **User Interactions & State Updates:** Read-only diagnostic screen. `VehicleStatusScreen` computes `hasWarnings` and switches the `StatusButton` pill between `"ALL SYSTEMS OK"` (green) and `"ATTENTION REQUIRED"` (red). `TyrePressureItemBox` turns pressure text `CriticalWarningRed` when `isCriticalLow == true`.
7. **Navigation Behavior:** Accessed from the `"Status"` tab.
8. **Material 3 Components:** `Text` and `HorizontalDivider` (`VehicleStatusRow`) from Material 3.
9. **Relationship with Vehicle Data:** Purely driven by `VehicleCheckRepository` and `TyrePressureRepository`.

---

### Persistent Chrome: TopBar & BottomBar
* **[`TopBarComponent`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/TopBarComponent.kt):** Renders `"VOLT / EV"` on the left and `"$currentTime • $networkStatus • $outsideTemperatureText"` on the right. `currentTime` (`BroadcastReceiver` on `ACTION_TIME_TICK`) and `networkStatus` (`ConnectivityManager.NetworkCallback`) are live Android system signals; `outsideTemperatureText` comes from `EnvironmentRepository` (`ENV_OUTSIDE_TEMPERATURE`, fallback `"--°C"`).
* **[`BottomBarComponent`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/BottomBarComponent.kt) & [`BottomNavigationBar`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/BottomNavigationBar.kt):** Observes `navController.currentBackStackEntryAsState()`, animates a top cyan indicator bar with `animateDpAsState` (`spring`), and navigates between the 4 `bottomNavScreens` using `popUpTo(startDestination) { saveState = true }`, `launchSingleTop = true`, and `restoreState = true`.

---

## 5. How Compose Recomposition Works When Vehicle Data Changes

1. **Emission:** A VHAL property changes (e.g., `PERF_VEHICLE_SPEED`), `CarPropertyManager` invokes `speedCallback.onChangeEvent(event)`, and `SpeedRepository` sets `_currentSpeedKmh.value = kmh`.
2. **State Aggregation:** `DashboardViewModel`'s `viewModelScope` collector (`onEach`) atomically updates `_uiState.update { current -> current.copy(speedKmh = speed) }`.
3. **Snapshot Notification:** Because `uiState` is observed via `val uiState by viewModel.uiState.collectAsState()` inside `MainActivity` and the active screen composable (e.g., `DashboardComponent`), Compose's Snapshot state backed by `collectAsState()` marks only the **composable scopes that actually read `uiState` or its modified properties** as invalid.
4. **Targeted Recomposition:**
   - If `speedKmh` changes, `DashboardComponent` passes the new `Int` to `CurrentSpeedCard(speed = uiState.speedKmh, ...)`. `CurrentSpeedCard` recomposes its `Text(text = speed.toString())`. Unchanged sibling cards (`CurrentBatteryCard`, `TripCard`, `VehicleHealthCard`) have identical primitive inputs and are **skipped** by the Compose compiler's positional memoization.
   - If `outsideTemperatureText` changes, `MainActivity` passes the new string into `rememberLiveTopBarStatus(uiState.outsideTemperatureText)` -> `TopBarComponent(statusText = ...)`, recomposing only `TopBarComponent`'s status `Text` while skipping `BottomBarComponent` and `AppNavHost` (when `uiState` inside `AppNavHost`'s active screen hasn't read `outsideTemperatureText`).
5. **Important Observation on `collectAsState()`:** The codebase uses `androidx.compose.runtime.collectAsState()`, **not** `collectAsStateWithLifecycle()`. That means collection remains active whenever the Composable is in the composition tree (even if the Activity goes to `ON_STOP`), until the Composable leaves composition or `MainActivity` is destroyed.
