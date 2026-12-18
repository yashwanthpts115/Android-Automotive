package com.example.ev_dashboard.components.status

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ev_dashboard.ui.theme.DriveDText
import com.example.ev_dashboard.viewmodel.DashboardViewModel

@Composable
fun VehicleStatusScreen(
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val hasWarnings = uiState.vehicleCheckItems.any { it.isWarning || it.statusColor != DriveDText }
    val systemStatusText = if (hasWarnings) {
        "ATTENTION REQUIRED"
    } else {
        "ALL SYSTEMS OK"
    }

    Column(
        modifier = modifier
    ) {
        VehicleStatusHeader(
            modifier = Modifier
                .padding(
                    start = 24.dp,
                    top = 3.dp
                )
                .height(57.dp)
                .width(300.dp)
        )

        Row(
            modifier = Modifier
                .padding(
                    start = 24.dp,
                    top = 16.dp,
                    end = 24.dp
                )
                .fillMaxWidth()
                .height(257.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            VehicleCheckCard(
                systemStatusText = systemStatusText,
                items = uiState.vehicleCheckItems,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )

            TyrePressureCard(
                frontLeft = uiState.frontLeftTyre,
                frontRight = uiState.frontRightTyre,
                rearLeft = uiState.rearLeftTyre,
                rearRight = uiState.rearRightTyre,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}
