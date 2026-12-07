---
name: material3-figma
description: Material 3 design system rules, custom Canvas rendering, and Figma-to-Compose translation guidelines.
---

# Material 3 & Figma Design Implementation

## Activation Conditions
Activate this skill when creating, updating, or styling Jetpack Compose UI components, Material 3 themes, custom canvas gauges, or translating design specs into Compose.

---

## 1. Material 3 Design Tokens in EV_Dashboard

### Color Tokens ([Color.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/ui/theme/Color.kt))
* **Background:** `BackgroundBlue` (`#0B1423`) – App canvas dark background
* **Card Surface:** `DarkMidnightBlue` (`#182338`) – Container background for telemetry cards
* **Cyan Accents:** `RockBlue` (`#67D9FF`) & `ChargeArcColor` (`#6FE4B2`) – Active meters, gauge arcs, and tab indicators
* **Text Colors:** White (`#FFFFFF`), `CurrentSpeedTextCLR` (`#B7C5D9`), `lightTextColor` (`#9BAFC8`)

### Theme Configuration ([Theme.kt](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/app/src/main/java/com/example/ev_dashboard/ui/theme/Theme.kt))
* Set `dynamicColor = false` in `EV_DashboardTheme` so user system wallpapers on Android 12+ do not override the custom dark EV dashboard branding.

---

## 2. Custom Canvas Rendering Standards

For custom speedometer gauges and circular meters (e.g. `CurrentSpeedCard`):
* Use Compose `Canvas` with `drawOval` and `drawArc`.
* Always calculate stroke widths and oval sizes dynamically based on `size.width` and `size.height` instead of hardcoded pixel offsets.
* Use `StrokeCap.Round` for modern rounded meter ends.

```kotlin
Canvas(modifier = Modifier.fillMaxSize()) {
    val strokeWidth = 12.dp.toPx()
    val ovalSize = Size(width = size.width - strokeWidth, height = size.height - strokeWidth)
    drawArc(
        color = arcColor,
        startAngle = -103f,
        sweepAngle = 26f,
        useCenter = false,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )
}
```

---

## 3. Custom Progress Bars vs Built-in Components
* When standard `LinearProgressIndicator` lacks necessary rounded corner caps or background track styling, use a custom stacked `Box` container:

```kotlin
Box(
    modifier = Modifier
        .fillMaxWidth()
        .height(7.dp)
        .clip(RoundedCornerShape(20.dp))
        .background(Color(0xFF34445A))
) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .fillMaxWidth(progress)
            .clip(RoundedCornerShape(20.dp))
            .background(RockBlue)
    )
}
```
