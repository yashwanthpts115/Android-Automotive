# Android Automotive OS (AAOS) Car API Developer Guide (`reference.md`)

---

## Overview

This guide explains the step-by-step process to implement **any Android Automotive Car API** in Kotlin and Jetpack Compose, using the architecture established in **EV_Dashboard**.

Use this reusable reference whenever adding new vehicle properties (such as Battery Level, Tyre Pressure, Range, Door Locks, or HVAC controls).

---

## 1. Create a Car Object

The `android.car.Car` class is the primary entry point for all automotive features on Android Automotive OS.

### Required Imports
```kotlin
import android.car.Car
import android.content.Context
import android.content.ServiceConnection
import android.content.ComponentName
import android.os.IBinder
import android.util.Log
```

### Connection & Lifecycle Pattern
Always connect to `CarService` using a fast **synchronous** call first, with an **asynchronous `ServiceConnection` fallback**.

```kotlin
class VehicleRepository(private val context: Context) {

    private var carInstance: Car? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            Log.d("VehicleRepo", "CarService connected asynchronously")
            carInstance?.let { initializeCarPropertyManager(it) }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            Log.w("VehicleRepo", "CarService disconnected")
            carInstance = null
        }
    }

    init {
        connectToCarService()
    }

    private fun connectToCarService() {
        try {
            // Synchronous creation (Fast connection on AAOS)
            val car = Car.createCar(context)
            if (car != null) {
                this.carInstance = car
                initializeCarPropertyManager(car)
            } else {
                // Asynchronous fallback if CarService is still booting
                carInstance = Car.createCar(context, serviceConnection)
            }
        } catch (e: Exception) {
            Log.e("VehicleRepo", "Error creating Car instance: ${e.message}", e)
        }
    }

    fun disconnect() {
        try {
            carInstance?.disconnect()
        } catch (e: Exception) {
            Log.e("VehicleRepo", "Error disconnecting: ${e.message}", e)
        } finally {
            carInstance = null
        }
    }
}
```

---

## 2. Get Car API / Manager

Once connected to the `Car` object, retrieve domain managers using `car.getCarManager()`.

### Obtaining `CarPropertyManager`
```kotlin
import android.car.hardware.property.CarPropertyManager

private var carPropertyManager: CarPropertyManager? = null

private fun initializeCarPropertyManager(car: Car) {
    try {
        val manager = car.getCarManager(Car.PROPERTY_SERVICE) as? CarPropertyManager
        if (manager != null) {
            this.carPropertyManager = manager
            // Initialize sub-repositories or property listeners here
        }
    } catch (e: Exception) {
        Log.e("VehicleRepo", "Error getting CarPropertyManager: ${e.message}", e)
    }
}
```

### Other Available AAOS Managers
- `car.getCarManager(Car.CAR_UX_RESTRICTION_SERVICE)` $\rightarrow$ Driving distraction restrictions (`CarUxRestrictionsManager`).
- `car.getCarManager(Car.INFO_SERVICE)` $\rightarrow$ Static vehicle info like VIN, make, model (`CarInfoManager`).
- `car.getCarManager(Car.CABIN_SERVICE)` $\rightarrow$ Seats, windows, doors controls.

---

## 3. Get Vehicle Data

### Identifying Property IDs (`VehiclePropertyIds`)
Every hardware sensor or control has a unique integer constant defined in `android.car.VehiclePropertyIds`:

| Property Constant | Hex ID | Data Type | Description |
| :--- | :--- | :--- | :--- |
| `VehiclePropertyIds.PERF_VEHICLE_SPEED` | `0x11600207` | `Float` | Vehicle speed ($m/s$) |
| `VehiclePropertyIds.CURRENT_GEAR` | `0x11400401` | `Int` | Engaged transmission gear |
| `VehiclePropertyIds.EV_BATTERY_LEVEL` | `0x11600309` | `Float` | Remaining battery energy ($Wh$) |
| `VehiclePropertyIds.TIRE_PRESSURE` | `0x11600305` | `Float` | Tyre pressure ($kPa$) |

### Property Area Types
Properties are either **Global** or **Area-typed**:
- `VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL` (`0`): Global attributes (e.g. speed, odometer, gear).
- `VehicleAreaWheel.WHEEL_FRONT_LEFT`: Per-wheel properties (e.g. tyre pressure).
- `VehicleAreaDoor.DOOR_ROW_1_LEFT`: Per-door properties (e.g. door lock).

### Checking Property Configuration & Availability
Always check `isPropertyAvailable` before reading property values:

```kotlin
import android.car.VehicleAreaType
import android.car.VehiclePropertyIds

fun readInitialSpeed(manager: CarPropertyManager): Float {
    val propertyId = VehiclePropertyIds.PERF_VEHICLE_SPEED
    val areaId = VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL

    if (manager.isPropertyAvailable(propertyId, areaId)) {
        return manager.getFloatProperty(propertyId, areaId)
    }
    return 0.0f
}
```

---

## 4. Observe Vehicle Data (Callbacks)

To receive real-time vehicle sensor updates from CAN bus / VHAL, register a `CarPropertyEventCallback`.

### Registering Property Callbacks
```kotlin
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.car.hardware.CarPropertyConfig

private val propertyCallback = object : CarPropertyManager.CarPropertyEventCallback {
    override fun onChangeEvent(event: CarPropertyValue<*>) {
        val value = event.value ?: return
        Log.d("VehicleRepo", "Property 0x${Integer.toHexString(event.propertyId)} updated: $value")
        // Process new telemetry value
    }

    override fun onErrorEvent(propertyId: Int, areaId: Int) {
        Log.e("VehicleRepo", "Error event for property 0x${Integer.toHexString(propertyId)}")
    }
}

fun registerListener(manager: CarPropertyManager, propertyId: Int) {
    try {
        val config = manager.getCarPropertyConfig(propertyId)
        
        // Match rate to property changeMode
        val rate = if (config?.changeMode == CarPropertyConfig.VEHICLE_PROPERTY_CHANGE_MODE_ONCHANGE) {
            CarPropertyManager.SENSOR_RATE_ONCHANGE
        } else {
            CarPropertyManager.SENSOR_RATE_NORMAL
        }

        manager.registerCallback(propertyCallback, propertyId, rate)
    } catch (e: Exception) {
        Log.e("VehicleRepo", "Error registering callback: ${e.message}", e)
    }
}

fun unregisterListener(manager: CarPropertyManager) {
    try {
        manager.unregisterCallback(propertyCallback)
    } catch (e: Exception) {
        Log.e("VehicleRepo", "Error unregistering callback: ${e.message}", e)
    }
}
```

---

## 5. Set Vehicle Data

Standard AAOS vehicle telemetry properties (like speed and gear) are `READ_ONLY`. Never assume a property is writable without checking `config.access`.

### Writable Inspection & Setting Values
```kotlin
import android.car.hardware.CarPropertyConfig

fun writeVehicleProperty(manager: CarPropertyManager, propertyId: Int, areaId: Int, newValue: Int): Boolean {
    try {
        val config = manager.getCarPropertyConfig(propertyId) ?: return false

        // Check write permission access
        val isWritable = config.access == CarPropertyConfig.VEHICLE_PROPERTY_ACCESS_WRITE ||
                         config.access == CarPropertyConfig.VEHICLE_PROPERTY_ACCESS_READ_WRITE

        if (!isWritable) {
            Log.w("VehicleRepo", "Property 0x${Integer.toHexString(propertyId)} is READ_ONLY")
            return false
        }

        manager.setProperty(Int::class.java, propertyId, areaId, newValue)
        return true
    } catch (e: SecurityException) {
        Log.e("VehicleRepo", "SecurityException: Missing system permission to write property", e)
    } catch (e: Exception) {
        Log.e("VehicleRepo", "Error writing property: ${e.message}", e)
    }
    return false
}
```

> ⚠️ **Safety Rule:** Never perform unconfirmed local UI overrides on failed writes. UI state must reflect confirmed VHAL telemetry callbacks only.

---

## 6. Display Data in Jetpack Compose

### Step 1: Sub-Repository (`SpeedRepository.kt`)
```kotlin
class SpeedRepository {
    private val _currentSpeedKmh = MutableStateFlow(68)
    val currentSpeedKmh: StateFlow<Int> = _currentSpeedKmh.asStateFlow()

    fun onSpeedEvent(speedMs: Float) {
        val kmh = (speedMs * 3.6f).roundToInt().coerceAtLeast(0)
        _currentSpeedKmh.value = kmh
    }
}
```

### Step 2: Main Repository (`CarRepository.kt`)
```kotlin
class CarRepository(context: Context) {
    val speedRepository = SpeedRepository()
    val currentSpeedKmh: StateFlow<Int> get() = speedRepository.currentSpeedKmh
}
```

### Step 3: ViewModel (`DashboardViewModel.kt`)
```kotlin
class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val carRepository = CarRepository(application.applicationContext)
    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        carRepository.currentSpeedKmh.onEach { speed ->
            _uiState.update { current -> current.copy(speedKmh = speed) }
        }.launchIn(viewModelScope)
    }
}
```

### Step 4: Compose UI (`DashboardScreen.kt`)
```kotlin
@Composable
fun DashboardScreen(viewModel: DashboardViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()

    Text(text = "${uiState.speedKmh} km/h")
}
```

---

## 7. General Architecture Data Flow

```
[ User Input / Extended Controls ]
                │
                ▼
      [ VHAL (Hardware Daemon) ]
                │
                ▼
     [ AAOS CarService (OS Layer) ]
                │
                ▼
    [ CarPropertyManager (Car API) ]
                │
                ▼
  [ Sub-Repository (Domain Parsing) ]
                │
                ▼
 [ Main CarRepository (StateFlow) ]
                │
                ▼
 [ DashboardViewModel (UiState Flow) ]
                │
                ▼
   [ Jetpack Compose UI Screen ]
```

---

## 8. Implementation Checklist for New Vehicle Properties

Use this checklist whenever adding a new vehicle property to `EV_Dashboard`:

- [ ] **1. Identify Property & Data Type:** Find property ID constant in `VehiclePropertyIds` (e.g. `EV_BATTERY_LEVEL`).
- [ ] **2. Declare Permission:** Add required permission in `AndroidManifest.xml` (e.g. `<uses-permission android:name="android.car.permission.CAR_ENERGY" />`).
- [ ] **3. Handle Multi-User Permission Scope:** Run `adb shell pm grant --user current <package> <permission>` if running under User 10 (`u10`).
- [ ] **4. Create Domain Repository:** Create sub-repository (e.g. `BatteryRepository.kt`) to parse VHAL raw data.
- [ ] **5. Register Callback Dynamically:** Inspect `config.changeMode` (`ONCHANGE` vs `CONTINUOUS`) before calling `registerCallback`.
- [ ] **6. Wire to `CarRepository`:** Expose `StateFlow` property in `CarRepository`.
- [ ] **7. Update ViewModel:** Collect `StateFlow` inside `viewModelScope` and update immutable `DashboardUiState`.
- [ ] **8. Bind to Compose UI:** Render property state using `collectAsState()` inside composable cards.
- [ ] **9. Unit Test Conversion:** Write unit tests for data parsing/conversion helpers.
- [ ] **10. Verify via ADB VHAL Injection:** Test telemetry using `adb shell cmd car_service inject-vhal-event <propertyId> <value>`.
