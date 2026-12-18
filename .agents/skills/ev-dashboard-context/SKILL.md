---
name: ev-dashboard-context
description: Repository architecture, component mapping, navigation structure, and Car API integration details for EV_Dashboard.
---

# EV_Dashboard Project Context & Architecture

## Activation Conditions
Activate this skill whenever navigating, inspecting, or extending the EV_Dashboard codebase.

---

## Codebase Architecture Summary

```
app/src/main/java/com/example/ev_dashboard/
├── MainActivity.kt               # Single Activity sharing DashboardViewModel across TopBarComponent & AppNavHost
├── navigation/
│   ├── AppNavigation.kt          # AppNavHost route definitions for Dashboard, Battery, Trips, Status
│   └── Screen.kt                 # Sealed class Screen destinations (Dashboard, Battery, Trips, Status)
├── repository/
│   ├── CarRepository.kt          # Connects to Car service and registers/unregisters domain VHAL repositories
│   ├── GearRepository.kt         # Subscribes to CURRENT_GEAR & GEAR_SELECTION
│   ├── SpeedRepository.kt        # Subscribes to PERF_VEHICLE_SPEED (m/s -> km/h)
│   ├── TyrePressureRepository.kt # Subscribes to TIRE_PRESSURE, display units, & critical low thresholds
│   ├── VehicleCheckRepository.kt # Subscribes to DOOR_POS, DOOR_LOCK, WINDOW_POS, lights, seat belts, brakes
│   └── EnvironmentRepository.kt  # Subscribes to ENV_OUTSIDE_TEMPERATURE (°C)
├── viewmodel/
│   ├── DashboardViewModel.kt     # AndroidViewModel aggregating repository flows into reactive uiState
│   └── DashboardUiState.kt       # Immutable data class DashboardUiState and DriveMode enum
├── components/
│   ├── TopBarComponent.kt        # Top status bar ("VOLT / EV") + live time, network, & outside temperature
│   ├── BottomNavigationBar.kt    # Custom animated 4-tab bottom navigation bar
│   ├── TopComponent.kt           # Reusable screen header component
│   ├── battery/                  # BatteryComponent, ChargingLimitCard (interactive 50-100% steppers), CurrentBatteryCard, CurrentChargingStatus
│   ├── dashboard/                # DashboardComponent, CurrentSpeedCard, CurrentBatteryCard, TripCard, VehicleHealthCard
│   ├── status/                   # VehicleStatusComponent, TyrePressureCard, VehicleCheckCard, StatusPill
│   └── trip/                     # TripComponent, TodayTripCard, WeeklyDistanceCard, RecentTripsCard
└── ui/theme/                     # Color.kt, Theme.kt, Type.kt
```

---

## Core Telemetry Flow

1. **`CarRepository`** connects to `android.car.Car`, obtains `CarPropertyManager`, and registers five domain repositories:
   - `GearRepository` (`CURRENT_GEAR`, `GEAR_SELECTION`)
   - `SpeedRepository` (`PERF_VEHICLE_SPEED`)
   - `TyrePressureRepository` (`TIRE_PRESSURE`, `TIRE_PRESSURE_DISPLAY_UNITS`, `CRITICALLY_LOW_TIRE_PRESSURE`)
   - `VehicleCheckRepository` (`DOOR_POS`, `DOOR_LOCK`, `WINDOW_POS`, `HEADLIGHTS_STATE`, `SEAT_BELT_BUCKLED`, `PARKING_BRAKE_ON`, `BRAKE_PEDAL_COMPRESSION_PERCENTAGE`)
   - `EnvironmentRepository` (`ENV_OUTSIDE_TEMPERATURE`)
2. **`DashboardViewModel`** collects all repository `StateFlow`s inside `viewModelScope`, derives composite health states (`isTyresOk`, `isDoorsLocked`, `vehicleHealthStatus`), formats telemetry (`outsideTemperatureText`), and exposes an immutable `StateFlow<DashboardUiState>`.
3. **Composables** (`TopBarComponent` via `MainActivity`, `DashboardComponent`, `BatteryComponent`, `TripComponent`, `VehicleStatusScreen`) observe `uiState` via `collectAsState()` and keep leaf cards stateless.

---

## Coding Guidelines for this Repository
* **No Hardcoded Strings:** Externalize 100% of user-facing UI text in `res/values/strings.xml` using `stringResource(R.string.key)`.
* **Flexible Responsive Layouts:** Use `fillMaxWidth()` and `verticalScroll(rememberScrollState())` rather than fixed screen width constraints.
* **AAOS Window Insets:** Use `statusBarsPadding()` and `navigationBarsPadding()` so UI components clear AAOS system bars and HVAC controls.
