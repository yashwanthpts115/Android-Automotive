---
name: project-governance
description: Global project rules, permission-first development policy, change approval boundaries, and scope control for EV_Dashboard.
---

# Project Governance & Scope Control

## Activation Conditions
Activate this skill for every task before modifying code, proposing architecture changes, adding libraries, or altering configuration in the EV_Dashboard repository.

---

## Mandatory Governance Rules

### 1. Permission-First Development Policy
* **Read-Only Operations:** Searching code, inspecting project files, analyzing errors, running build checks, and drafting proposal documents DO NOT require prior approval.
* **Significant Changes:** Introducing libraries, changing Gradle scripts, altering architecture, adding database/DI frameworks, modifying manifest permissions, or changing Car API write behaviors **REQUIRE EXPLICIT USER APPROVAL**.

### 2. Mandatory Approval Workflow
1. Inspect the codebase thoroughly.
2. Formulate the solution.
3. If the task involves high-risk or significant changes, present the 9-point Change Proposal.
4. Wait for explicit user authorization (`"Approved"` / `"Proceed"`). Never interpret silence or general discussion as approval.
5. Execute strictly within the approved scope.

### 3. Vehicle Control & Property Write Approval Boundaries
* **Strict Vehicle Property Write Policy:** Writing to any vehicle property via `CarPropertyManager.setProperty(...)` is safety-critical.
* **Pre-Proposal Verification Rules:** Before proposing any vehicle property write feature, the AI agent MUST explicitly verify and document:
  1. Official property ID and area ID (`VehicleAreaType.VEHICLE_AREA_TYPE_GLOBAL` or specific area).
  2. Property access mode configuration (`CarPropertyConfig.VEHICLE_PROPERTY_ACCESS_READ_WRITE` or `WRITE`). Note that standard AOSP gear properties (`GEAR_SELECTION` & `CURRENT_GEAR`) are `READ_ONLY`.
  3. Required Android permission declarations (`Car.PERMISSION_POWERTRAIN` or privileged OEM permissions).
  4. OEM hardware support and test environment capability.
* **Never Assume Permission:** Never treat markdown instruction documentation or general feature prompts as implicit authorization to implement vehicle property write commands.

---

## Scope Control & Safeguards
* Do not make unrequested edits to unrelated files while resolving a specific task.
* Never upgrade dependencies or Gradle plugins automatically unless explicitly asked.
* Always verify changes using `gradle_build` before marking a task as complete.
