package com.example.ev_dashboard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.example.ev_dashboard.components.BottomBarComponent
import com.example.ev_dashboard.components.TopBarComponent
import com.example.ev_dashboard.components.rememberLiveTopBarStatus
import com.example.ev_dashboard.navigation.AppNavHost
import com.example.ev_dashboard.ui.theme.BackgroundBlue
import com.example.ev_dashboard.ui.theme.EV_DashboardTheme
import com.example.ev_dashboard.viewmodel.DashboardViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EV_DashboardTheme {
                val navController = rememberNavController()
                val dashboardViewModel: DashboardViewModel = viewModel()
                val uiState by dashboardViewModel.uiState.collectAsState()
                val topBarStatus = rememberLiveTopBarStatus(
                    outsideTemperatureText = uiState.outsideTemperatureText,
                )

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    topBar = {
                        TopBarComponent(
                            statusText = topBarStatus,
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                        )
                    },
                    bottomBar = {
                        BottomBarComponent(
                            navController = navController,
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .height(52.dp)
                        )
                    },
                    content = { innerPadding ->
                        Box(
                            modifier = Modifier
                                .padding(innerPadding)
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .background(BackgroundBlue)
                        ) {
                            AppNavHost(
                                navController = navController,
                                dashboardViewModel = dashboardViewModel,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                )
            }
        }
    }
}