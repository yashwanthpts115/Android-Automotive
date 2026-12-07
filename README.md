# 🚗 EV_Dashboard — Android Automotive OS Digital Instrument Cluster

[![Android Automotive OS](https://img.shields.io/badge/Platform-Android%20Automotive%20OS-brightgreen.svg)](https://developer.android.com/cars/design/automotive-os)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-blue.svg)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose%20M3-4285F4.svg)](https://developer.android.com/jetpack/compose)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-34%20(Android%2014)-orange.svg)](https://developer.android.com/about/versions/14)
[![Compile SDK](https://img.shields.io/badge/Compile%20SDK-37-red.svg)](https://developer.android.com/about/versions/15)

> A modern, reactive digital dashboard and vehicle telemetry hub for Electric Vehicles (EV), built natively for **Android Automotive OS (AAOS)** and high-resolution automotive displays using **Jetpack Compose Material 3** and official **Android Car API (`android.car`)**.

---

## 👤 Developer & Maintainer

* **Developer:** Yashwanth
* **GitHub Profile:** [yashwanthpts115](https://github.com/yashwanthpts115)
* **Repository:** [yashwanthpts115/Android-Automotive](https://github.com/yashwanthpts115/Android-Automotive)

---

## ⚡ Key Highlights & Core Features

* **Real-Time VHAL Integration:** Direct connection to `android.car.Car` and `CarPropertyManager` for Vehicle Hardware Abstraction Layer (VHAL) telemetry events.
* **Reactive MVVM Architecture:** StateFlow-driven `DashboardViewModel` with immutable `DashboardUiState` for lifecycle-aware, zero-lag UI recompositions.
* **4-Tab Navigation Cluster:** Single-activity architecture hosting `Dashboard`, `Battery`, `Trips`, and `Vehicle Status` screens with custom animated sliding tab indicators.
* **Custom Compose Graphics:** Canvas-rendered arc speedometer gauge and interactive weekly distance bar chart visualizations.
* **Automotive Distraction Optimization:** Built with `distractionOptimized="true"` and compliant with `CarUxRestrictionsManager` safety guidelines.
* **Permission & Safety Governance:** Clean separation of powertrain permissions (`android.car.permission.CAR_POWERTRAIN` & `CONTROL_CAR_POWERTRAIN`).

---

## 🛠️ Technology Stack

| Component | Specification |
| :--- | :--- |
| **Language** | Kotlin `2.2.10` |
| **Build System** | Gradle `9.5.3` / AGP `9.5.3` with Version Catalog (`libs.versions.toml`) |
| **SDK Versions** | Compile SDK `37` \| Target SDK `37` \| Min SDK `34` (Android 14) |
| **UI Framework** | Jetpack Compose BOM `2026.02.01` + Material 3 `1.4.0` |
| **Navigation** | Navigation Compose `2.8.8` |
| **State Management**| Kotlin Coroutines & `StateFlow` |
| **Automotive Framework**| Official `android.car` (`CarPropertyManager`, `VehiclePropertyIds`) |

---

## 📱 Application Screens & Capabilities

### 1. 📊 Dashboard Screen
* **Speedometer Gauge:** Canvas-rendered circular arc displaying live speed (`km/h`) and drive gear mode (`P`, `R`, `N`, `D`).
* **State of Charge (SOC):** Current battery percentage and estimated driving range (`km`).
* **Trip Overview:** Quick-glance odometer and trip consumption statistics.
* **Vehicle Health:** Real-time system diagnostic summary card.

### 2. 🔋 Battery & Charging Screen
* **Battery Telemetry Meter:** Comprehensive state-of-charge visualization.
* **Charging Limit Control:** Interactive slider to set target battery charging limit (50% – 100%).
* **Charging Status Card:** Real-time charging rate, voltage, and estimated completion time.

### 3. 🗺️ Trips & Analytics Screen
* **Today's Trip Overview:** Distance covered, duration, and average energy consumption (`kWh/100km`).
* **Weekly Distance Visualization:** Custom Canvas bar chart depicting 7-day driving history.
* **Recent Trips Log:** Detailed cards breaking down past trip metrics.

### 4. 🚗 Vehicle Status & Diagnostics Screen
* **Tyre Pressure Monitoring System (TPMS):** 4-wheel pressure grid (`PSI`) with visual health indicators.
* **Automotive System Checks:** Real-time diagnostic check for brakes, powertrain, cooling system, and electrical safety.

---

## 🏗️ Android Automotive OS (AAOS) Architecture

```
                                  +-----------------------------+
                                  |   Vehicle Hardware (VHAL)   |
                                  +--------------+--------------+
                                                 |
                                                 v
                                  +-----------------------------+
                                  |    android.car.Car Service  |
                                  |     (CarPropertyManager)    |
                                  +--------------+--------------+
                                                 |
                                                 v
                                  +-----------------------------+
                                  |    CarRepository.kt         |
                                  |  Listens for CURRENT_GEAR   |
                                  |     & GEAR_SELECTION        |
                                  +--------------+--------------+
                                                 | (StateFlow)
                                                 v
                                  +-----------------------------+
                                  |   DashboardViewModel.kt     |
                                  |   (Exposes DashboardUiState)|
                                  +--------------+--------------+
                                                 | (collectAsState)
                                                 v
                                  +-----------------------------+
                                  |  Jetpack Compose M3 UI      |
                                  | (Dashboard, Battery, etc.)  |
                                  +-----------------------------+
```

---

## 📂 Repository Structure

```
EV_Dashboard/
├── AGENTS.md                                # Master AI Agent Instructions & Governance Policy
├── README.md                                # Root GitHub Project Documentation
├── build.gradle.kts                         # Root Gradle build script
├── settings.gradle.kts                      # Project settings & dependency resolution rules
├── gradle.properties                        # JVM memory settings & configuration cache
├── gradlew / gradlew.bat                    # Gradle wrapper binaries
├── .gitignore                               # Configured repository exclusions
├── .agents/skills/                          # 17 Domain-specific AI Agent Skills
├── docs/                                    # Technical documentation & ADR records
│   ├── PROJECT_LOG.md                       # Master development log & bug tracker
│   └── architecture/decisions/README.md     # Architecture Decision Records index
├── gradle/libs.versions.toml                # Centralized Version Catalog
└── app/                                     # Main Application Module
    ├── build.gradle.kts                     # App dependencies & AAOS configuration
    └── src/main/
        ├── AndroidManifest.xml              # AAOS permissions & distraction metadata
        └── java/com/example/ev_dashboard/
            ├── MainActivity.kt              # Single Activity host with edge-to-edge support
            ├── navigation/                  # Navigation Compose destinations & AppNavHost
            ├── viewmodel/                   # DashboardViewModel & DashboardUiState
            ├── repository/                  # CarRepository (AAOS Car API integration)
            ├── components/                  # Modular Jetpack Compose UI cards
            └── ui/theme/                    # Automotive Material 3 design tokens
```

---

## 🚀 Setup & Build Instructions

### Prerequisites
1. **Android Studio:** Android Studio Ladybug or newer with Kotlin 2.2 support.
2. **Android SDK:** Android 14+ (API 34+ / Compile SDK 37).
3. **Automotive Emulator:** Android Automotive OS (AAOS) System Image or Tablet Emulator.

### Building the Project

```bash
# Clone the repository
git clone https://github.com/yashwanthpts115/Android-Automotive.git
cd Android-Automotive

# Build debug APK using Gradle Wrapper
./gradlew assembleDebug
```

---

## 📋 Status & Roadmap

### ✅ Completed Milestones
- [x] Full Jetpack Compose Material 3 UI cluster for AAOS displays.
- [x] Car API (`android.car.Car`) connection & VHAL gear property subscription.
- [x] Single-activity `AppNavHost` architecture with 4 animated tabs.
- [x] Custom Canvas speedometer and weekly distance bar charts.
- [x] String externalization & Material 3 automotive dark theme.
- [x] Repository governance policy (`AGENTS.md`) and ADR records.

### ⏳ Current Pending Items & Future Enhancements
- [ ] Implement dynamic mock telemetry generator for continuous speed/battery simulation.
- [ ] Add unit tests for `CarRepository` and `DashboardViewModel`.
- [ ] Expand VHAL property bindings for live HVAC control and tire pressure sensors.

---

## 📄 License & Governance

This project is maintained by [Yashwanth](https://github.com/yashwanthpts115) under project governance standards outlined in [`AGENTS.md`](./AGENTS.md).
