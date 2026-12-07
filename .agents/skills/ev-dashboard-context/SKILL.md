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
├── MainActivity.kt               # Single Activity hosting AppNavHost with Scaffold & Inset handling
├── navigation/
│   ├── AppNavigation.kt          # AppNavHost route definitions for Dashboard, Battery, Trips, Status
│   └── Screen.kt                 # Sealed class Screen destinations (Dashboard, Battery, Trips, Status)
├── repository/
│   └── CarRepository.kt         # Manages Car.createCar(), CarPropertyManager, and currentGear StateFlow
├── viewmodel/
│   ├── DashboardViewModel.kt     # AndroidViewModel managing reactive uiState StateFlow
│   └── DashboardUiState.kt       # Immutable data class DashboardUiState and DriveMode enum
├── components/
│   ├── TopBarComponent.kt        # Top status bar ("VOLT / EV")
│   ├── BottomNavigationBar.kt   # Custom animated 4-tab bottom navigation bar
│   ├── TopComponent.kt           # Reusable screen header component
│   ├── battery/                  # BatteryComponent, ChargingLimitCard, CurrentBatteryCard, CurrentChargingStatus
│   ├── dashboard/                # DashboardComponent, CurrentSpeedCard, CurrentBatteryCard, TripCard, VehicleHealthCard
│   ├── status/                   # VehicleStatusComponent, TyrePressureCard, VehicleCheckCard
│   └── trip/                     # TripComponent, TodayTripCard, WeeklyDistanceCard, RecentTripsCard
└── ui/theme/                     # Color.kt, Theme.kt, Type.kt
```

---

## Core Telemetry Flow

1. **`CarRepository`** connects to `android.car.Car` and listens for `VehiclePropertyIds.CURRENT_GEAR` (`0x11400401`) and `GEAR_SELECTION` (`0x11400400`) VHAL event callbacks (`CarPropertyEventCallback`).
2. **`DashboardViewModel`** collects `CarRepository.currentGear` inside `viewModelScope` and updates `uiState` (`StateFlow<DashboardUiState>`).
3. **Composables** (`DashboardComponent`, `BatteryComponent`, `TripComponent`, `VehicleStatusComponent`) observe `uiState` via `collectAsState()` and render telemetry reactively.

---

## Coding Guidelines for this Repository
* **No Hardcoded Strings:** Externalize 100% of user-facing UI text in `res/values/strings.xml` using `stringResource(R.string.key)`.
* **Flexible Responsive Layouts:** Use `fillMaxWidth()` and `verticalScroll(rememberScrollState())` rather than fixed screen width constraints.
* **AAOS Window Insets:** Use `statusBarsPadding()` and `navigationBarsPadding()` so UI components clear AAOS system bars and HVAC controls.
