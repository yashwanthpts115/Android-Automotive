package com.example.ev_dashboard.viewmodel

import com.example.ev_dashboard.components.status.TyrePressureData
import com.example.ev_dashboard.components.status.VehicleCheckItem
import com.example.ev_dashboard.components.trip.DayDistance
import com.example.ev_dashboard.components.trip.RecentTrip

enum class DriveMode(val label: String) {
    PARK("PARK • P"),
    REVERSE("REVERSE • R"),
    NEUTRAL("NEUTRAL • N"),
    DRIVE("DRIVE • D")
}

data class DashboardUiState(
    val speedKmh: Int = 68,
    val driveMode: DriveMode = DriveMode.DRIVE,
    val batteryPercent: Int = 85,
    val estimatedRangeKm: Int = 320,
    val todayTripDistanceKm: String = "24.5",
    val todayTripDuration: String = "42 min elapsed",
    val vehicleHealthStatus: String = "ALL NORMAL",
    val isDoorsLocked: Boolean = true,
    val isTyresOk: Boolean = true,

    // Battery Screen Telemetry
    val chargingStatus: String = "Not connected",
    val isConnected: Boolean = false,
    val chargingLimitPercent: Int = 80,

    // Tyre Pressures
    val frontLeftTyre: TyrePressureData = TyrePressureData("Front left", "35 PSI"),
    val frontRightTyre: TyrePressureData = TyrePressureData("Front right", "35 PSI"),
    val rearLeftTyre: TyrePressureData = TyrePressureData("Rear left", "34 PSI"),
    val rearRightTyre: TyrePressureData = TyrePressureData("Rear right", "35 PSI"),

    // Vehicle Check Items
    val vehicleCheckItems: List<VehicleCheckItem> = listOf(
        VehicleCheckItem("Doors & windows", "Closed"),
        VehicleCheckItem("Exterior lights", "Auto"),
        VehicleCheckItem("Seat belts", "Fastened"),
        VehicleCheckItem("Brake system", "Normal")
    ),

    // Trip Analytics
    val todayTripDistance: String = "24.5 km",
    val todayTripDurationEnergy: String = "42 min • 7.2 kWh",
    val weeklyDistances: List<DayDistance> = listOf(
        DayDistance("M", 20f),
        DayDistance("T", 45f),
        DayDistance("W", 32f),
        DayDistance("T", 60f),
        DayDistance("F", 42f),
        DayDistance("S", 30f),
        DayDistance("S", 50f)
    ),
    val recentTrips: List<RecentTrip> = listOf(
        RecentTrip("Today • Office", "24.5 km"),
        RecentTrip("Yesterday • Home", "18.2 km"),
        RecentTrip("Monday • Market", "11.7 km")
    )
)
