---
name: professional-code-review
description: Code review protocols, static analysis inspections, security audits, and severity-ranked findings reporting.
---

# Professional Code Review & Static Analysis

## Activation Conditions
Activate this skill when performing read-only code reviews, static code analysis, security checks, or architectural audits on EV_Dashboard.

---

## 1. Code Review Severity Scale

Classify all findings into one of four severity levels:

1. **🔴 CRITICAL:** Application crash, memory leak, security vulnerability, or broken AAOS VHAL Binder connection.
2. **🟠 HIGH:** Incorrect state management, unhandled exception in Flow collection, or hardcoded layout overflow.
3. **🟡 MEDIUM:** Hardcoded string literals, sub-pixel DP fractions, or unused imports/variables.
4. **🔵 LOW:** Minor styling, formatting, or missing trailing commas.

---

## 2. Review Inspection Checklist

* [ ] **Architecture:** Is logic cleanly separated between UI, ViewModel, and Repository?
* [ ] **State Management:** Is UI state immutable (`DashboardUiState`) and collected safely (`collectAsState()`)?
* [ ] **Vehicle Safety:** Are Car API calls guarded against `SecurityException` when writing properties?
* [ ] **Layout Responsiveness:** Are fixed pixel/dp screen width constraints avoided in favor of `fillMaxWidth()`?
* [ ] **Window Insets:** Are `statusBarsPadding()` and `navigationBarsPadding()` applied properly?
* [ ] **Localization:** Are user-facing strings externalized in `res/values/strings.xml`?

---

## 3. Read-Only Review Policy
* Code reviews and audits must remain **READ-ONLY**. Do NOT modify source files unless the user explicitly commands code fixes.
