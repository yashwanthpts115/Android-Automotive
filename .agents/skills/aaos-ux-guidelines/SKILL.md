---
name: aaos-ux-guidelines
description: Android Automotive OS (AAOS) UX guidelines, glanceability standards, driver distraction rules, and touch target sizes.
---

# AAOS Automotive UX & Driver Distraction Guidelines

## Activation Conditions
Activate this skill when designing, reviewing, or implementing UI components specifically targeting Android Automotive head unit displays.

---

## 1. Glanceability & Information Hierarchy
* **Glanceable Telemetry:** Important driving telemetry (Speed, Range, Gear) MUST be readable within 1–2 seconds at a glance.
* **Large High-Contrast Typography:** Use bold, large font sizes for primary telemetry (e.g. `58.sp` for speedometer, `45.sp` for battery percentage).
* **Color Contrast:** Ensure high contrast against dark dashboard background (`BackgroundBlue` `#0B1423`). Use cyan/mint accents (`RockBlue` `#67D9FF`) for active indicators.

---

## 2. Touch Target Standards for Vehicles
* **Minimum Touch Target Size:** Touch targets for interactive elements (such as bottom bar tabs and drive mode pills) **MUST be at least 48dp x 48dp** to accommodate driver interaction in moving vehicles.
* **Sufficient Padding:** Provide at least `12.dp` padding between adjacent touchable controls to prevent accidental taps.

---

## 3. Driver Distraction & Runtime UX Restrictions

### A. Manifest Metadata Scope
* Declaring `<meta-data android:name="distractionOptimized" android:value="true" />` in `AndroidManifest.xml` for `MainActivity` is the developer's declared claim that the activity UI adheres to driver distraction design rules.
* **Metadata Limitation:** Manifest metadata alone does **NOT** grant unconditional runtime permission to display arbitrary UI while driving. On production OEM vehicles, the system UI and OS policies enforce active driver distraction limits.

### B. `CarUxRestrictionsManager` Runtime Evaluation
Applications operating in Android Automotive OS must monitor active runtime driving restrictions using `CarUxRestrictionsManager`:

```kotlin
val uxRestrictionsManager = car.getCarManager(Car.CAR_UX_RESTRICTION_SERVICE) as CarUxRestrictionsManager
uxRestrictionsManager.registerListener { restrictions ->
    val activeRestrictions = restrictions.activeRestrictions
    if ((activeRestrictions and CarUxRestrictions.UX_RESTRICTIONS_FULLY_RESTRICTED) != 0) {
        // Vehicle is moving under active driver distraction restrictions
        // Suppress long text lists, complex animations, or modal overlays
    }
}
```

### C. UX Restrictions Compliance Rules
* Suppress unskippable modal overlays, complex setup flows, or long scrolling text lists when driving restrictions are active.
* Distinguish parked-only activities (video streaming, web browsers, games) from activities designed to operate while driving (instrument clusters, dashboards, turn-by-turn navigation, media audio).
