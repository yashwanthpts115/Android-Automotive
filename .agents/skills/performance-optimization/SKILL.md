---
name: performance-optimization
description: Guidelines for Jetpack Compose performance tuning, recomposition reduction, state stability, and memory profiling.
---

# Jetpack Compose Performance Optimization

## Activation Conditions
Activate this skill when diagnosing UI lag, recomposition overhead, dropped frames, or memory churn in EV_Dashboard.

---

## 1. Recomposition Reduction Standards

* **Pass Primitive or Immutable Props:** Ensure state classes passed to composables are `@Stable` or immutable data classes (`data class DashboardUiState(...)`).
* **Lambda Stabilizing:** Pass function references or lambdas directly (`onClick = viewModel::cycleDriveMode`) or hoist callbacks to prevent lambda allocations from triggering recomposition.
* **Canvas Optimization:** In `CurrentSpeedCard`, keep mathematical conversions and geometry calculations outside the `drawScope` lambda where possible.

```kotlin
// ✅ Efficient State Pass
CurrentSpeedCard(
    speed = uiState.speedKmh,
    buttonTitle = uiState.driveMode.label,
    onButtonClick = viewModel::cycleDriveMode
)
```

---

## 2. Memory & Allocations
* Avoid creating temporary objects inside `@Composable` body (e.g. `Paint()`, `Path()`, `Regex()`). Initialize them outside or wrap with `remember`.
* Ensure `CarRepository` unregisters property event callbacks when ViewModel or Activity is destroyed to prevent binder memory leaks.
