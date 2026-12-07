---
name: kotlin-compose
description: Standards for writing modern, idiomatic Kotlin code and Jetpack Compose UIs in EV_Dashboard.
---

# Kotlin & Jetpack Compose Engineering Standards

## Activation Conditions
Activate this skill whenever writing or refactoring Kotlin code, Jetpack Compose UI elements, layout composables, or modifiers.

---

## 1. Kotlin Code Quality Standards
* **Language:** 100% Kotlin 2.2.10. Java code is strictly prohibited.
* **Null Safety:** Use explicit nullability (`String?`, `?.let`, `?:`). Avoid `!!` assertion operators.
* **Immutability:** Prefer `val` over `var`, and immutable collections (`listOf`, `mapOf`).
* **Trailing Commas:** Always use trailing commas in multi-line parameters and argument lists.

---

## 2. Jetpack Compose Best Practices

### A. Modifiers
* Every public/reusable Composable that emits UI **MUST** accept a `modifier: Modifier = Modifier` default parameter.
* Always pass the modifier down to the root layout element inside the composable.

```kotlin
// ✅ Correct Composable Signature
@Composable
fun CurrentBatteryCard(
    batteryLevel: Int,
    estimatedRange: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(DarkMidnightBlue)
    ) { ... }
}
```

### B. State Hoisting
* Keep leaf card composables stateless by hoisting state up to screen containers or `DashboardViewModel`.
* Pass primitive data or UI state objects down, and lambda event callbacks up (`onClick: () -> Unit`).

### C. Recomposition & Performance
* Avoid allocating heavy objects or running calculations inside `@Composable` body without `remember`.
* Derived values should use `remember(key) { ... }` or `derivedStateOf`.

### D. Layout Responsiveness
* Do NOT hardcode fixed screen widths (`.width(984.dp)`). Use `.fillMaxWidth()` and weight-based layouts (`Modifier.weight(1f)`).
* Wrap vertical screen content in `.verticalScroll(rememberScrollState())` to prevent card clipping.
