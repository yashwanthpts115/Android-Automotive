package com.example.ev_dashboard.navigation

sealed class Screen(val route: String, val title: String) {
    object Dashboard : Screen("dashboard", "Dashboard")
    object Battery : Screen("battery", "Battery")
    object Trips : Screen("trips", "Trips")
    object Status : Screen("status", "Status")
}

val bottomNavScreens = listOf(
    Screen.Dashboard,
    Screen.Battery,
    Screen.Trips,
    Screen.Status
)
