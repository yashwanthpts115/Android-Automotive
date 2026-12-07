---
name: architecture-decisions
description: Standards for recording and updating Architecture Decision Records (ADR) in docs/architecture/decisions/.
---

# Architecture Decision Record (ADR) System

## Activation Conditions
Activate this skill whenever proposing, documenting, or superseding major architectural decisions in EV_Dashboard.

---

## 1. ADR Index & Location
All Architecture Decision Records reside in `docs/architecture/decisions/`.
The master index is maintained in [docs/architecture/decisions/README.md](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/docs/architecture/decisions/README.md).

---

## 2. ADR Lifecycle States
* **PROPOSED:** Decision is under review via 9-point Change Proposal.
* **ACCEPTED:** User explicitly approved the proposal.
* **REJECTED:** User rejected the proposal. Document reasons and retain file for history.
* **SUPERSEDED:** Replaced by a newer approved ADR (`SUPERSEDED by ADR-YYY`).

---

## 3. Mandatory ADR File Structure

```markdown
# ADR-XXX: [Descriptive Title]

* **Status:** PROPOSED
* **Date:** YYYY-MM-DD
* **Author:** Senior Android Architect

## Context & Problem Statement
[Describe the problem or requirement that prompted this decision.]

## Decision Outcome
* **Chosen Option:** [Option Name]
* **Rationale:** [Technical justification]

### Positive Consequences
* [Benefit A]
* [Benefit B]

### Negative Consequences / Trade-offs
* [Trade-off A]

## Affected Files
* `app/src/main/java/com/example/ev_dashboard/...`
```
