package com.example.ev_dashboard.components.trip

data class DayDistance(
    val day: String,
    val distanceKm: Float
)

data class RecentTrip(
    val dayAndLocation: String,
    val distance: String
)

object SampleTripData {
    val weeklyDistances = listOf(
        DayDistance("M", 20f),
        DayDistance("T", 45f),
        DayDistance("W", 32f),
        DayDistance("T", 60f),
        DayDistance("F", 42f),
        DayDistance("S", 30f),
        DayDistance("S", 50f)
    )

    val recentTrips = listOf(
        RecentTrip("Today • Office", "24.5 km"),
        RecentTrip("Yesterday • Home", "18.2 km"),
        RecentTrip("Monday • Market", "11.7 km")
    )
}
