# EV_Dashboard – AI Engineering Master Instructions

Welcome to the **EV_Dashboard** repository. This file serves as the permanent, authoritative entry point for all AI-assisted engineering tasks in this project.

---

## 1. Verified Project Identity & Tech Stack

* **Project Name:** EV_Dashboard
* **Application ID / Package:** `com.example.ev_dashboard`
* **Primary Target Platform:** Android Automotive OS (AAOS) & Android Tablets/Automotive Displays
* **Primary Language:** Kotlin 2.2.10
* **Build System:** Gradle 9.5.3 / AGP 9.5.3 (`build.gradle.kts` & `app/build.gradle.kts`)
* **SDK Versions:** Compile SDK 37 | Target SDK 37 | Min SDK 34
* **UI Framework:** Jetpack Compose (BOM 2026.02.01) with Material 3 (1.4.0)
* **Navigation:** Navigation Compose (`2.8.8`) with single-activity architecture (`MainActivity.kt`)
* **Architecture:** MVVM Pattern (`DashboardViewModel`, `DashboardUiState`, `CarRepository`)
* **Vehicle Integration:** Official Android Automotive Car API (`android.car.Car`, `CarPropertyManager`, `VehiclePropertyIds`)

---

## 2. Core Governance: Permission-First Development Policy

The AI agent is encouraged to independently inspect source code, analyze architecture, investigate errors, research technical solutions, and prepare implementation proposals.

However, the AI agent **MUST NOT** perform unrequested modifications in any of the following high-risk areas without presenting a mandatory 9-point proposal and obtaining explicit user approval:

### ⚠️ Changes Requiring Explicit User Approval
1. Adding, updating, or removing Gradle dependencies or version catalogs.
2. Modifying Gradle build scripts, plugins, SDK versions, or build configuration.
3. Altering application architecture or core design patterns.
4. Introducing major libraries (e.g. Hilt/Dagger, Room, Retrofit, Ktor).
5. Modifying permissions, features, or activity declarations in `AndroidManifest.xml`.
6. Changing navigation architecture, screen route contracts, or graph definitions.
7. Changing global Material 3 themes, color schemes, or typography systems.
8. Performing large-scale refactoring across multiple components.
9. Changing public data models, repository contracts, or API interfaces.
10. Changing vehicle control functionality, Car API logic, or property write behaviors.
11. Creating new Gradle sub-modules or major package reorganizations.
12. Modifying or overriding previously accepted Architecture Decision Records (ADRs).

---

## 3. Mandatory Change Proposal Format

When approval is required, the AI agent **MUST** present the proposal using the 9-point template defined in [.agents/skills/change-proposal/SKILL.md](.agents/skills/change-proposal/SKILL.md) and wait for user authorization before modifying code.

---

## 4. Vehicle Integration & Safety Restrictions

Because EV_Dashboard targets **Android Automotive OS (AAOS)**, the AI agent must enforce strict automotive safety protocols:

1. **Safety-First Telemetry:** Standard AAOS gear properties (`GEAR_SELECTION` & `CURRENT_GEAR`) are read-only. Never attempt to write to standard gear properties or use fake local state updates upon write failure.
2. **VHAL Access Mode Verification:** Always inspect `CarPropertyConfig.getAccess()` and per-area access via `getAreaIdConfig(areaId).getAccess()` before reading or writing properties.
3. **Permission Hierarchy:** Distinguish ordinary permissions (`Car.PERMISSION_POWERTRAIN`) from privileged OEM system permissions (`android.car.permission.CONTROL_CAR_POWERTRAIN`).
4. **No Fake / Mock Substitutes in Production:** Use official `android.car.*` framework APIs for automotive features. Never substitute Car API with `SensorManager` or fake wrappers unless specifically requested for unit testing.
5. **Driving Distraction Restrictions:** Declare distraction optimization metadata (`distractionOptimized="true"`) while adhering to runtime `CarUxRestrictionsManager` limits.

---

## 5. Coding & Engineering Standards

* **Language:** Kotlin ONLY. Never write Java code.
* **Compose Standards:** 
  * Every reusable composable accepting a `Modifier` MUST default to `modifier: Modifier = Modifier`.
  * Hoist state to ViewModels or parent containers; keep leaf UI cards stateless.
  * Use standard integer DP values (e.g., `24.dp`, `16.dp`) rather than fractional DPs.
* **Window Inset Awareness:** Always handle `statusBarsPadding()` and `navigationBarsPadding()` so UI components render cleanly around system bars.
* **String Resources:** Externalize 100% of user-facing UI text in `res/values/strings.xml`.
* **State Flows:** Use `StateFlow` / `collectAsState()` for lifecycle-aware state observation.

---

## 6. Specialized Skills Index

Detailed technical guidance is maintained inside specialized skill files in `.agents/skills/`:

* [Project Governance](.agents/skills/project-governance/SKILL.md) – Approval boundaries and scope control.
* [EV_Dashboard Context](.agents/skills/ev-dashboard-context/SKILL.md) – Architecture tree, component mapping, and telemetry flow.
* [Change Proposal](.agents/skills/change-proposal/SKILL.md) – Mandatory 9-point proposal template.
* [Kotlin & Compose](.agents/skills/kotlin-compose/SKILL.md) – Idiomatic Kotlin & Jetpack Compose standards.
* [Material 3 & Figma](.agents/skills/material3-figma/SKILL.md) – Design tokens and Canvas rendering rules.
* [MVVM & State](.agents/skills/mvvm-state/SKILL.md) – ViewModel and immutable `DashboardUiState` rules.
* [AAOS Car API](.agents/skills/aaos-car-api/SKILL.md) – AAOS `Car`, `CarPropertyManager`, VHAL read safety & properties.
* [Navigation & Coroutines](.agents/skills/navigation-coroutines/SKILL.md) – Navigation Compose and Flow concurrency rules.
* [Testing & Quality](.agents/skills/testing-quality/SKILL.md) – Unit and Compose UI testing standards.
* [Professional Code Review](.agents/skills/professional-code-review/SKILL.md) – Read-only code audit and severity rules.
* [Architecture Decisions](.agents/skills/architecture-decisions/SKILL.md) – ADR drafting and lifecycle workflow.
* [Dependency Management](.agents/skills/dependency-management/SKILL.md) – Version catalog safety rules.
* [AAOS UX Guidelines](.agents/skills/aaos-ux-guidelines/SKILL.md) – Driver distraction rules and touch specs.
* [Performance Optimization](.agents/skills/performance-optimization/SKILL.md) – Compose recomposition stability rules.
* [Accessibility](.agents/skills/accessibility/SKILL.md) – TalkBack semantics and 48dp+ touch target rules.
* [Documentation Maintenance](.agents/skills/documentation-maintenance/SKILL.md) – Documentation guidelines.
* [Debugging & Diagnostics](.agents/skills/debugging-diagnostics/SKILL.md) – Logcat and VHAL triage procedures.

---

## 7. Mandatory Workflow for Every Future Task

1. Read **`AGENTS.md`** (this file).
2. Load the relevant **`SKILL.md`** file(s) in `.agents/skills/`.
3. Inspect actual source code files in `app/src/main/java/com/example/ev_dashboard/`.
4. Determine whether the task requires prior user approval.
5. Present a 9-point proposal if changes fall into approval-required categories.
6. Implement strictly the authorized scope.
7. Run build verification (`gradle_build`) and validate changes.
8. Report results clearly with file paths and evidence.
