---
name: debugging-diagnostics
description: Diagnostic procedures for Gradle build errors, Kotlin compiler issues, Logcat analysis, and runtime triage.
---

# Debugging & Diagnostic Triage Procedures

## Activation Conditions
Activate this skill when investigating Gradle build failures, Kotlin compilation errors, Logcat crash traces, or AAOS VHAL Binder IPC errors.

---

## 1. Diagnostic Step-by-Step Triage

1. **Gradle Build Verification:** Run `gradle_build` (`app:assembleDebug`) to capture exact compiler error output.
2. **Static Analysis:** Run `analyze_file` on affected files to check for missing imports, unresolved references, or type mismatches.
3. **Logcat Inspection:** Run `read_logcat` with `applicationId = "com.example.ev_dashboard"` to analyze runtime exceptions or Car API Binder logs.
4. **Isolate Root Cause:** Differentiate between UI composition errors, ViewModel scope failures, or AAOS VHAL Binder disconnection errors.

---

## 2. Common AAOS Issues & Solutions

| Observed Issue | Root Cause | Solution |
| :--- | :--- | :--- |
| `"You can't use this feature while driving"` blocking screen | Missing AAOS Distraction Optimization declaration. | Add `<meta-data android:name="distractionOptimized" android:value="true" />` to `MainActivity` in `AndroidManifest.xml`. |
| Top header cut off by status bar | Missing top inset padding. | Add `.statusBarsPadding()` or `WindowInsets.statusBars` in `TopBarComponent`. |
| Bottom navigation bar drawn behind HVAC controls | Missing bottom inset padding. | Add `.navigationBarsPadding()` to `BottomBarComponent` in `MainActivity.kt`. |
| Extended Control gear change does not update UI | Callback registered only for `GEAR_SELECTION` (`0x11400400`), but emulator fires `CURRENT_GEAR` (`0x11400401`). | Register `CarPropertyEventCallback` for both `CURRENT_GEAR` and `GEAR_SELECTION` in `CarRepository`. |
