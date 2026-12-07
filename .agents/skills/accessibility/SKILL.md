---
name: accessibility
description: Accessibility standards, TalkBack semantics, text contrast ratios, and accessible touch targets in EV_Dashboard.
---

# Accessibility & TalkBack Semantics Standards

## Activation Conditions
Activate this skill when adding or auditing accessibility features, content descriptions, TalkBack semantic nodes, or touch target sizing in EV_Dashboard.

---

## 1. Content Descriptions & Semantics

* Every interactive icon or custom canvas gauge MUST specify meaningful content descriptions or semantic properties for screen readers:

```kotlin
Box(
    modifier = Modifier
        .semantics { 
            contentDescription = "Drive mode selection button. Current mode: ${driveMode.label}"
            role = Role.Button
        }
        .clickable(onClick = onButtonClick)
) { ... }
```

---

## 2. Color Independence & Contrast Ratios

* Do not rely solely on color to convey critical vehicle health status. Always pair colored pills with clear text labels (e.g. `"ALL NORMAL"`, `"Not connected"`).
* Maintain a contrast ratio of at least 4.5:1 for body text and 3:1 for large headers against dark background containers.
