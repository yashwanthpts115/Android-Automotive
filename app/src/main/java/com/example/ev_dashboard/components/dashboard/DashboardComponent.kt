package com.example.ev_dashboard.components.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ev_dashboard.R
import com.example.ev_dashboard.components.TopComponent
import com.example.ev_dashboard.ui.theme.RockBlue
import com.example.ev_dashboard.viewmodel.DashboardViewModel

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

@Composable
fun DashboardComponent(
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier.verticalScroll(rememberScrollState())
    ) {

        TopComponent(
            topComponentTitle = stringResource(R.string.dashboard_title),
            topComponentSubTitle = stringResource(R.string.dashboard_subtitle),
            modifier = Modifier
                .padding(
                    start = 24.5.dp,
                    top = 4.dp
                )
                .height(52.dp)
                .width(235.dp)
        )

        Row(
            modifier = Modifier
                .padding(
                    start = 24.5.dp,
                    top = 16.dp,
                    end = 24.5.dp
                )
                .fillMaxWidth()
                .height(257.dp),
            verticalAlignment = Alignment.Top
        ) {

            CurrentSpeedCard(
                speed = uiState.speedKmh,
                title = stringResource(R.string.current_speed_title),
                unit = stringResource(R.string.current_speed_unit),
                buttonTitle = uiState.driveMode.label,
                arcColor = RockBlue,
                onButtonClick = { viewModel.cycleDriveMode() },
                modifier = Modifier
                    .width(427.dp)
                    .height(257.dp)
            )

            Spacer(
                modifier = Modifier.width(18.dp)
            )
            Column(
                modifier = Modifier
                    .width(490.dp)
                    .height(257.dp)
            ) {

                CurrentBatteryCard(
                    batteryLevel = uiState.batteryPercent,
                    estimatedRange = uiState.estimatedRangeKm,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(115.dp)
                )
                Spacer(
                    modifier = Modifier.height(12.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {

                    TripCard(
                        distance = uiState.todayTripDistanceKm,
                        elapsedTime = uiState.todayTripDuration,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    VehicleHealthCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }
    }
}
