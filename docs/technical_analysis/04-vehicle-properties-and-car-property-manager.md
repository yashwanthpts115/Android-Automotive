# 04. Vehicle Property Integration & `CarPropertyManager` API Analysis

This document catalogs every `VehiclePropertyIds` constant actually implemented in `EV_Dashboard`, explicitly marks unimplemented domains (Battery, HVAC), and explains every `CarPropertyManager` API used in the codebase.

---

## 1. Master Inventory of Implemented VHAL Properties (14 Active Constants)

All property IDs below were verified against `android.car.VehiclePropertyIds` in Android SDK 37 (`android.car.jar`).

| # | Domain / Repo | `VehiclePropertyIds` Constant | Decimal ID | Hex ID | Data Type | Area Type | Access Mode (AOSP) | Required Permission |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| 1 | Speed (`SpeedRepository`) | `PERF_VEHICLE_SPEED` | `291504647` | `0x11600207` | `Float` (m/s) | `GLOBAL` (`0`) | `READ` | `android.car.permission.CAR_SPEED` |
| 2 | Gear (`GearRepository`) | `CURRENT_GEAR` | `289408001` | `0x11400401` | `Int` (`VehicleGear`) | `GLOBAL` (`0`) | `READ` | `android.car.permission.CAR_POWERTRAIN` |
| 3 | Gear (`GearRepository`) | `GEAR_SELECTION` | `289408000` | `0x11400400` | `Int` (`VehicleGear`) | `GLOBAL` (`0`) | `READ` (standard AAOS) | `android.car.permission.CAR_POWERTRAIN` (read) / `CONTROL_CAR_POWERTRAIN` (privileged) |
| 4 | Tyres (`TyrePressureRepository`) | `TIRE_PRESSURE` | `392168201` | `0x17600309` | `Float` (kPa) | `WHEEL` (`1,2,4,8`) | `READ` | `android.car.permission.CAR_TIRES` |
| 5 | Tyres (`TyrePressureRepository`) | `TIRE_PRESSURE_DISPLAY_UNITS` | `289408514` | `0x11400602` | `Int` (`VehicleUnit`) | `GLOBAL` (`0`) | `READ_WRITE` / `READ` | `android.car.permission.READ_CAR_DISPLAY_UNITS` |
| 6 | Tyres (`TyrePressureRepository`) | `CRITICALLY_LOW_TIRE_PRESSURE` | `392168202` | `0x1760030A` | `Float` (kPa) | `WHEEL` (`1,2,4,8`) | `READ` (often `STATIC`) | `android.car.permission.CAR_TIRES` |
| 7 | Check (`VehicleCheckRepository`) | `DOOR_POS` | `373295872` | `0x16400B00` | `Int` | `DOOR` | `READ_WRITE` / `READ` | `android.car.permission.CONTROL_CAR_DOORS` |
| 8 | Check (`VehicleCheckRepository`) | `DOOR_LOCK` | `371198722` | `0x16200B02` | `Boolean` | `DOOR` | `READ_WRITE` / `READ` | `android.car.permission.CONTROL_CAR_DOORS` |
| 9 | Check (`VehicleCheckRepository`) | `WINDOW_POS` | `322964416` | `0x13400BC0` | `Int` | `WINDOW` | `READ_WRITE` / `READ` | *(Note: `CONTROL_CAR_WINDOWS` is NOT declared in Manifest!)* |
| 10 | Check (`VehicleCheckRepository`) | `HEADLIGHTS_STATE` | `289410560` | `0x11400E00` | `Int` | `GLOBAL` (`0`) | `READ` | `android.car.permission.CAR_EXTERIOR_LIGHTS` |
| 11 | Check (`VehicleCheckRepository`) | `SEAT_BELT_BUCKLED` | `354421634` | `0x15200B82` | `Boolean` | `SEAT` | `READ` / `READ_WRITE` | `android.car.permission.CONTROL_CAR_SEATS` |
| 12 | Check (`VehicleCheckRepository`) | `PARKING_BRAKE_ON` | `287310850` | `0x11200402` | `Boolean` | `GLOBAL` (`0`) | `READ` | `android.car.permission.CAR_POWERTRAIN` |
| 13 | Check (`VehicleCheckRepository`) | `BRAKE_PEDAL_COMPRESSION_PERCENTAGE` | `291504912` | `0x11600310` | `Float` (0..100%) | `GLOBAL` (`0`) | `READ` | `android.car.permission.CAR_DYNAMICS_STATE` *(Not in Manifest!)* |
| 14 | Env (`EnvironmentRepository`) | `ENV_OUTSIDE_TEMPERATURE` | `291505923` | `0x11600703` | `Float` (°C) | `GLOBAL` (`0`) | `READ` | `android.car.permission.CAR_EXTERIOR_ENVIRONMENT` |

> **Important Audit Finding:** Notice items #9 (`WINDOW_POS`) and #13 (`BRAKE_PEDAL_COMPRESSION_PERCENTAGE`) are subscribed in `VehicleCheckRepository`, but `CONTROL_CAR_WINDOWS` and `CAR_DYNAMICS_STATE` are not declared in `AndroidManifest.xml`, so `VehicleCheckRepository` relies on its `try/catch` blocks to fail gracefully if `CarService` denies those properties.

---

## 2. Detailed Domain-by-Domain Property Analysis

### A. Vehicle Speed (`SpeedRepository.kt`)
1. **Property Name & Constant:** `VehiclePropertyIds.PERF_VEHICLE_SPEED` (`291504647` / `0x11600207`).
2. **Data Type & Units:** `Float` in **meters per second (m/s)**.
3. **Property Area & Access:** `VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL` (`0`), Read-only (`READ`).
4. **Required Permission:** `android.car.permission.CAR_SPEED` (declared in `AndroidManifest.xml`).
5. **Conversion (m/s -> km/h):** `convertMsToKmh(speedMs: Float)` returns `0` if `speedMs < 0f || speedMs.isNaN()`, otherwise `(speedMs * 3.6f).roundToInt()`.
6. **Repository Function & Initial Read:** [`SpeedRepository.register(manager)`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/SpeedRepository.kt#L35) checks `isPropertyAvailable(PERF_VEHICLE_SPEED, VEHICLE_AREA_TYPE_GLOBAL)` and calls `manager.getFloatProperty(...)`.
7. **Callback Implementation:** `speedCallback` attempts `registerCallback(..., SENSOR_RATE_ONCHANGE)` first and falls back to `SENSOR_RATE_NORMAL` if that fails/throws (important because `PERF_VEHICLE_SPEED` is often `CONTINUOUS`, where `SENSOR_RATE_ONCHANGE` may be rejected or clamped by `CarPropertyManager`).
8. **StateFlow -> ViewModel -> UI:** `_currentSpeedKmh` (`MutableStateFlow(0)`) -> `CarRepository.currentSpeedKmh` -> `DashboardViewModel` updates `DashboardUiState.speedKmh` -> `DashboardComponent` -> `CurrentSpeedCard(speed = uiState.speedKmh)`.
9. **Error Handling:** Catches `SecurityException` (missing `CAR_SPEED`) and general `Exception`; logs `onErrorEvent` with hex property ID.

---

### B. Gear Selection and Current Gear (`GearRepository.kt`)
1. **Property Names & Constants:**
   - `VehiclePropertyIds.CURRENT_GEAR` (`289408001` / `0x11400401`) — actual engaged transmission gear.
   - `VehiclePropertyIds.GEAR_SELECTION` (`289408000` / `0x11400400`) — driver's shift lever position.
2. **Data Type & Mapping:** `Int` (`VehicleGear` bitmask values), mapped via `mapRawToDriveMode` and `mapDriveModeToRaw`:
   - `4` -> `DriveMode.PARK` (`"PARK • P"`)
   - `2` -> `DriveMode.REVERSE` (`"REVERSE • R"`)
   - `1` -> `DriveMode.NEUTRAL` (`"NEUTRAL • N"`)
   - `8, 16, 32, 64, 128` (and `else`) -> `DriveMode.DRIVE` (`"DRIVE • D"`)
3. **Property Area & Access:** `VEHICLE_AREA_TYPE_GLOBAL`. Both are `READ_ONLY` in standard AAOS.
4. **Required Permission:** `android.car.permission.CAR_POWERTRAIN` (read). `CONTROL_CAR_POWERTRAIN` is also declared in `AndroidManifest.xml`, but is a privileged signature permission and still cannot override a `READ_ONLY` VHAL config.
5. **Repository Functions:**
   - `register(manager)`: Checks `CURRENT_GEAR` first, else `GEAR_SELECTION` for initial `getIntProperty`, then registers `gearCallback` for both with `SENSOR_RATE_ONCHANGE`.
   - `setGear(targetMode)`: Explicitly checks `config.access == VEHICLE_PROPERTY_ACCESS_WRITE || READ_WRITE` before calling `manager.setProperty(Int::class.java, GEAR_SELECTION, GLOBAL, rawCode)`. If read-only, logs a warning and returns **without** mutating `_currentGear`.
6. **Callback -> StateFlow -> ViewModel -> UI:** `gearCallback.onChangeEvent` updates `_currentGear.value = newMode` for both `CURRENT_GEAR` and `GEAR_SELECTION`. `DashboardViewModel` updates `DashboardUiState.driveMode`, rendered inside `CurrentSpeedCard`'s bottom pill (`buttonTitle = uiState.driveMode.label`). Tapping the pill calls `viewModel.cycleDriveMode()` -> `carRepository.setGear(nextMode)`.
7. **Error Handling:** Individual `try/catch` blocks around `CURRENT_GEAR` and `GEAR_SELECTION` registration; `setGear()` catches `SecurityException` and `Exception` without faking local state.

---

### C. Tyre Pressure (`TyrePressureRepository.kt`)
1. **Properties Used:**
   - `VehiclePropertyIds.TIRE_PRESSURE` (`392168201` / `0x17600309`) — `Float` in **kPa**, per wheel area.
   - `VehiclePropertyIds.TIRE_PRESSURE_DISPLAY_UNITS` (`289408514` / `0x11400602`) — `Int` (`VehicleUnit.KILOPASCAL`, `PSI`, or `BAR`), `GLOBAL`.
   - `VehiclePropertyIds.CRITICALLY_LOW_TIRE_PRESSURE` (`392168202` / `0x1760030A`) — `Float` in **kPa**, per wheel area.
2. **Wheel Area IDs (`WHEEL_AREAS`):**
   - `VehicleAreaWheel.WHEEL_LEFT_FRONT` -> `_frontLeft` (`"Front left"`)
   - `VehicleAreaWheel.WHEEL_RIGHT_FRONT` -> `_frontRight` (`"Front right"`)
   - `VehicleAreaWheel.WHEEL_LEFT_REAR` -> `_rearLeft` (`"Rear left"`)
   - `VehicleAreaWheel.WHEEL_RIGHT_REAR` -> `_rearRight` (`"Rear right"`)
3. **Permissions:** `android.car.permission.CAR_TIRES` (for `TIRE_PRESSURE` and `CRITICALLY_LOW_TIRE_PRESSURE`) and `android.car.permission.READ_CAR_DISPLAY_UNITS` (for `TIRE_PRESSURE_DISPLAY_UNITS`).
4. **Unit Conversion:** `formatPressureText(kpa, displayUnit)` defaults to `VehicleUnit.PSI` (`(kpa * 0.145038f).roundToInt()` -> `"35 PSI"`), and also supports `KILOPASCAL` (`"241 kPa"`) and `BAR` (`"2.4 bar"`). Invalid/negative/NaN values return `"--"`.
5. **Critical Low Evaluation:** `isCriticallyLowPressure(pressureKpa, thresholdKpa)` returns `true` when `thresholdKpa != null && thresholdKpa > 0f && pressureKpa <= thresholdKpa`.
6. **Duplicate Callback Prevention:** Uses `registrationLock`, `@Volatile isCallbackRegistered`, and `registeredPropertyIds`:
   - If `isCallbackRegistered && carPropertyManager === manager`, `register()` ignores the duplicate call.
   - If a *different* `CarPropertyManager` arrives, it calls `unregisterInternal()` before re-registering.
7. **API 35+ Compatibility & Sample Rate:** Uses `subscribePropertyEvents` / `unsubscribePropertyEvents` / `event.propertyStatus` on `API >= 35` (`VANILLA_ICE_CREAM`) and falls back to `registerCallback` / `unregisterCallback` / `event.status` on API 34. `resolveSampleRate(config)` handles `CONTINUOUS` vs `ON_CHANGE` vs `STATIC`.
8. **ViewModel & UI Integration:** `DashboardViewModel` collects all 4 wheel `StateFlow`s via `updateTyreUiState`, derives `isTyresOk` (false if any wheel has `isCriticalLow == true`) and `vehicleHealthStatus`. `VehicleStatusScreen` passes the 4 `TyrePressureData` objects to `TyrePressureCard` -> `TyrePressureGrid` -> `TyrePressureItemBox` (displays `"--"` when unavailable; highlights red `CriticalWarningRed` when `isCriticalLow`).
9. **Error Handling:** Per-area `try/catch` for `SecurityException` and `Exception`, checks `isAreaReadable` (both `areaId in config.areaIds`, per-area `access`, and `isPropertyAvailable`), handles unavailable status (`status != STATUS_AVAILABLE`) by clearing `latestPressuresKpa` and resetting pressure to `"--"`.

---

### D. Vehicle Check (`VehicleCheckRepository.kt`)
* **Properties:** `DOOR_POS` (`0x16400B00`), `DOOR_LOCK` (`0x16200B02`), `WINDOW_POS` (`0x13400BC0`), `HEADLIGHTS_STATE` (`0x11400E00`), `SEAT_BELT_BUCKLED` (`0x15200B82`), `PARKING_BRAKE_ON` (`0x11200402`), `BRAKE_PEDAL_COMPRESSION_PERCENTAGE` (`0x11600310`).
* **Aggregations:**
  - `DOOR_POS` + `WINDOW_POS` -> `"Doors & windows"` (`"Open"` with `isWarning = true` vs `"Closed"`).
  - `DOOR_POS` + `DOOR_LOCK` -> `isDoorsLocked` (`evaluateDoorsLocked` returns `false` if any door is open OR any door lock is `false`).
  - `HEADLIGHTS_STATE` -> `"Exterior lights"` (`"Off"`, `"On"`, `"Auto"`).
  - `SEAT_BELT_BUCKLED` -> `"Seat belts"` (`"Unfastened"` with `isWarning = true` vs `"Fastened"`).
  - `PARKING_BRAKE_ON` + `BRAKE_PEDAL_COMPRESSION_PERCENTAGE` -> `"Brake system"` (`"Park Brake"`, `"Pressed"`, `"Normal"`).
* **Note:** `VehicleCheckRepository` uses the legacy `registerCallback`/`unregisterCallback` calls directly (without the API 35 `subscribePropertyEvents` branch used in `TyrePressureRepository` and `EnvironmentRepository`).

---

### E. Environment / Outside Temperature (`EnvironmentRepository.kt`)
* **Property:** `VehiclePropertyIds.ENV_OUTSIDE_TEMPERATURE` (`291505923` / `0x11600703`), `Float` in `°C`, `GLOBAL` area, permission `CAR_EXTERIOR_ENVIRONMENT`.
* **Validation & Formatting:** `isValidTemperature` checks `-100f..100f` and non-NaN; `formatTemperatureText` formats `"24°C"` or `"--°C"` when `null`/unavailable.
* **UI Display:** `DashboardViewModel` formats `outsideTemperatureText` -> `MainActivity` -> `rememberLiveTopBarStatus` -> `TopBarComponent`.

---

### F. Battery — **NOT IMPLEMENTED in VHAL**
* **Current Status:** **No battery-related `VehiclePropertyIds` are implemented anywhere in `EV_Dashboard`.** (No `EV_BATTERY_LEVEL`, `EV_BATTERY_CAPACITY`, `EV_CHARGE_PORT_CONNECTED`, `EV_CHARGE_STATE`, `RANGE_REMAINING`, or `CAR_ENERGY` / `CAR_ENERGY_PORTS` permission exists in the code or manifest.)
* **What Exists Instead:** `DashboardUiState` holds static/default values: `batteryPercent = 85`, `estimatedRangeKm = 320`, `chargingStatus = "Not connected"`, `isConnected = false`, and `chargingLimitPercent = 80` (updatable locally in memory via `DashboardViewModel.updateChargingLimit()`).
* **Theoretical AAOS Note:** To wire live EV battery telemetry in AAOS, an app would declare `android.car.permission.CAR_ENERGY` / `CAR_ENERGY_PORTS` and observe `EV_BATTERY_LEVEL` (Wh), `INFO_EV_BATTERY_CAPACITY` (Wh, `STATIC`), `EV_CHARGE_PORT_CONNECTED` (Boolean), and `RANGE_REMAINING` (m).

---

### G. HVAC — **NOT IMPLEMENTED**
* **Current Status:** **No HVAC properties (`HVAC_AC_ON`, `HVAC_TEMPERATURE_SET`, `HVAC_FAN_SPEED`, etc.) and no HVAC repository, ViewModel state, or UI controls exist in `EV_Dashboard`.**
* **Theoretical AAOS Note:** In AAOS, HVAC properties belong to `VehicleAreaType.VEHICLE_AREA_TYPE_SEAT` (or cabin zones) and require privileged permission `android.car.permission.CONTROL_CAR_CLIMATE` (which generally restricts third-party non-system apps from writing `HVAC_*` properties unless signed/privileged as an OEM system app).

---

## 3. `CarPropertyManager` APIs — Detailed Reference in `EV_Dashboard`

| API / Type | Sync vs Async / Callback | Where Used in `EV_Dashboard` | Execution & Error Behavior |
| :--- | :--- | :--- | :--- |
| `getCarPropertyConfig(propertyId)` | Synchronous IPC read (cached in `CarPropertyManager` / `CarService`) | `GearRepository.setGear`, `TyrePressureRepository`, `VehicleCheckRepository`, `EnvironmentRepository` | Returns `CarPropertyConfig<*>?`. Returns `null` if property is unsupported on the vehicle/emulator. Used to inspect `areaIds`, `access`, `getAreaIdConfig(areaId)`, `changeMode`, and min/max sample rates. |
| `isPropertyAvailable(propertyId, areaId)` | Synchronous IPC check | `GearRepository`, `SpeedRepository`, `TyrePressureRepository`, `VehicleCheckRepository`, `EnvironmentRepository` | Returns `Boolean` indicating whether the sensor/area is currently `STATUS_AVAILABLE`. Does **not** prove read/write access on its own (hence `isAreaReadable` checks `config.access` + `getAreaIdConfig` first). |
| `getIntProperty(propId, areaId)` / `getFloatProperty(propId, areaId)` / `getProperty<Any>(propId, areaId)` | **Synchronous** read (blocks caller until `CarService`/VHAL replies) | Initial state reads inside `register(manager)` across all 5 repositories (and `GearRepository.getGear()`) | Performs an immediate read so UI shows real values before the first change event fires. Can throw `SecurityException` (missing permission) or `IllegalArgumentException` / `CarInternalErrorException`. `EV_Dashboard` catches these cleanly per-property. |
| `setProperty(clazz, propId, areaId, value)` | **Asynchronous** write request (returns after `CarService` submits/validates write; confirmation arrives via callback) | `GearRepository.setGear()` (`GEAR_SELECTION`) only | Checks `config.access` (`WRITE` or `READ_WRITE`) first. In standard AAOS `GEAR_SELECTION` is `READ_ONLY`, so `setProperty` is skipped with a warning log. If called without privileged permission, throws `SecurityException`. |
| `registerCallback(cb, propId, rate)` / `subscribePropertyEvents(propId, rate, cb)` | **Callback-based** event subscription | `register(manager)` in all 5 repositories (`TyrePressureRepository` & `EnvironmentRepository` branch on `Build.VERSION.SDK_INT >= 35`) | Registers `CarPropertyEventCallback` with `CarService` at `SENSOR_RATE_ONCHANGE` (`0f`) or `SENSOR_RATE_NORMAL` (`1f`, clamped for `CONTINUOUS` properties). Returns `Boolean` (`false` if unsupported or permission denied). |
| `unregisterCallback(cb)` / `unsubscribePropertyEvents(cb)` | Synchronous local/IPC cleanup | `unregister()` in all 5 repositories | Unregisters **all** properties associated with that callback instance handle. Must receive the exact same `CarPropertyEventCallback` object instance. |
| `CarPropertyValue<*>` & `CarPropertyEventCallback` | Event payload & listener interface | `gearCallback`, `speedCallback`, `tyrePressureCallback`, `vehicleCheckCallback`, `environmentCallback` | `onChangeEvent(event)` inspects `event.propertyId`, `event.areaId`, `event.status` / `event.propertyStatus`, and `event.value`. `onErrorEvent(propertyId, areaId [, errorCode])` logs VHAL write/read errors. |

> **Important Distinction:** `EV_Dashboard` uses **synchronous initial reads** (`getIntProperty`, `getFloatProperty`, `getProperty`) once during `register(manager)`, followed by **callback-based asynchronous updates** (`onChangeEvent`). It does **not** use `CarPropertyManager.getPropertiesAsync(...)` (async batch reads introduced in API 34) and does **not** use polling timers.
