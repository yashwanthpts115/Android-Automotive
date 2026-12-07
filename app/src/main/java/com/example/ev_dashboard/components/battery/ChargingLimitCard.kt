
package com.example.ev_dashboard.components.battery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ev_dashboard.ui.theme.RockBlue
import com.example.ev_dashboard.ui.theme.lightTextColor

@Composable
fun ChargingLimitCard(
    modifier: Modifier = Modifier,
    batteryLevel: Int = 80,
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
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Text(
                    text = stringResource(R.string.charging_limit_title),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = CurrentSpeedTextCLR
                )

                Text(
                    text = "$batteryLevel%",
                    fontSize = 29.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF70E1BC)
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
                    .background(RockBlue)
            )
        }

        Text(
            text = stringResource(R.string.charging_limit_recommendation),
            fontSize = 11.sp,
            color = lightTextColor
        )
    }
}
