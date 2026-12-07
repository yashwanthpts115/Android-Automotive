package com.example.ev_dashboard.components.trip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ev_dashboard.R
import com.example.ev_dashboard.ui.theme.CurrentSpeedTextCLR
import com.example.ev_dashboard.ui.theme.DarkMidnightBlue

@Composable
fun RecentTripsCard(
    modifier: Modifier,
    recentTrips: List<RecentTrip> = SampleTripData.recentTrips
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(DarkMidnightBlue)
            .padding(
                horizontal = 20.dp,
                vertical = 14.dp
            ),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.recent_trips_title),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = CurrentSpeedTextCLR
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            recentTrips.forEach { trip ->
                RecentTripItem(
                    modifier = Modifier,
                    dayAndLocation = trip.dayAndLocation,
                    distance = trip.distance
                )
            }
        }
    }
}
