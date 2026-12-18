package com.example.ev_dashboard.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.ev_dashboard.components.battery.BatteryComponent
import com.example.ev_dashboard.components.dashboard.DashboardComponent
import com.example.ev_dashboard.components.status.VehicleStatusScreen
import com.example.ev_dashboard.components.trip.TripComponent
import com.example.ev_dashboard.viewmodel.DashboardViewModel

@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier,
    dashboardViewModel: DashboardViewModel = viewModel()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Dashboard.route,
        modifier = modifier
    ) {
        composable(Screen.Dashboard.route) {
            DashboardComponent(
                modifier = Modifier.fillMaxSize(),
                viewModel = dashboardViewModel
            )
        }
        composable(Screen.Battery.route) {
            BatteryComponent(
                modifier = Modifier.fillMaxSize(),
                viewModel = dashboardViewModel
            )
        }
        composable(Screen.Trips.route) {
            TripComponent(
                modifier = Modifier.fillMaxSize(),
                viewModel = dashboardViewModel
            )
        }
        composable(Screen.Status.route) {
            VehicleStatusScreen(
                modifier = Modifier.fillMaxSize(),
                viewModel = dashboardViewModel
            )
        }
    }
}
