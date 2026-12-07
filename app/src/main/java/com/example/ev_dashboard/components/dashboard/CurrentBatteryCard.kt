package com.example.ev_dashboard.components.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ev_dashboard.R
import com.example.ev_dashboard.ui.theme.DarkMidnightBlue
import com.example.ev_dashboard.ui.theme.CurrentSpeedTextCLR
import com.example.ev_dashboard.ui.theme.lightTextColor

@Composable
fun CurrentBatteryCard(
    modifier: Modifier = Modifier,
    batteryLevel: Int = 85,
    estimatedRange: Int = 320
) {
    val progress = (batteryLevel.coerceIn(0, 100)) / 100f

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(DarkMidnightBlue)
            .padding(
                horizontal = 17.dp,
                vertical = 10.dp
            ),
        verticalArrangement = Arrangement.SpaceBetween
    ) {

        Text(
            text = stringResource(R.string.battery_level_title),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = CurrentSpeedTextCLR
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {

            Text(
                text = "$batteryLevel%",
                fontSize = 45.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF70E1BC)
            )

            Column(
                modifier = Modifier.padding(end = 65.dp),
                verticalArrangement = Arrangement.Center
            ) {

                Text(
                    text = "$estimatedRange ${stringResource(R.string.unit_km)}",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Text(
                    text = stringResource(R.string.estimated_range),
                    fontSize = 11.sp,
                    color = lightTextColor
                )
            }
        }

        // Custom Box progress bar replacing LinearProgressIndicator
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF34445A))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF70E1BC))
            )
        }
    }
}
