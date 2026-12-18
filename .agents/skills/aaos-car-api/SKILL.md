---
name: aaos-car-api
description: Guidelines for Android Automotive OS (AAOS) Car API, CarPropertyManager, VHAL property reads, access checks, and safety protections.
---

# AAOS Car API & VHAL Integration Standards

## Activation Conditions
Activate this skill whenever working with `android.car.Car`, `CarPropertyManager`, `VehiclePropertyIds`, or vehicle CAN bus hardware telemetry in EV_Dashboard.

---

## 1. Car Service Lifecycle & Connection

Always use `Car.createCar(context)` synchronously for fast connection on Android Automotive OS, with an asynchronous `ServiceConnection` fallback for binder initialization:

```kotlin
private fun connectToCarService() {
    try {
        val car = Car.createCar(context)
        if (car != null) {
            this.carInstance = car
            initializeCarPropertyManager(car)
        } else {
            carInstance = Car.createCar(context, serviceConnection)
        }
    } catch (e: Exception) {
        Log.e(TAG, "Error connecting to Car API: ${e.message}", e)
    }
}
```

When disconnecting or destroying the repository context, cleanly unregister callbacks using the exact same listener handle instance before releasing the Binder connection:

```kotlin
fun disconnect() {
    try {
        carPropertyManager?.unregisterCallback(gearCallback)
        carInstance?.disconnect()
    } catch (e: Exception) {
        Log.e(TAG, "Error disconnecting Car service: ${e.message}", e)
    } finally {
        carInstance = null
        carPropertyManager = null
    }
}
```

---

## 2. Standard Vehicle Gear Properties & Read-Only Access

Standard Android Automotive OS (AOSP) VHAL defines two distinct vehicle gear properties:

| Property ID | Property Constant | Access Mode | Read Permission | Telemetry Scope |
| :--- | :--- | :--- | :--- | :--- |
| `0x11400401` | `VehiclePropertyIds.CURRENT_GEAR` | `READ_ONLY` | `Car.PERMISSION_POWERTRAIN` | Actual engaged gearbox gear |
| `0x11400400` | `VehiclePropertyIds.GEAR_SELECTION` | `READ_ONLY` | `Car.PERMISSION_POWERTRAIN` | Driver shift lever position intent |

### Critical Telemetry Rules
* **`CURRENT_GEAR` vs `GEAR_SELECTION`:** `CURRENT_GEAR` (`0x11400401`) represents the actual transmission gear engaged by the gearbox. `GEAR_SELECTION` (`0x11400400`) represents the driver's shift lever position intent.
* **Standard Properties Are Read-Only:** In standard AOSP AAOS specification, both `CURRENT_GEAR` and `GEAR_SELECTION` are `READ_ONLY`. Do NOT attempt to call `setProperty()` on standard gear properties.
* **Privileged Permissions Do Not Override Access:** The permission `android.car.permission.CONTROL_CAR_POWERTRAIN` is a privileged system permission, but possessing it does NOT make a `READ_ONLY` property writable.
* **No Unconfirmed Fallbacks:** Never update local UI state to a requested gear as fallback upon a failed or unavailable write. Local UI state must reflect only valid VHAL-reported property updates.
* **VHAL-Reported Values vs Physical State:** Callbacks (`onChangeEvent`) and property reads (`getIntProperty`) provide values reported by VHAL/CarPropertyService. They reflect VHAL state, which is distinct from independent mechanical hardware verification.

---

## 3. Property Configuration & Area Access Validation

Before attempting to read any vehicle property, perform comprehensive property and area access validation:

```kotlin
fun inspectPropertyAccess(manager: CarPropertyManager, propertyId: Int, targetAreaId: Int = VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL): Boolean {
    // 1. Retrieve property configuration
    val config = manager.getCarPropertyConfig(propertyId) ?: return false

    // 2. Check property-level access
    val propAccess = config.access // CarPropertyConfig.VEHICLE_PROPERTY_ACCESS_READ (1), WRITE (2), READ_WRITE (3), NONE (0)
    
    // 3. Inspect supported area IDs
    val supportedAreaIds: IntArray = config.areaIds
    if (targetAreaId !in supportedAreaIds) return false

    // 4. Check area-level access
    val areaConfig = config.getAreaIdConfig(targetAreaId)
    val areaAccess = areaConfig?.access ?: propAccess

    // 5. Check runtime property availability in area (Area ID 0 for global properties)
    val isAvailable = manager.isPropertyAvailable(propertyId, targetAreaId)

    return isAvailable && (areaAccess == CarPropertyConfig.VEHICLE_PROPERTY_ACCESS_READ || areaAccess == CarPropertyConfig.VEHICLE_PROPERTY_ACCESS_READ_WRITE)
}
```

> **Note:** Calling `manager.isPropertyAvailable(propertyId, areaId)` alone does NOT establish whether a property is readable or writable. Both property-level (`config.access`) and area-level access (`getAreaIdConfig(areaId).access`) MUST be explicitly evaluated.

---

## 4. Registering Event Callbacks

Register a `CarPropertyEventCallback` instance handle for telemetry updates:

```kotlin
val gearCallback = object : CarPropertyManager.CarPropertyEventCallback {
    override fun onChangeEvent(event: CarPropertyValue<*>) {
        val rawVal = (event.value as? Int) ?: return
        val newMode = mapRawToDriveMode(rawVal)

        when (event.propertyId) {
            VehiclePropertyIds.CURRENT_GEAR -> {
                Log.d(TAG, "VHAL CURRENT_GEAR update: ${newMode.label} (raw: $rawVal)")
                _currentGear.value = newMode
            }
            VehiclePropertyIds.GEAR_SELECTION -> {
                Log.d(TAG, "VHAL GEAR_SELECTION update: ${newMode.label} (raw: $rawVal)")
            }
        }
    }

    override fun onErrorEvent(propertyId: Int, areaId: Int) {
        Log.e(TAG, "VHAL error event for property: 0x${Integer.toHexString(propertyId)} in area $areaId")
    }
}

manager.registerCallback(gearCallback, VehiclePropertyIds.CURRENT_GEAR, CarPropertyManager.SENSOR_RATE_ONCHANGE)
manager.registerCallback(gearCallback, VehiclePropertyIds.GEAR_SELECTION, CarPropertyManager.SENSOR_RATE_ONCHANGE)
```

---

## 5. Additional Active VHAL Properties & API 35+ Subscription Pattern

### Active Telemetry Properties in EV_Dashboard
| Repository | VHAL Property IDs | Manifest Permission |
| :--- | :--- | :--- |
| `SpeedRepository` | `PERF_VEHICLE_SPEED` | `android.car.permission.CAR_SPEED` |
| `TyrePressureRepository` | `TIRE_PRESSURE`, `TIRE_PRESSURE_DISPLAY_UNITS`, `CRITICALLY_LOW_TIRE_PRESSURE` | `android.car.permission.CAR_TIRES`, `READ_CAR_DISPLAY_UNITS` |
| `VehicleCheckRepository` | `DOOR_POS`, `DOOR_LOCK`, `WINDOW_POS`, `HEADLIGHTS_STATE`, `SEAT_BELT_BUCKLED`, `PARKING_BRAKE_ON`, `BRAKE_PEDAL_COMPRESSION_PERCENTAGE` | `CONTROL_CAR_DOORS`, `CAR_EXTERIOR_LIGHTS`, `CONTROL_CAR_SEATS` |
| `EnvironmentRepository` | `ENV_OUTSIDE_TEMPERATURE` | `android.car.permission.CAR_EXTERIOR_ENVIRONMENT` |

### API 35 (`VANILLA_ICE_CREAM`) Callback Compatibility
On Android 15+ (API 35+), `registerCallback`, `unregisterCallback`, and `CarPropertyValue.status` are deprecated in favor of `subscribePropertyEvents`, `unsubscribePropertyEvents`, and `propertyStatus`:

```kotlin
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
    manager.subscribePropertyEvents(propertyId, sampleRate, callback)
} else {
    @Suppress("DEPRECATION")
    manager.registerCallback(callback, propertyId, sampleRate)
}
```

### Safe JVM Unit Testing
Repository classes invoked in unmocked JVM unit tests should guard `android.util.Log` calls with `try { Log.d(...) } catch (_: RuntimeException) {}` and expose pure evaluation/formatting helpers (e.g., `evaluateDoorsLocked`, `formatTemperatureText`, `formatPressureText`).

