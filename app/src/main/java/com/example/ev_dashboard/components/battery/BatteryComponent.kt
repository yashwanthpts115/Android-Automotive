package com.example.ev_dashboard.components.battery

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import com.example.ev_dashboard.components.dashboard.CurrentSpeedCard
import com.example.ev_dashboard.ui.theme.ChargeArcColor
import com.example.ev_dashboard.viewmodel.DashboardViewModel

@Composable
fun BatteryComponent(
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
    ) {

        TopComponent(
            topComponentTitle = stringResource(R.string.battery_title),
            topComponentSubTitle = stringResource(R.string.battery_subtitle),
            modifier = Modifier
                .padding(
                    start = 24.5.dp,
                    top = 3.dp
                )
                .height(57.dp)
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
                speed = "${uiState.batteryPercent}%",
                modifier = Modifier
                    .width(427.dp)
                    .height(257.dp),
                title = stringResource(R.string.state_of_charge_title),
                unit = stringResource(R.string.remaining_format, uiState.estimatedRangeKm),
                buttonTitle = stringResource(R.string.charging_off),
                arcColor = ChargeArcColor
            )

            Spacer(
                modifier = Modifier.width(18.dp)
            )
            Column(
                modifier = Modifier
                    .width(490.dp)
                    .height(257.dp)
            ) {
                CurrentChargingStatus(
                    chargingStatus = uiState.chargingStatus,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(117.dp)
                )
                Spacer(
                    modifier = Modifier.height(12.dp)
                )

                ChargingLimitCard(
                    batteryLevel = uiState.chargingLimitPercent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(125.dp)
                )

            }
        }
    }
}
