# 02. Complete Object Creation, Ownership & Destruction Lifecycle

This document traces **when, where, and how** every critical object in `EV_Dashboard` is created, initialized, referenced, cleaned up, and garbage collected, clearly separating **application-owned objects** from **Android/AAOS framework-managed objects**.

---

## 1. Object Creation vs. Initialization vs. Destruction Phases

In an Android Automotive MVVM app, object lifetimes do **not** all start and end at the same instant. They follow 10 distinct lifecycle stages:

1. **Object Creation (`<init>`):** Memory allocation and constructor execution (`MainActivity`, `DashboardViewModel`, `CarRepository`, domain repositories, `MutableStateFlow`).
2. **Object Initialization (`onCreate`, `init {}`):** `enableEdgeToEdge()`, `setContent {}`, `viewModel()`, `CarRepository.init` calling `connectToCarService()`, and `DashboardViewModel.init` launching Flow collectors.
3. **Service Connection (`Car.createCar`):** Binding to the AAOS `CarService` system process (synchronously if `Car.createCar(context)` returns non-null, or asynchronously via `ServiceConnection.onServiceConnected`).
4. **Manager Retrieval (`car.getCarManager(Car.PROPERTY_SERVICE)`):** Obtaining the `CarPropertyManager` Binder proxy inside `CarRepository.initializeCarPropertyManager(car)`.
5. **Callback Registration (`register(manager)`):** Performing initial property availability/access checks, synchronous initial reads (`getIntProperty`, `getFloatProperty`, `getProperty`), and registering `CarPropertyEventCallback` instances via `registerCallback` or `subscribePropertyEvents` (API 35+).
6. **Active Object Usage:** VHAL fires `onChangeEvent(CarPropertyValue<*>)`; repositories update `MutableStateFlow`; `DashboardViewModel` updates `_uiState`; Compose `collectAsState()` triggers recomposition.
7. **Callback Unregistration (`unregister()`):** Calling `manager.unregisterCallback(callback)` or `manager.unsubscribePropertyEvents(callback)` inside each domain repository.
8. **Resource Cleanup (`CarRepository.disconnect()`, `DisposableEffect.onDispose`):** Disconnecting `carInstance?.disconnect()`, clearing `carInstance = null` and `carPropertyManager = null`, unregistering `BroadcastReceiver` and `NetworkCallback`, cancelling `viewModelScope`.
9. **Object Destruction:** `MainActivity.onDestroy()`, `ViewModelStore.clear()`, `DashboardViewModel.onCleared()`.
10. **Garbage Collection (GC):** Once strong references from `ViewModelStore`, `CarPropertyManager` callback registries, `ConnectivityManager`, `Context`, and active coroutines are severed, JVM/ART GC reclaims the objects.

---

## 2. Detailed Object-by-Object Lifecycle Analysis

### 2.1 `MainActivity`
* **What is it?** Single Android `ComponentActivity` hosting the Compose UI tree (`com.example.ev_dashboard.MainActivity`).
* **Created by:** Android OS Framework (`ActivityThread` / `Instrumentation` via reflection).
* **Exact location:** `AndroidManifest.xml` `<activity android:name=".MainActivity">`; entry point [`MainActivity.onCreate`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/MainActivity.kt#L32).
* **Instantiation mechanism:** Android Framework managed.
* **Initialized:** During launch when `onCreate(savedInstanceState)` runs `enableEdgeToEdge()` and `setContent { ... }`.
* **Lifecycle Owner:** Android OS ActivityManager / Activity lifecycle (`CREATED` -> `STARTED` -> `RESUMED` -> `PAUSED` -> `STOPPED` -> `DESTROYED`).
* **References held by / accessing it:** OS ActivityThread holds `MainActivity`; `MainActivity` holds the Compose `ComposeView` tree and passes `applicationContext` indirectly via `DashboardViewModel`.
* **Destroyed / Released:** When user finishes the app, system kills it, or configuration changes trigger destruction (`onDestroy()`).
* **During Activity Recreation (e.g., rotation/display resize):** `MainActivity` is **destroyed and a brand-new `MainActivity` instance is created**. `setContent` runs again, `rememberNavController()` restores navigation state via `rememberSaveable`, and `viewModel()` retrieves the **surviving** `DashboardViewModel` instance from the retained `ViewModelStore`.

### 2.2 `DashboardViewModel`
* **What is it?** `AndroidViewModel` subclass acting as the central state holder and coordinator between Compose UI and `CarRepository`.
* **Created by:** Jetpack `ViewModelProvider` via `viewModel()` inside [`MainActivity.onCreate`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/MainActivity.kt#L38) (with `ViewModelProvider.AndroidViewModelFactory` supplying `Application`).
* **Instantiation mechanism:** Framework/Library Factory (`androidx.lifecycle.viewmodel.compose.viewModel()`).
* **Initialized:** In [`DashboardViewModel.init`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/viewmodel/DashboardViewModel.kt#L24), immediately subscribing 9 `.onEach { ... }.launchIn(viewModelScope)` collectors to `CarRepository` flows.
* **Lifecycle Owner:** `MainActivity`'s `ViewModelStore` (survives configuration changes, dies only when `MainActivity` finishes permanently).
* **References held by / accessing it:** Held by `ViewModelStore`; passed as parameter to [`AppNavHost`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/navigation/AppNavigation.kt#L16) and then to all 4 screen composables (`DashboardComponent`, `BatteryComponent`, `TripComponent`, `VehicleStatusScreen`). `MainActivity` also reads `dashboardViewModel.uiState` for `TopBarComponent`.
* **Destroyed / Released:** [`DashboardViewModel.onCleared()`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/viewmodel/DashboardViewModel.kt#L118) is invoked by `ViewModelStore.clear()`, which cancels `viewModelScope` and calls `carRepository.disconnect()`.
* **During Activity Recreation:** **Survives intact!** Its `INSTANCE_COUNTER` ID does not increment, `CarRepository` stays connected to `CarService`, and no duplicate VHAL callbacks are registered.

### 2.3 `CarRepository`
* **What is it?** Application repository coordinator managing the `android.car.Car` connection and the 5 domain telemetry repositories.
* **Created by:** `DashboardViewModel` property initializer: `private val carRepository = CarRepository(application.applicationContext)` in [`DashboardViewModel.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/viewmodel/DashboardViewModel.kt#L19).
* **Instantiation mechanism:** Direct Kotlin constructor (`application.applicationContext` — notably `Application` context, **not** `Activity` context, preventing Activity leaks across recreation).
* **Initialized:** In [`CarRepository.init`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/CarRepository.kt#L48), which calls `connectToCarService()`.
* **Lifecycle Owner:** `DashboardViewModel`.
* **References held by / accessing it:** Referenced exclusively by `DashboardViewModel` (private field).
* **Destroyed / Released:** In `CarRepository.disconnect()`, called from `DashboardViewModel.onCleared()`. Sets `isDisconnected = true`, calls `unregisterAllRepositories()`, calls `carInstance?.disconnect()`, and nulls out `carInstance` and `carPropertyManager`.
* **During Activity Recreation:** **Survives intact** along with `DashboardViewModel`.

### 2.4 Domain Repositories (`GearRepository`, `SpeedRepository`, `TyrePressureRepository`, `VehicleCheckRepository`, `EnvironmentRepository`)
* **What are they?** Specialized telemetry repositories, each owning its own `MutableStateFlow`s, `CarPropertyEventCallback`, and VHAL property parsing logic.
* **Created by:** `CarRepository` property initializers ([`CarRepository.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/CarRepository.kt#L22-L26)).
* **Instantiation mechanism:** Direct no-arg Kotlin constructors.
* **Initialized:** Registered when `CarRepository.initializeCarPropertyManager(car)` calls `*.register(manager)`.
* **Lifecycle Owner:** `CarRepository` (and transitively `DashboardViewModel`).
* **References held by / accessing them:** Exposed as `val` properties on `CarRepository`; accessed by `DashboardViewModel` to collect `StateFlow`s and invoke `setGear()` / `formatTemperatureText()`. Also, `CarPropertyManager` holds a strong reference to each repo's `CarPropertyEventCallback` until `unregister()` runs!
* **Destroyed / Released:** `CarRepository.unregisterAllRepositories()` calls `*.unregister()` on each domain repository, removing callbacks from `CarPropertyManager` and nulling `carPropertyManager = null`.
* **During Activity Recreation:** **Survive intact.** Note: `TyrePressureRepository` uses `registrationLock` and checks `if (isCallbackRegistered && carPropertyManager === manager)` to guard against accidental duplicate registrations.

### 2.5 `android.car.Car` (`carInstance`)
* **What is it?** Framework client handle representing the connection from this app process to the AAOS `CarService` system service.
* **Created by:** `CarRepository.connectToCarService()` via `Car.createCar(context)` or `Car.createCar(context, serviceConnection)` ([`CarRepository.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/CarRepository.kt#L55-L62)).
* **Instantiation mechanism:** Static Android Automotive framework factory (`Car.createCar`).
* **Initialized:** Connected either immediately (`createCar(context)`) or asynchronously when `serviceConnection.onServiceConnected` fires.
* **Lifecycle Owner:** `CarRepository` manages `disconnect()`; underlying Binder connection is managed by Android `Car` / `ContextImpl` + `CarService`.
* **References held by:** `CarRepository.carInstance`.
* **Destroyed / Released:** `carInstance?.disconnect()` then `carInstance = null` inside `CarRepository.disconnect()`.
* **During Activity Recreation:** **Survives intact** because `Car` was created with `application.applicationContext` inside `DashboardViewModel`.

### 2.6 `CarPropertyManager`
* **What is it?** AAOS manager API obtained from `Car` that reads/writes VHAL properties and dispatches property change callbacks.
* **Created by:** `CarService` / `Car` framework; retrieved in `CarRepository.initializeCarPropertyManager(car)` via `car.getCarManager(Car.PROPERTY_SERVICE) as? CarPropertyManager` ([`CarRepository.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/repository/CarRepository.kt#L73)).
* **Instantiation mechanism:** Service locator factory on `Car` (`getCarManager`).
* **Initialized:** Created once per `Car` connection; passed to all 5 domain repositories via `register(manager)`.
* **Lifecycle Owner:** Bound to `carInstance` / `CarRepository`.
* **References held by:** `CarRepository.carPropertyManager` and each of the 5 domain repositories (`private var carPropertyManager: CarPropertyManager?`).
* **Destroyed / Released:** Unregistered in all 5 repositories (`carPropertyManager = null`), and invalidated when `carInstance?.disconnect()` is called.
* **During Activity Recreation:** **Survives intact** (same instance identity).

### 2.7 `CarPropertyEventCallback`
* **What is it?** Anonymous object implementing `CarPropertyManager.CarPropertyEventCallback` (`onChangeEvent` and `onErrorEvent`).
* **Created by:** Each of the 5 domain repositories as a `private val` field (`gearCallback`, `speedCallback`, `tyrePressureCallback`, `vehicleCheckCallback`, `environmentCallback`).
* **Instantiation mechanism:** Kotlin anonymous object expression (`object : CarPropertyManager.CarPropertyEventCallback { ... }`) instantiated when the repository is constructed.
* **Initialized / Registered:** Passed to `manager.registerCallback(...)` or `manager.subscribePropertyEvents(...)` inside `register(manager)`.
* **Lifecycle Owner:** Owned by the enclosing domain repository, **and strongly referenced by `CarPropertyManager`'s internal listener map** while registered.
* **Destroyed / Released:** Removed from `CarPropertyManager` in `unregister()` via `unregisterCallback(callback)` or `unsubscribePropertyEvents(callback)`. **Crucial:** Because an anonymous `object` holds an implicit reference to its outer repository instance, failing to call `unregister()` would leak the repository via `CarPropertyManager`!
* **During Activity Recreation:** Remains registered and active without interruption.

### 2.8 `CarPropertyValue<*>`
* **What is it?** Immutable-like framework parcelable/value wrapper delivered as the `event` parameter in `onChangeEvent(event: CarPropertyValue<*>)` (or returned by `manager.getProperty(...)`).
* **Created by:** Android `CarPropertyManager` / Binder parceling layer inside `CarService` -> app process.
* **Instantiation mechanism:** Android Framework (Binder IPC deserialization).
* **Lifecycle Owner:** Ephemeral / per-event! Neither `DashboardViewModel` nor any repository caches `CarPropertyValue` objects.
* **Usage & Destruction:** `onChangeEvent` extracts `propertyId`, `areaId`, `status`/`propertyStatus`, and `value` immediately, maps them into Kotlin domain types (`Int`, `DriveMode`, `TyrePressureData`, `VehicleCheckItem`, `Float?`), and lets `CarPropertyValue` become eligible for GC immediately when `onChangeEvent` returns.

### 2.9 `CoroutineScope` (`viewModelScope`) & `Job`
* **What is it?** `viewModelScope` is a lifecycle-bound `CoroutineScope` (`SupervisorJob() + Dispatchers.Main.immediate`) attached to `DashboardViewModel`. Each `.launchIn(viewModelScope)` returns a `Job` (though the return `Job` is not stored in a variable).
* **Created by:** `androidx.lifecycle.viewModelScope` extension property (lazily created on first access inside [`DashboardViewModel.init`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/viewmodel/DashboardViewModel.kt#L27)).
* **Instantiation mechanism:** AndroidX `ViewModel` framework extension.
* **Lifecycle Owner:** `DashboardViewModel`.
* **Destroyed / Released:** Automatically cancelled by `ViewModel.clear()` right before/alongside `onCleared()` when `DashboardViewModel` is permanently destroyed. Cancelling `viewModelScope` cancels all 9 child collection `Job`s simultaneously, stopping all `StateFlow` collectors.
* **During Activity Recreation:** **Not cancelled**; collectors keep running seamlessly.

### 2.10 `MutableStateFlow` and `StateFlow`
* **What are they?** Hot observable state-holder flows from `kotlinx.coroutines.flow`.
* **Created by:**
  - Domain repositories: `_currentGear`, `_currentSpeedKmh`, `_frontLeft`, `_frontRight`, `_rearLeft`, `_rearRight`, `_items`, `_isDoorsLocked`, `_outsideTemperatureCelsius` (all exposed via `.asStateFlow()`).
  - `DashboardViewModel`: `_uiState = MutableStateFlow(DashboardUiState())`, exposed as `val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()`.
* **Lifecycle Owner:** Their owning repository or `DashboardViewModel`.
* **Destroyed / Released:** Garbage collected when their owning repository/`ViewModel` is cleared and all `viewModelScope` + Compose collector coroutines have been cancelled.
* **During Activity Recreation:** Values are preserved in memory (`StateFlow` replays its latest value immediately to newly created Compose `collectAsState()` collectors after recreation).

### 2.11 `NavHostController` (`navController`)
* **What is it?** Navigation Compose controller managing the backstack across the 4 `Screen` routes (`dashboard`, `battery`, `trips`, `status`).
* **Created by:** [`rememberNavController()`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/MainActivity.kt#L37) inside `MainActivity`'s `setContent`.
* **Instantiation mechanism:** Compose `rememberSaveable` factory.
* **Lifecycle Owner:** `MainActivity`'s Compose `Composition` (backed by `SavedStateRegistry` across recreations).
* **References held by:** Passed to `BottomBarComponent(navController)` and `AppNavHost(navController, dashboardViewModel)`.
* **Destroyed / Released:** Disposed when `MainActivity`'s composition is disposed (`onDestroy`).
* **During Activity Recreation:** A new `NavHostController` instance is created and its backstack/selected tab state is restored automatically from `savedInstanceState` via `rememberSaveable`.

### 2.12 Compose UI State (`DashboardUiState`, `remember` states, `DisposableEffect`)
* **What are they?**
  - `DashboardUiState`: Immutable Kotlin `data class` instances held inside `DashboardViewModel._uiState` (a new copy is created on every `_uiState.update { current.copy(...) }`).
  - `rememberSystemTimeText` / `rememberNetworkStatusText`: Local `mutableStateOf` holders inside [`TopBarComponent.kt`](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/components/TopBarComponent.kt#L68-L96) tied to `DisposableEffect` system callbacks (`BroadcastReceiver` and `ConnectivityManager.NetworkCallback`).
* **Lifecycle Owner:** `DashboardUiState` is owned by `DashboardViewModel`; local `remember` + `DisposableEffect` states are owned by the Compose slot table inside `MainActivity`.
* **Destroyed / Released:** Old `DashboardUiState` snapshots are GC'd after `_uiState` replaces them. `DisposableEffect.onDispose` unregisters `BroadcastReceiver` and `ConnectivityManager.NetworkCallback` whenever `TopBarComponent` leaves composition (e.g., `MainActivity.onDestroy()`).
* **During Activity Recreation:** `TopBarComponent`'s `DisposableEffect` runs `onDispose` on the old Activity and re-registers fresh system callbacks on the new Activity; `DashboardUiState` survives inside `DashboardViewModel`.

### 2.13 Lifecycle-Aware Collectors (`collectAsState()`)
* **What is it?** Compose runtime bridge (`StateFlow<T>.collectAsState()`) used in `MainActivity`, `DashboardComponent`, `BatteryComponent`, `TripComponent`, and `VehicleStatusScreen`.
* **Created by:** Compose runtime `produceState` / `LaunchedEffect` inside `collectAsState()`.
* **Lifecycle Owner:** **Compose Composition lifecycle** (active while the composable is in the tree), **NOT** Android `Lifecycle.State.STARTED` (because `collectAsStateWithLifecycle()` is not used in this project).
* **Destroyed / Released:** The internal collector coroutine is cancelled automatically when the Composable leaves the composition (e.g., switching tabs removes the previous screen's `collectAsState()` from composition, or `MainActivity.onDestroy()` disposes the entire root composition).

---

## 3. Application-Owned vs. Framework-Managed Objects

| Ownership Category | Objects in `EV_Dashboard` | Who Allocates & Destroys? |
| :--- | :--- | :--- |
| **Application-Owned** | `CarRepository`, `GearRepository`, `SpeedRepository`, `TyrePressureRepository`, `VehicleCheckRepository`, `EnvironmentRepository`, `DashboardUiState`, `MutableStateFlow`/`StateFlow`, `CarPropertyEventCallback` objects, `BroadcastReceiver`, `NetworkCallback` | App code allocates them; App code (`DashboardViewModel.onCleared()`, `CarRepository.disconnect()`, `DisposableEffect.onDispose`) is responsible for tearing down subscriptions and clearing references. |
| **AndroidX / Jetpack-Managed** | `DashboardViewModel`, `viewModelScope`, `NavHostController`, Compose `State<T>` from `collectAsState()`, `Composition` | Jetpack `ViewModelStore` & Compose runtime manage creation, retention across rotation, and cancellation (`onCleared()`, composition disposal). |
| **Android OS / AAOS Framework-Managed** | `MainActivity`, `android.car.Car`, `CarPropertyManager`, `CarService`, `CarPropertyValue<*>`, `ConnectivityManager` | Android OS / `CarService` manages Activity creation, Binder proxies, IPC delivery, and VHAL event generation. App only holds handles and must explicitly `disconnect()`/`unregister()`. |

---

## 4. Mermaid Object Lifecycle & Ownership Diagram

```mermaid
stateDiagram-v2
    [*] --> AppLaunch: User launches EV_Dashboard
    AppLaunch --> MainActivityCreated: OS creates MainActivity.onCreate()
    MainActivityCreated --> ComposeInit: setContent() -> Theme + NavController
    ComposeInit --> ViewModelCreated: viewModel() creates DashboardViewModel (once)
    ViewModelCreated --> CarRepoInit: CarRepository(applicationContext) created
    CarRepoInit --> DomainReposCreated: 5 Domain Repositories + MutableStateFlows created
    DomainReposCreated --> CarServiceConnecting: Car.createCar(context) [sync or async]
    CarServiceConnecting --> ManagerRetrieved: car.getCarManager(PROPERTY_SERVICE)
    ManagerRetrieved --> CallbacksRegistered: register(manager) -> initial reads + callbacks
    CallbacksRegistered --> ActiveTelemetry: VHAL onChangeEvent -> StateFlow -> _uiState -> collectAsState()

    state ActiveTelemetry {
        [*] --> Observing
        Observing --> ConfigChange: Rotation / Display Resize
        ConfigChange --> OldActivityDestroyed: Old MainActivity onDestroy() + DisposableEffect.onDispose
        OldActivityDestroyed --> NewActivityCreated: New MainActivity attaches to SAME DashboardViewModel
        NewActivityCreated --> Observing
    }

    ActiveTelemetry --> AppFinishing: MainActivity finishes permanently
    AppFinishing --> ViewModelCleared: ViewModelStore calls onCleared() & cancels viewModelScope
    ViewModelCleared --> CallbacksUnregistered: CarRepository.disconnect() -> 5x unregister()
    CallbacksUnregistered --> CarDisconnected: carInstance?.disconnect() & null references
    CarDisconnected --> [*]: Objects eligible for Garbage Collection
```
