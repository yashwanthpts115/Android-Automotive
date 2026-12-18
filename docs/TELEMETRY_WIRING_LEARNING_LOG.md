# EV_Dashboard — Telemetry Wiring Changes & Learning Log

This document records the 5-step upgrade that replaced hardcoded UI placeholders with reactive MVVM state, AAOS VHAL telemetry, and live Android system observers—along with the key engineering lessons and new concepts learned along the way.

---

## 1. Summary of Changes Completed

### Step 1 — Reactive `VehicleHealthCard` & Door-Lock Telemetry
* **Problem:** [`VehicleHealthCard`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/dashboard/VehicleHealthCard.kt) always showed `"ALL NORMAL"`, `"Doors locked"`, and `"Tyres OK"`, even when tyres were critically low or doors were unlocked/open.
* **Changes Made:**
  * Added `VehiclePropertyIds.DOOR_LOCK` subscription and `isAreaReadable` checks to [`VehicleCheckRepository.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/VehicleCheckRepository.kt), combining `DOOR_LOCK` and `DOOR_POS` into `isDoorsLocked`.
  * Updated [`DashboardViewModel.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/viewmodel/DashboardViewModel.kt) to collect `isDoorsLocked` and compute `vehicleHealthStatus` (`"ALL NORMAL"` vs `"ATTENTION"`) whenever door-lock or tyre states change.
  * Parameterized `VehicleHealthCard(healthStatus, isDoorsLocked, isTyresOk)` and wired it in [`DashboardComponent.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/dashboard/DashboardComponent.kt).
  * Added warning string resources in [`strings.xml`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/res/values/strings.xml) and unit tests in [`VehicleCheckRepositoryTest.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/test/java/com/example/ev_dashboard/repository/VehicleCheckRepositoryTest.kt).

### Step 2 — Reactive `VehicleCheckCard` Status Pill
* **Problem:** The `"ALL SYSTEMS OK"` pill in [`VehicleCheckCard.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/VehicleCheckCard.kt) stayed green even when rows displayed `"Open"` or `"Unfastened"`.
* **Changes Made:**
  * Added `val isWarning: Boolean = false` to `VehicleCheckItem` and set `isWarning = true` in [`VehicleCheckRepository.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/VehicleCheckRepository.kt) for open doors/windows and unfastened seat belts.
  * Updated `VehicleCheckCard` and [`VehicleStatusComponent.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/status/VehicleStatusComponent.kt) to switch the pill to `"ATTENTION REQUIRED"` with warning colors (`#FF6B6B` on `#4A202A`) when any warning is present.

### Step 3 — Reactive Battery Charging Status & Interactive `ChargingLimitCard`
* **Problem:** [`BatteryComponent.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/battery/BatteryComponent.kt) hardcoded `"CHARGING OFF"` instead of `uiState.chargingStatus`, [`CurrentChargingStatus.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/battery/CurrentChargingStatus.kt) ignored `isConnected`, and [`ChargingLimitCard.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/battery/ChargingLimitCard.kt) was a static bar while `DashboardViewModel.updateChargingLimit` went unused.
* **Changes Made:**
  * Wired `CurrentSpeedCard`'s `buttonTitle` to `uiState.chargingStatus.uppercase()` and updated [`CurrentSpeedCard.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/dashboard/CurrentSpeedCard.kt) to use `widthIn(min = 110.dp)` so longer labels never clip.
  * Added `isConnected: Boolean` to `CurrentChargingStatus` so the hint and badge (`IDLE` vs `CONNECTED`) update reactively.
  * Added AAOS-compliant `48.dp` `-` / `+` stepper buttons (`5%` steps, clamped `50%–100%`, `12.dp` spacing, accessibility `contentDescription`) to `ChargingLimitCard`, wired to `viewModel::updateChargingLimit`.

### Step 4 — Live `TopBarComponent` (Clock, Network & Outside Temperature)
* **Problem:** [`TopBarComponent.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/TopBarComponent.kt) displayed a static string `"10:30 • LTE • 24°C"`.
* **Changes Made:**
  * Declared `ACCESS_NETWORK_STATE` and `android.car.permission.CAR_EXTERIOR_ENVIRONMENT` in [`AndroidManifest.xml`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/AndroidManifest.xml).
  * Created [`EnvironmentRepository.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/EnvironmentRepository.kt) to observe `VehiclePropertyIds.ENV_OUTSIDE_TEMPERATURE` (`--°C` fallback when unavailable) and registered it in [`CarRepository.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/CarRepository.kt).
  * Added `outsideTemperatureText` to [`DashboardUiState.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/viewmodel/DashboardUiState.kt) and subscribed in `DashboardViewModel`.
  * Added lifecycle-safe `BroadcastReceiver` (clock ticks) and `ConnectivityManager.NetworkCallback` (`Wi-Fi`, `LTE`, `ETH`, `Offline`) observers in `TopBarComponent.kt`, sharing one `DashboardViewModel` instance in [`MainActivity.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/MainActivity.kt).
  * Added [`EnvironmentRepositoryTest.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/test/java/com/example/ev_dashboard/repository/EnvironmentRepositoryTest.kt).

### Step 5 — Cleanup of Unused `DashboardViewModel` Methods
* **Problem:** [`DashboardViewModel.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/viewmodel/DashboardViewModel.kt) contained unused methods (`selectGear`, `getGear`, `updateSpeed`).
* **Changes Made:**
  * Removed `selectGear`, `getGear`, and `updateSpeed` (keeping `updateChargingLimit`, now used in Step 3, and `cycleDriveMode`).

---

## 2. What Was Learned (Engineering Takeaways)

1. **State Hoisting vs. Hardcoded Leaf Cards:**
   * A ViewModel field (`uiState.isTyresOk`) has zero effect unless the parent screen explicitly passes it into the leaf composable (`DashboardComponent` → `VehicleHealthCard`). Keeping leaf cards stateless (parameters in, lambdas out) makes previews and testing trivial.
2. **Deriving Composite UI State in the ViewModel:**
   * Combining `isDoorsLocked` and `isTyresOk` inside `DashboardViewModel` (`resolveVehicleHealthStatus`) ensures every screen sees one consistent source of truth rather than duplicating business logic inside Composables.
3. **Locale-Independent Warning Flags:**
   * Checking `item.isWarning` (a boolean on `VehicleCheckItem`) instead of matching strings like `"Open"` prevents subtle bugs when labels are localized or reworded.
4. **Preventing Text Clipping on Dynamic Pills:**
   * Fixed `.width(110.dp)` works for short placeholder strings (`"DRIVE • D"`), but clips dynamic text (`"ATTENTION REQUIRED"` or `"NOT CONNECTED"`). Switching to `.widthIn(min = ...)` + horizontal padding keeps the baseline design while scaling safely.
5. **Respecting AAOS Telemetry Integrity:**
   * Removing `updateSpeed()` reinforces that safety-critical telemetry (`speedKmh`) must flow strictly from VHAL (`SpeedRepository` → `PERF_VEHICLE_SPEED`), never from arbitrary UI/ViewModel overrides.
6. **Sharing One ViewModel Across `Scaffold` TopBar & `NavHost`:**
   * Creating `val dashboardViewModel: DashboardViewModel = viewModel()` at the `MainActivity` `setContent` level and passing it to `AppNavHost` lets `TopBarComponent` and all 4 screens share the same `CarRepository` connection without duplicate Binder registrations.

---

## 3. New APIs & Concepts Learned

| Area | API / Pattern | Why It Matters |
| :--- | :--- | :--- |
| **AAOS Door Lock** | `VehiclePropertyIds.DOOR_LOCK` + `DOOR_POS` | Closed doors (`DOOR_POS == 0`) can still be unlocked (`DOOR_LOCK == false`). Combining both gives true `"Doors locked"` status. |
| **AAOS Ambient Temp** | `VehiclePropertyIds.ENV_OUTSIDE_TEMPERATURE` | Requires `CAR_EXTERIOR_ENVIRONMENT` permission and `isAreaReadable` (`config.access`, `getAreaIdConfig`, `isPropertyAvailable`) checks, with `"--°C"` fallback on devices without the sensor. |
| **Android 15+ Car API** | `subscribePropertyEvents` / `unsubscribePropertyEvents` / `propertyStatus` | Replaces deprecated `registerCallback` / `unregisterCallback` / `status` on `Build.VERSION_CODES.VANILLA_ICE_CREAM` (API 35+). |
| **Compose Lifecycle Observers** | `DisposableEffect` + `ContextCompat.registerReceiver` + `ConnectivityManager.NetworkCallback` | Safely subscribes to minute clock ticks (`ACTION_TIME_TICK`) and default network changes and guarantees unregistration in `onDispose`. |
| **AAOS Touch Targets** | `Modifier.size(48.dp)` + `12.dp` spacing + `semantics { contentDescription }` | Meets AAOS distraction/accessibility minimums for interactive controls (`ChargingLimitCard` `-`/`+` buttons) in moving vehicles. |
| **JVM Unit Testing Safety** | Guarding `android.util.Log` + extracting pure helpers (`evaluateDoorsLocked`, `formatTemperatureText`) | Allows fast local JVM unit tests (`testDebugUnitTest`) without needing Robolectric or mocked `Log` classes. |
