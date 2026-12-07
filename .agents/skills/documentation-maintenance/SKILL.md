---
name: documentation-maintenance
description: Standards for maintaining technical documentation, master project logs, walkthroughs, and README files.
---

# Documentation Maintenance Standards

## Activation Conditions
Activate this skill whenever creating or updating project documentation, walkthrough artifacts, or project logs.

---

## 1. Primary Documentation Index
* **Root Instructions:** [AGENTS.md](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/AGENTS.md)
* **Architecture Decisions:** [docs/architecture/decisions/README.md](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/docs/architecture/decisions/README.md)
* **Master Project Log:** [docs/PROJECT_LOG.md](file:///C:/Users/Acer/AndroidStudioProjects/EV_Dashboard/docs/PROJECT_LOG.md)

---

## 2. Documentation Maintenance Rules
* **Evidence-Based Documentation:** Document only functionality that has been verified in source code or through build checks.
* **Hyperlink File References:** Always use clickable file hyperlinks using `[filename](file:///absolute/path)` syntax.
* **Keep Code Examples Aligned:** Code snippets inside markdown files MUST match actual production signatures in `app/src/main/java/com/example/ev_dashboard/`.
