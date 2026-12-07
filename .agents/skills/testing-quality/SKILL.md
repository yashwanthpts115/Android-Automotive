---
name: testing-quality
description: Testing standards, unit testing, Compose UI testing, and build verification workflows for EV_Dashboard.
---

# Testing & Quality Assurance Standards

## Activation Conditions
Activate this skill when creating or executing unit tests, instrumentation tests, Compose UI tests, or running automated build validation.

---

## 1. Automated Build Verification Workflow

Before concluding any task or code change:
1. Run `gradle_build` (`app:assembleDebug`) to verify clean compilation with 0 errors.
2. Run `analyze_file` on modified Kotlin files to catch unused imports or lint warnings.

---

## 2. Pure JVM Unit Testing Logic

* Place unit tests under `app/src/test/java/com/example/ev_dashboard/`.
* Dependencies available on `testImplementation`: `junit:junit:4.13.2`.
* Prefer pure JVM unit tests for data classes, state mappers, and pure functions where Android Context is unnecessary:

```kotlin
package com.example.ev_dashboard

import com.example.ev_dashboard.viewmodel.DashboardUiState
import com.example.ev_dashboard.viewmodel.DriveMode
import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardUiStateTest {

    @Test
    fun defaultUiState_hasExpectedInitialValues() {
        val state = DashboardUiState()
        assertEquals(0, state.speedKmh)
        assertEquals(85, state.batteryPercentage)
        assertEquals(DriveMode.DRIVE, state.driveMode)
    }

    @Test
    fun copyState_updatesDriveModeCorrectly() {
        val initialState = DashboardUiState()
        val updatedState = initialState.copy(driveMode = DriveMode.PARK)
        assertEquals(DriveMode.PARK, updatedState.driveMode)
    }
}
```

> **Classpath Note:** `ApplicationProvider` requires `androidx.test:core`. In `app/build.gradle.kts`, `androidx.test.ext:junit` is configured under `androidTestImplementation` (for on-device instrumentation tests under `app/src/androidTest/`), not `testImplementation`. Keep JVM unit tests pure without Android Context dependencies.

---

## 3. Compose UI Instrumentation Testing

* Place UI tests under `app/src/androidTest/java/com/example/ev_dashboard/`.
* Dependencies available on `androidTestImplementation`: `androidx.test.ext:junit:1.3.0`, `ui-test-junit4`, `espresso-core:3.7.0`.

```kotlin
package com.example.ev_dashboard

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.example.ev_dashboard.components.dashboard.CurrentSpeedCard
import com.example.ev_dashboard.ui.theme.EV_DashboardTheme
import org.junit.Rule
import org.junit.Test

class CurrentSpeedCardTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun speedCard_rendersSpeedText() {
        composeTestRule.setContent {
            EV_DashboardTheme {
                CurrentSpeedCard(
                    speed = 65,
                    buttonTitle = "DRIVE • D",
                    onButtonClick = {}
                )
            }
        }
        composeTestRule.onNodeWithText("65").assertIsDisplayed()
    }
}
```

---

## 4. Test Reporting Policy
* Never claim a test passed unless `gradle_build` or test runner executed and returned success.
* Include exact test execution output and status in task reports.
