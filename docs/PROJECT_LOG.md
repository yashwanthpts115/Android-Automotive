# EV_Dashboard Master Documentation & Project Log

---

## 1. Code Changes Log

### Session 1 - Project Context Setup & UI Code Hygiene
- **Date:** February 2025
- **Summary of Changes:**
  - Standardized project skill context file under `.agent/skills/ev_dashboard_context.md`.
  - Created master project log (`docs/PROJECT_LOG.md`) for change tracking and bug resolution.
  - Performed static analysis and removed unused imports across key composable files (`MainActivity.kt`, `TopComponent.kt`, `BatteryComponent.kt`, `TyrePressureCard.kt`, `WeeklyDistanceCard.kt`).
  - Cleaned up formatting and spacing in `BottomNavigationBar.kt`.
- **Affected Files:**
  - `.agent/skills/ev_dashboard_context.md` [NEW]
  - `docs/PROJECT_LOG.md` [NEW]
  - `app/src/main/java/com/example/ev_dashboard/MainActivity.kt` [MODIFY]
  - `app/src/main/java/com/example/ev_dashboard/components/TopComponent.kt` [MODIFY]
  - `app/src/main/java/com/example/ev_dashboard/components/battery/BatteryComponent.kt` [MODIFY]
  - `app/src/main/java/com/example/ev_dashboard/components/status/TyrePressureCard.kt` [MODIFY]
  - `app/src/main/java/com/example/ev_dashboard/components/trip/WeeklyDistanceCard.kt` [MODIFY]
  - `app/src/main/java/com/example/ev_dashboard/components/BottomNavigationBar.kt` [MODIFY]
- **Reason for Change:** Establish project documentation standards and ensure clean, warning-free UI codebase.

### Session 2 - Live Telemetry Wiring, Interactive Controls & Dead-Code Cleanup
- **Date:** December 2026
- **Summary of Changes:**
  - **Step 1 (`VehicleHealthCard`):** Parameterized [VehicleHealthCard.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/dashboard/VehicleHealthCard.kt) and wired it in [DashboardComponent.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/dashboard/DashboardComponent.kt) to `vehicleHealthStatus`, `isDoorsLocked`, and `isTyresOk`. Added `DOOR_LOCK` + `DOOR_POS` tracking in [VehicleCheckRepository.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/VehicleCheckRepository.kt) and derived `vehicleHealthStatus` in [DashboardViewModel.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/viewmodel/DashboardViewModel.kt).
  - **Step 2 (`VehicleCheckCard`):** Added `isWarning` to `VehicleCheckItem` in [VehicleCheckCard.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/VehicleCheckCard.kt) and wired [VehicleStatusComponent.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/VehicleStatusComponent.kt) so the top pill switches to `"ATTENTION REQUIRED"` with warning colors when items show `"Open"` or `"Unfastened"`.
  - **Step 3 (`BatteryComponent` & `ChargingLimitCard`):** Wired [BatteryComponent.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/battery/BatteryComponent.kt) to `uiState.chargingStatus` and `uiState.isConnected`, made [CurrentChargingStatus.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/battery/CurrentChargingStatus.kt) reactive to `isConnected`, and added AAOS `48.dp` `-`/`+` limit controls to [ChargingLimitCard.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/battery/ChargingLimitCard.kt) calling `viewModel::updateChargingLimit`.
  - **Step 4 (`TopBarComponent`):** Replaced static `"10:30 • LTE • 24°C"` with live system clock, `ConnectivityManager` network status, and VHAL `ENV_OUTSIDE_TEMPERATURE` via [EnvironmentRepository.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/EnvironmentRepository.kt), [TopBarComponent.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/TopBarComponent.kt), [MainActivity.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/MainActivity.kt), and [AndroidManifest.xml](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/AndroidManifest.xml).
  - **Step 5 (`DashboardViewModel` Cleanup):** Removed unused `selectGear`, `getGear`, and `updateSpeed` methods from [DashboardViewModel.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/viewmodel/DashboardViewModel.kt).
  - **Unit Tests:** Added [VehicleCheckRepositoryTest.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/test/java/com/example/ev_dashboard/repository/VehicleCheckRepositoryTest.kt) and [EnvironmentRepositoryTest.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/test/java/com/example/ev_dashboard/repository/EnvironmentRepositoryTest.kt) (25 unit tests passing).
- **Learning & Reference Doc:** [docs/TELEMETRY_WIRING_LEARNING_LOG.md](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/docs/TELEMETRY_WIRING_LEARNING_LOG.md)

---

## 2. Bugs & Issues Tracker

| Bug ID | Description | Root Cause | Status | Fix / Resolution Notes |
| :--- | :--- | :--- | :--- | :--- |
| **BUG-001** | Unused imports in UI components (`width`, `Spacer`, `Arrangement`, `composed`, `BorderStroke`). | Leftover import statements during layout prototyping. | **Fixed** | Removed unused import directives across affected UI files. |
| **BUG-002** | Redundant wrapper function `StatusComponent` delegating to `VehicleStatusScreen`. | Duplicate screen entry point declaration. | **Tracked** | Maintained for backward compatibility; `AppNavHost` uses `VehicleStatusScreen`. |
| **BUG-003** | Git repository uninitialized in working tree. | Missing `.git` folder initialization. | **Fixed** | Initialized repository via `git init` and configured initial tracking. |
| **BUG-004** | Hardcoded UI cards (`VehicleHealthCard`, `VehicleCheckCard` pill, `BatteryComponent` charging button, `ChargingLimitCard`, `TopBarComponent`). | UI components were not wired to `DashboardUiState` or live system/VHAL flows. | **Fixed** | Wired all 5 areas to reactive state, VHAL repositories, and system observers. |

---

## 3. Current Project State

### What Works Right Now
- **Navigation:** 4-tab bottom navigation (Dashboard, Battery, Trips, Status) sharing a single `DashboardViewModel` instance from `MainActivity`.
- **Top Bar:** Live system clock, `ConnectivityManager` network indicator (`Wi-Fi`, `LTE`, `ETH`, `Offline`), and VHAL outside temperature (`ENV_OUTSIDE_TEMPERATURE` with `--°C` fallback).
- **Dashboard Screen:** Live VHAL speed (`PERF_VEHICLE_SPEED`), gear (`CURRENT_GEAR` / `GEAR_SELECTION`), battery & trip cards, and reactive `VehicleHealthCard` (`ALL NORMAL` vs `ATTENTION`).
- **Battery Screen:** Dynamic charging status badge/hint and interactive `ChargingLimitCard` (`50%–100%` in `5%` steps with `48.dp` AAOS touch targets).
- **Trips Screen:** Today's trip overview, recent trip log cards, and weekly distance bar chart visualization.
- **Status Screen:** Reactive `VehicleCheckCard` (`ALL SYSTEMS OK` vs `ATTENTION REQUIRED`) and 4-wheel `TyrePressureCard` with critical-low thresholds and unit conversion.

### Next Steps
1. Wire live EV battery & charging VHAL properties (`EV_BATTERY_LEVEL`, `EV_CHARGE_PORT_CONNECTED`) with `CAR_ENERGY` / `CAR_ENERGY_PORTS` permissions.
2. Connect trip analytics (`TodayTripCard`, `RecentTripsCard`, `WeeklyDistanceCard`) to real distance/time accumulation.
3. Add Compose UI tests for `VehicleHealthCard`, `VehicleCheckCard`, and `ChargingLimitCard`.
