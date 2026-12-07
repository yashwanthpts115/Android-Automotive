---
name: navigation-coroutines
description: Standards for Navigation Compose, route definitions, Kotlin Coroutines, and Flow operators in EV_Dashboard.
---

# Navigation Compose & Coroutines Guidelines

## Activation Conditions
Activate this skill when adding or updating navigation routes, bottom bar tabs, Coroutine scopes, Flow operations, or asynchronous tasks.

---

## 1. Navigation Architecture ([AppNavigation.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/navigation/AppNavigation.kt))

* The app uses **Navigation Compose** (`androidx.navigation:navigation-compose:2.8.8`).
* Routes are defined in a sealed class ([Screen.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/navigation/Screen.kt)):
  * `Screen.Dashboard` -> `"dashboard"`
  * `Screen.Battery` -> `"battery"`
  * `Screen.Trips` -> `"trips"`
  * `Screen.Status` -> `"status"`

```kotlin
@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Dashboard.route,
        modifier = modifier
    ) {
        composable(Screen.Dashboard.route) { DashboardComponent(modifier = Modifier.fillMaxSize()) }
        composable(Screen.Battery.route) { BatteryComponent(modifier = Modifier.fillMaxSize()) }
        composable(Screen.Trips.route) { TripComponent(modifier = Modifier.fillMaxSize()) }
        composable(Screen.Status.route) { VehicleStatusScreen(modifier = Modifier.fillMaxSize()) }
    }
}
```

---

## 2. Structured Concurrency Standards

* Always scope coroutines to `viewModelScope` inside ViewModels. Never use `GlobalScope`.
* Collect `Flows` inside ViewModels using `.launchIn(viewModelScope)` or `.onEach { ... }`.
* Handle cancellation automatically when ViewModel is cleared by overriding `onCleared()`.

```kotlin
init {
    carRepository.currentGear.onEach { gear ->
        _uiState.update { current -> current.copy(driveMode = gear) }
    }.launchIn(viewModelScope)
}
```
