---
name: mvvm-state
description: Standards for ViewModel architecture, StateFlow handling, and immutable UI state containers in EV_Dashboard.
---

# MVVM Architecture & State Management

## Activation Conditions
Activate this skill when creating or modifying ViewModels, UI State data classes, state collections, or repository integrations.

---

## 1. MVVM Architecture Layers in EV_Dashboard

```
┌─────────────────────────────────┐
│ Compose Screen (View)           │  Observes StateFlow via collectAsState()
└─────────────────────────────────┘
                ▲
                │
┌─────────────────────────────────┐
│ DashboardViewModel              │  Exposes StateFlow<DashboardUiState>
└─────────────────────────────────┘  Handles user Intent actions
                ▲
                │
┌─────────────────────────────────┐
│ CarRepository                   │  Provides reactive Flow<DriveMode> from VHAL
└─────────────────────────────────┘
```

---

## 2. Immutable UI State Container Rules

* All UI state **MUST** be modeled as an immutable Kotlin data class ([DashboardUiState.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/viewmodel/DashboardUiState.kt)).
* Never expose `MutableStateFlow` directly to Composable views. Always expose `StateFlow` via `.asStateFlow()`.
* Update state atomically using `_uiState.update { current -> current.copy(...) }`.

```kotlin
// ✅ Correct Stateflow Declaration & Mutation
class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val carRepository = CarRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    fun cycleDriveMode() {
        val nextMode = when (_uiState.value.driveMode) {
            DriveMode.PARK -> DriveMode.REVERSE
            DriveMode.REVERSE -> DriveMode.NEUTRAL
            DriveMode.NEUTRAL -> DriveMode.DRIVE
            DriveMode.DRIVE -> DriveMode.PARK
        }
        carRepository.setGear(nextMode)
    }
}
```

---

## 3. Composable Collection
* Collect state in Composables using `val uiState by viewModel.uiState.collectAsState()`.
* Pass state values down to leaf cards as primitive props or state data classes.
