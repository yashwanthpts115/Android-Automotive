package com.example.ev_dashboard.components.trip

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ev_dashboard.R
import com.example.ev_dashboard.components.TopComponent
import com.example.ev_dashboard.viewmodel.DashboardViewModel

@Composable
fun TripComponent(
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = modifier
    ) {
        TopComponent(
            topComponentTitle = stringResource(R.string.trip_title),
            topComponentSubTitle = stringResource(R.string.trip_subtitle),
            modifier = Modifier
                .padding(
                    start = 24.5.dp,
                    top = 3.dp
                )
                .height(57.dp)
                .width(300.dp)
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
            WeeklyDistanceCard(
                weeklyData = uiState.weeklyDistances,
                modifier = Modifier
                    .width(572.dp)
                    .fillMaxHeight()
            )

            Spacer(
                modifier = Modifier.width(18.dp)
            )

            Column(
                modifier = Modifier
                    .width(346.dp)
                    .fillMaxHeight()
            ) {
                TodayTripCard(
                    distance = uiState.todayTripDistance,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                )

                Spacer(
                    modifier = Modifier.height(12.dp)
                )

                RecentTripsCard(
                    recentTrips = uiState.recentTrips,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(141.dp)
                )
            }
        }
    }
}
