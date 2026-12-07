# EV_Dashboard Architecture Decision Records (ADR)

This directory contains the **Architecture Decision Records (ADRs)** for the EV_Dashboard project.

An Architecture Decision Record captures an important architectural choice made for this codebase, along with its context, rationale, trade-offs, and consequences.

---

## 📋 ADR Workflow

### 1. Proposing a Decision
When a major architectural choice is required (such as adding a database, modifying navigation structure, or changing Car API handling):
1. Create a draft ADR file named `ADR-XXX-<short-title>.md` (e.g., `ADR-001-car-api-repository-pattern.md`).
2. Mark the initial status as `PROPOSED`.
3. Present the mandatory 9-point Change Proposal to the user.

### 2. Recording Approval or Rejection
* **If Approved:** Change status to `ACCEPTED`, record the date, and commit the ADR alongside the implementation.
* **If Rejected:** Change status to `REJECTED`, document the user's feedback/reasoning, and retain the ADR file as historical context so future agents do not re-propose the rejected option.

### 3. Superseding a Decision
If an existing `ACCEPTED` decision is replaced by a newer decision:
1. Update the old ADR's status to `SUPERSEDED by ADR-YYY`.
2. Reference the old ADR in the new ADR under `Replaces: ADR-XXX`.

---

## 📝 ADR Template Format

```markdown
# ADR-XXX: [Short Descriptive Title]

* **Status:** [PROPOSED | ACCEPTED | REJECTED | SUPERSEDED by ADR-YYY]
* **Date:** YYYY-MM-DD
* **Author:** Senior Android Architect / AI Agent

## Context & Problem Statement
Describe the technical context, requirements, or problem that prompted this decision.

## Decision Drivers
* Requirement A (e.g. AAOS VHAL real-time performance)
* Requirement B (e.g. Testability & Compose state hoisting)

## Considered Options
1. Option 1 (Chosen)
2. Option 2 (Alternative)

## Decision Outcome
* **Chosen Option:** Option 1
* **Rationale:** Explain why this option best fits the project.

### Positive Consequences
* Benefit A
* Benefit B

### Negative Consequences / Trade-offs
* Constraint A

## Affected Files & Modules
* `app/src/main/java/com/example/ev_dashboard/...`
```

---

## 📂 Current Decision Index

| ID | Title | Status | Date |
| :--- | :--- | :--- | :--- |
| **ADR-001** | [MVVM & Repository Pattern for Car Telemetry](#) | `ACCEPTED` | 2025-02-20 |
| **ADR-002** | [Centralized String Localization via strings.xml](#) | `ACCEPTED` | 2025-02-20 |
| **ADR-003** | [Automotive Distraction Optimization Metadata](#) | `ACCEPTED` | 2025-02-20 |
