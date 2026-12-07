---
name: dependency-management
description: Guidelines for inspecting and updating Gradle dependencies, version catalogs (libs.versions.toml), and build compatibility.
---

# Dependency Management & Build Compatibility

## Activation Conditions
Activate this skill when inspecting, proposing, adding, or updating Gradle dependencies, version catalogs, or build scripts.

---

## 1. Verified Dependency Stack ([gradle/libs.versions.toml](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/gradle/libs.versions.toml))

* **Android Gradle Plugin (AGP):** `9.5.3`
* **Kotlin:** `2.2.10`
* **Compile / Target SDK:** `37` | **Min SDK:** `34`
* **Compose BOM:** `2026.02.01`
* **Material 3:** `1.4.0`
* **Navigation Compose:** `2.8.8`

---

## 2. Dependency Modification Rules

1. **Explicit Approval Required:** Never add, remove, or upgrade a library or plugin without user approval via the 9-point Change Proposal.
2. **Version Catalog First:** All dependencies MUST be declared in `gradle/libs.versions.toml` using `alias(libs.plugins...)` or `libs.androidx...`.
3. **Compose BOM Alignment:** Use Compose BOM (`platform(libs.androidx.compose.bom)`) to manage Compose library versions consistently.
4. **Automotive Library:** The `android.car` framework library is provided by AAOS SDK via `useLibrary("android.car")` inside `app/build.gradle.kts`. Do not add custom third-party Car API JARs.
