---
name: change-proposal
description: Guidelines and mandatory template for submitting 9-point Change Proposals for approval before major modifications.
---

# Mandatory Change Proposal System

## Activation Conditions
Activate this skill whenever a requested or recommended task involves significant codebase modifications (dependencies, architecture, database, navigation, Car API write controls, or manifest changes).

---

## The 9-Point Change Proposal Template

When requesting user approval for significant changes, the AI agent **MUST** present the proposal in the following format:

```markdown
# 📋 Change Proposal: [Short Title]

### 1. Current Implementation
[Describe the existing code, architecture, or behavior in the project today.]

### 2. Identified Problem / Opportunity
[Explain clearly why a change is needed or what technical benefit it provides.]

### 3. Recommended Solution
[Provide a clear description of the proposed engineering solution.]

### 4. Project Alignment
[Explain why this solution fits the EV_Dashboard architecture and conventions.]

### 5. Alternatives & Trade-offs
[List alternative solutions considered and why they were rejected.]

### 6. Exact Affected Files
- `app/build.gradle.kts`
- `app/src/main/java/com/example/ev_dashboard/repository/CarRepository.kt`

### 7. Dependencies, Permissions & Configurations
[List any new Gradle dependencies, manifest permissions, or XML resources required.]

### 8. Potential Risks & Compatibility
[Identify potential regression risks, AAOS emulator limitations, or breaking changes.]

### 9. Validation & Testing Plan
[Detail how the change will be tested and verified (e.g. gradle_build, ADB VHAL inject, deploy).]

---
**Approval Request:** Would you like me to proceed with this proposed implementation?
```

---

## Rules of Approval
1. **Explicit Consent Required:** Never treat silence, ambiguity, or a general question as authorization.
2. **Scope Boundary:** Approval applies strictly to the proposed scope. Do not slip in extra unrequested changes.
3. **Rejection Handling:** If the proposal is rejected, document the rejection reason in ADR or task log, and do not re-propose without modified parameters.
