package com.example.ev_dashboard.components.trip

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ev_dashboard.R
import com.example.ev_dashboard.ui.theme.CurrentSpeedTextCLR
import com.example.ev_dashboard.ui.theme.DarkMidnightBlue
import com.example.ev_dashboard.ui.theme.RockBlue

@Composable
fun WeeklyDistanceCard(
    modifier: Modifier,
    weeklyData: List<DayDistance> = SampleTripData.weeklyDistances
) {
    val maxDistance = (weeklyData.maxOfOrNull { it.distanceKm } ?: 100f).coerceAtLeast(1f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(DarkMidnightBlue)
            .padding(
                start = 20.dp,
                top = 16.dp,
                end = 20.dp,
                bottom = 14.dp
            )
    ) {
        Text(
            text = stringResource(R.string.weekly_distance_title),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = CurrentSpeedTextCLR
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            weeklyData.forEach { item ->
                val barFraction = (item.distanceKm / maxDistance).coerceIn(0.1f, 1.0f)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .fillMaxHeight(barFraction)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RockBlue)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = item.day,
                        fontSize = 13.sp,
                        color = Color(0xFF9EADC4),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
