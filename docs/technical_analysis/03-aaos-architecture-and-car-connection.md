# 03. AAOS Vehicle Architecture, Car Connection & Emulator Runtime

This document explains how `EV_Dashboard` communicates with Android Automotive OS (AAOS) vehicle hardware, breaks down [`CarRepository.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/CarRepository.kt) line by line, and analyzes emulator/VHAL runtime execution.

---

## 1. Complete AAOS Vehicle Communication Architecture

### Component Responsibilities & Boundaries

| Layer | Component | Process / Boundary | Responsibility |
| :--- | :--- | :--- | :--- |
| **1. App UI** | `DashboardComponent`, `VehicleStatusScreen`, `TopBarComponent`, etc. | App Process (`com.example.ev_dashboard`) | Renders `DashboardUiState` via Compose; forwards user clicks (`cycleDriveMode()`) to `DashboardViewModel`. |
| **2. App ViewModel** | `DashboardViewModel` | App Process | Aggregates repository `StateFlow`s into immutable `DashboardUiState`; delegates gear requests to `CarRepository`. |
| **3. App Repository** | `CarRepository` + 5 Domain Repos | App Process | Owns `Car` connection, validates property configs/access, reads/writes properties via `CarPropertyManager`, converts raw units into UI-ready flows. |
| **4. Android Car API** | `android.car.Car`, `CarPropertyManager` | App Process (Framework Library `android.car.jar`) | Client-side Java/Kotlin SDK stubs exposed via `useLibrary("android.car")`. Translates app method calls into Binder IPC transactions and delivers callbacks on a Handler thread. |
| **5. Car Service** | `CarService` (`com.android.car`) & `CarPropertyService` | System Process (`CarService`) | Privileged Android Automotive system service. Enforces **Android permissions**, manages client subscriptions, caches property values, and routes property reads/writes to VHAL. |
| **6. Vehicle HAL (VHAL)** | `IVehicle` (AIDL/HIDL HAL Service) | Native Vendor HAL Process | Hardware Abstraction Layer defining standardized `VehicleProperty` IDs, area IDs, data types, and change modes (`STATIC`, `ON_CHANGE`, `CONTINUOUS`). Bridges Android to vehicle-specific hardware/emulator backends. |
| **7. Vehicle Hardware / ECU** | CAN / Automotive Ethernet / ECUs (or AAOS Emulator VHAL) | Vehicle Hardware / Emulator | Physical sensors and controllers (wheel speed sensors, transmission control unit, TPMS, door control modules, ambient temp sensor) or simulated VHAL properties in the Android Emulator. |

### Key Concept Distinctions (Framework Internals vs. App Code)

* **`android.car` API:** The public/system API package (`android.car.*`) linked via `useLibrary("android.car")` in `app/build.gradle.kts`.
* **`Car`:** The top-level connection object (`android.car.Car`) representing the Binder session to `CarService`.
* **`CarPropertyManager`:** One of several managers retrieved from `Car` (`car.getCarManager(Car.PROPERTY_SERVICE)`). Specifically handles vehicle properties (`getProperty`, `setProperty`, `registerCallback` / `subscribePropertyEvents`).
* **`CarService`:** The background Android system service running outside `EV_Dashboard` that actually owns the VHAL connection and enforces permission checks.
* **`VHAL` (Vehicle Hardware Abstraction Layer):** The native HAL boundary underneath `CarService`. Apps **never** talk to VHAL directly; they always go through `CarPropertyManager` -> `CarService` -> `VHAL`.
* **`VehiclePropertyIds`:** Integer constants in `android.car.VehiclePropertyIds` identifying each property (e.g., `PERF_VEHICLE_SPEED = 291504647` / `0x11600207`).
* **`CarPropertyValue<T>`:** (Note: in Android Car API the class is `CarPropertyValue<T>`, whereas in VHAL HAL level it corresponds to `VehiclePropValue`.) Holds `propertyId`, `areaId`, `timestamp`, `status` (`propertyStatus` on API 35+), and `value`.
* **`CarPropertyConfig<T>`:** Metadata describing a property's `access` (`READ`, `WRITE`, `READ_WRITE`, `NONE`), `changeMode` (`STATIC`, `ON_CHANGE`, `CONTINUOUS`), `areaIds`, per-area `AreaIdConfig`, and min/max sample rates.
* **Vehicle Property Permissions:** Android manifest/runtime/privileged permissions checked by `CarService` (`CarPropertyService`) on every `getProperty`, `setProperty`, or `registerCallback` call.

---

## 2. Mermaid Communication Architecture Diagram

```mermaid
flowchart TB
    subgraph APP["EV_Dashboard App Process (com.example.ev_dashboard)"]
        UI["Compose Screens & TopBarComponent"]
        VM["DashboardViewModel (StateFlow<DashboardUiState>)"]
        REPO["CarRepository + 5 Domain Repositories"]
        API["android.car.Car & CarPropertyManager (Client SDK Proxy)"]

        UI -->|"1. User Action (cycleDriveMode) / Observes uiState"| VM
        VM <-->|"2. Collects StateFlows / Calls setGear()"| REPO
        REPO <-->|"3. getProperty / setProperty / registerCallback / onChangeEvent"| API
    end

    subgraph SYS["Android System Process"]
        CS["CarService -> CarPropertyService (Permission & Subscription Enforcement)"]
    end

    subgraph HAL["Vendor / Native HAL Process"]
        VHAL["Vehicle HAL (IVehicle AIDL/HIDL)"]
    end

    subgraph HW["Physical Vehicle or AAOS Emulator"]
        ECU["Vehicle ECUs / CAN Bus / Emulator VHAL Store"]
    end

    API <-->|"4. Binder IPC (getProperty / setProperty / ICarPropertyEventListener)"| CS
    CS <-->|"5. HAL IPC (getValues / setValues / subscribe / onPropertyEvent)"| VHAL
    VHAL <-->|"6. CAN frames / Sensor signals / Emulator Extended Controls"| ECU
```

### Forward Request Flow & Return Response Flow
1. **Outbound Request (App -> Hardware):** `UI` -> `DashboardViewModel` -> `Repository` -> `CarPropertyManager` -> Binder IPC -> `CarPropertyService` (checks permissions + access mode) -> `VHAL` -> `ECU`.
2. **Inbound Telemetry (Hardware -> App):** `ECU` signal changes -> `VHAL` emits property event -> `CarPropertyService` filters by subscribed clients & permissions -> Binder IPC `ICarPropertyEventListener` -> `CarPropertyManager` dispatches `CarPropertyEventCallback.onChangeEvent(CarPropertyValue)` -> Repository updates `MutableStateFlow` -> `DashboardViewModel` updates `_uiState` -> Compose `collectAsState()` recomposes affected UI nodes.

---

## 3. `Car` Object Creation & `CarService` Connection (Line-by-Line)

Below is the actual implementation from [`CarRepository.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/CarRepository.kt):

### 3.1 Declaration & Connection State
```kotlin
class CarRepository(private val context: Context) {

    private val instanceId = INSTANCE_COUNTER.incrementAndGet()
    private val connectionLock = Any()

    private var carInstance: Car? = null
    private var carPropertyManager: CarPropertyManager? = null

    @Volatile
    private var isDisconnected = false
```
* **`context: Context`:** Passed from `DashboardViewModel` as `application.applicationContext`. `Car.createCar` needs a `Context` to bind to the Android system `CarService` via `Context.bindService` / `ServiceManager`, register lifecycle callbacks, and identify the calling package/UID for permission checks.
* **`connectionLock` & `@Volatile isDisconnected`:** Thread synchronization guard preventing race conditions between `init`, asynchronous `ServiceConnection.onServiceConnected`, and `disconnect()`.

### 3.2 `ServiceConnection` Callback (Asynchronous Fallback)
```kotlin
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            Log.d(TAG, "CarRepository[id=$instanceId] AAOS CarService connected asynchronously.")
            synchronized(connectionLock) {
                if (isDisconnected) {
                    Log.w(TAG, "CarRepository[id=$instanceId] already disconnected; ignoring late onServiceConnected.")
                    return
                }
                carInstance?.let { initializeCarPropertyManager(it) }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            Log.w(TAG, "CarRepository[id=$instanceId] AAOS CarService disconnected.")
            synchronized(connectionLock) {
                unregisterAllRepositories()
                carPropertyManager = null
            }
        }
    }
```
* **`onServiceConnected`:** Only runs if synchronous `Car.createCar(context)` returned `null` and the async fallback `Car.createCar(context, serviceConnection)` was used. Re-checks `isDisconnected` under `connectionLock` before initializing `CarPropertyManager`.
* **`onServiceDisconnected`:** Fires if `CarService` crashes or restarts remotely. It unregisters repository callbacks locally and nulls `carPropertyManager`. **Gap to note:** There is **no automatic reconnection logic** inside `onServiceDisconnected` in the current implementation.

### 3.3 `init` & `connectToCarService()` (Sync-First + Async Fallback)
```kotlin
    init {
        Log.d(TAG, "CarRepository[id=$instanceId] created.")
        connectToCarService()
    }

    private fun connectToCarService() {
        synchronized(connectionLock) {
            if (isDisconnected) return
            try {
                Log.d(TAG, "CarRepository[id=$instanceId] attempting synchronous Car.createCar(context)...")
                val car = Car.createCar(context)
                if (car != null) {
                    this.carInstance = car
                    Log.d(TAG, "CarRepository[id=$instanceId] synchronous Car object created.")
                    initializeCarPropertyManager(car)
                } else {
                    Log.w(TAG, "CarRepository[id=$instanceId] synchronous createCar returned null. Binding asynchronously...")
                    carInstance = Car.createCar(context, serviceConnection)
                }
            } catch (e: Exception) {
                Log.e(TAG, "CarRepository[id=$instanceId] error creating Car instance: ${e.message}", e)
            }
        }
    }
```
* **Synchronous `Car.createCar(context)`:** Recommended on AAOS when `CarService` is already running. Blocks briefly (up to a framework timeout) to obtain the `Car` object immediately. If it succeeds (`car != null`), `carInstance` is stored and `initializeCarPropertyManager(car)` runs right away.
* **Asynchronous `Car.createCar(context, serviceConnection)`:** Fallback if `CarService` is still booting or unavailable synchronously (returns `null`). Returns a `Car` object that connects in the background and notifies `serviceConnection.onServiceConnected`.
* **How the app knows connection is ready:** Either synchronously when `Car.createCar(context)` returns non-null and `initializeCarPropertyManager(car)` succeeds, or asynchronously inside `onServiceConnected`.

### 3.4 Obtaining `CarPropertyManager`
```kotlin
    private fun initializeCarPropertyManager(car: Car) {
        if (isDisconnected) return
        try {
            val manager = car.getCarManager(Car.PROPERTY_SERVICE) as? CarPropertyManager
            if (manager == null) {
                Log.e(TAG, "CarRepository[id=$instanceId] CarPropertyManager service unavailable.")
                return
            }
            if (carPropertyManager === manager) {
                Log.d(TAG, "CarRepository[id=$instanceId] CarPropertyManager already initialized; skipping duplicate setup.")
                return
            }
            if (carPropertyManager != null) {
                unregisterAllRepositories()
            }
            this.carPropertyManager = manager
            gearRepository.register(manager)
            speedRepository.register(manager)
            tyrePressureRepository.register(manager)
            vehicleCheckRepository.register(manager)
            environmentRepository.register(manager)
        } catch (e: Exception) {
            Log.e(TAG, "CarRepository[id=$instanceId] error initializing CarPropertyManager: ${e.message}", e)
        }
    }
```
* **`Car.PROPERTY_SERVICE`:** String constant (`"property"`) identifying the property subsystem within `CarService`.
* **`car.getCarManager(Car.PROPERTY_SERVICE)`:** Retrieves the `CarPropertyManager` instance backed by `ICarProperty` Binder IPC.
* **Deduplication:** Guards against re-registering if `carPropertyManager === manager`, and unregisters existing callbacks if a new `manager` instance arrives.
* **Registration:** Hands `manager` to all 5 domain repositories sequentially.

### 3.5 Disconnection & Cleanup
```kotlin
    fun disconnect() {
        synchronized(connectionLock) {
            if (isDisconnected) {
                Log.d(TAG, "CarRepository[id=$instanceId] disconnect() skipped: already disconnected.")
                return
            }
            isDisconnected = true
            try {
                Log.d(TAG, "CarRepository[id=$instanceId] disconnecting and unregistering repositories...")
                unregisterAllRepositories()
                carInstance?.disconnect()
            } catch (e: Exception) {
                Log.e(TAG, "CarRepository[id=$instanceId] error disconnecting Car: ${e.message}", e)
            } finally {
                carInstance = null
                carPropertyManager = null
            }
        }
    }
```
* Called from `DashboardViewModel.onCleared()`.
* Idempotent (`if (isDisconnected) return`).
* Unregisters all 5 repository callbacks **before** calling `carInstance?.disconnect()`, then clears references in `finally`.

---

## 4. Emulator & VHAL Runtime Execution Analysis

### 4.1 How `EV_Dashboard` Runs on the AAOS Emulator
* On an AAOS Emulator (e.g., Automotive 1408p / API 34+ system image), the Android system boots `CarService` and a simulated native VHAL (`android.hardware.automotive.vehicle` reference VHAL).
* When `EV_Dashboard` installs via Android Studio (`app:assembleDebug` / `deploy`), it installs as a **normal third-party APK** in `/data/app/...` (not `/system/priv-app/`).
* Consequently:
  * **Normal / Dangerous Car Permissions** declared in `AndroidManifest.xml` (such as `CAR_SPEED`, `CAR_TIRES`, `CAR_POWERTRAIN`, `CAR_EXTERIOR_ENVIRONMENT`, `CAR_EXTERIOR_LIGHTS`) work according to AAOS permission rules (normal Car permissions are granted at install; dangerous ones like `CAR_SPEED` / `CAR_TIRES` / `CAR_EXTERIOR_ENVIRONMENT` depend on runtime/emulator grants or AAOS protection level).
  * **Signature / Privileged Permissions** (`CONTROL_CAR_POWERTRAIN`, `CONTROL_CAR_DOORS`, `CONTROL_CAR_EXTERIOR_LIGHTS`, `CONTROL_CAR_SEATS`, `READ_CAR_DISPLAY_UNITS` depending on API/protection level) are **NOT granted** to a normal non-system APK unless installed as a privileged system app in `/system/priv-app/` with a privapp-permissions allowlist XML and platform signature.

### 4.2 Tested vs. Theoretical Operations in This Project
* **Verified in Repository Unit Tests (`app/src/test`):**
  * 25+ local JVM unit tests verify pure helper logic: `GearRepositoryTest` (raw gear <-> `DriveMode`), `SpeedRepositoryTest` (m/s -> km/h), `TyrePressureRepositoryTest` (kPa -> PSI/kPa/bar + critical-low comparison + safe unregister), `VehicleCheckRepositoryTest` (door lock aggregation & warning detection), and `EnvironmentRepositoryTest` (°C formatting & bounds).
* **Implemented in Production Code (Runtime Emulator/Device Behavior):**
  * Speed, Gear (read), Tyre Pressure, Vehicle Check properties, and Outside Temperature are implemented against `CarPropertyManager` with `SecurityException` and availability guards.
  * **Important Runtime Reality:** Properties requiring privileged permissions (e.g., `DOOR_LOCK` under `CONTROL_CAR_DOORS`, `SEAT_BELT_BUCKLED` under `CONTROL_CAR_SEATS`, or `GEAR_SELECTION` writes under `CONTROL_CAR_POWERTRAIN`) will be skipped/logged as `SecurityException` or read-only when running as a normal APK.
  * **Not Implemented:** Battery VHAL properties, HVAC VHAL properties, trip odometer accumulation, and automatic `CarService` reconnection.

### 4.3 Inspecting & Triggering VHAL via ADB & Logcat (Runtime Verification Commands)
When running on an AAOS Emulator, developers verify `EV_Dashboard` VHAL communication using:
1. **Emulator Extended Controls -> Car Data / Vehicle Sensors:** Adjust speed, gear, tyre pressure, or outside temperature sliders; the Emulator injects new values into the reference VHAL, which pushes events up through `CarService` -> `CarPropertyManager` -> `EV_Dashboard` callbacks.
2. **ADB VHAL Inspection (`dumpsys car_service`):**
   - Inspect supported properties, area IDs, access modes, and current values:
     `adb shell dumpsys car_service get-property-value 0x11600207` (Speed)
   - Inject a simulated VHAL property change from ADB:
     `adb shell cmd car_service set-property-value 0x11600207 0 15.0` (15.0 m/s = 54 km/h)
     `adb shell cmd car_service set-property-value 0x11600703 0 26.5` (26.5 °C outside temp)
3. **Logcat Filtering:**
   - Every repository emits structured tags (`CarRepository`, `GearRepository`, `SpeedRepository`, `TyrePressureRepository`, `VehicleCheckRepository`, `EnvironmentRepository`, `DashboardViewModel`) so `adb logcat -s CarRepository GearRepository SpeedRepository TyrePressureRepository VehicleCheckRepository EnvironmentRepository DashboardViewModel` traces the full connection and callback stream in real time.
