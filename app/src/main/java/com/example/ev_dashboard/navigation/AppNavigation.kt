package com.example.ev_dashboard.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.ev_dashboard.components.battery.BatteryComponent
import com.example.ev_dashboard.components.dashboard.DashboardComponent
import com.example.ev_dashboard.components.status.VehicleStatusScreen
import com.example.ev_dashboard.components.trip.TripComponent

@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Dashboard.route,
        modifier = modifier
    ) {
        composable(Screen.Dashboard.route) {
            DashboardComponent(
                modifier = Modifier.fillMaxSize()
            )
        }
        composable(Screen.Battery.route) {
            BatteryComponent(
                modifier = Modifier.fillMaxSize()
            )
        }
        composable(Screen.Trips.route) {
            TripComponent(
                modifier = Modifier.fillMaxSize()
            )
        }
        composable(Screen.Status.route) {
            VehicleStatusScreen(
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
