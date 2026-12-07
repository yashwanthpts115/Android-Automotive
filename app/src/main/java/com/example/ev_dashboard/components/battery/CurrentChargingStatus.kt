
package com.example.ev_dashboard.components.battery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ev_dashboard.R
import com.example.ev_dashboard.ui.theme.CurrentSpeedTextCLR
import com.example.ev_dashboard.ui.theme.DarkMidnightBlue

@Composable
fun CurrentChargingStatus(
    modifier: Modifier = Modifier,
    chargingStatus: String = stringResource(R.string.charging_not_connected)
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(DarkMidnightBlue)
            .padding(
                horizontal = 17.dp,
                vertical = 10.dp
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(R.string.charging_status_title),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = CurrentSpeedTextCLR
                )

                Text(
                    text = chargingStatus,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Text(
                    text = stringResource(R.string.connect_cable_hint),
                    fontSize = 12.sp,
                    color = Color(0XFF9EB0CB)
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(88.dp)
                        .height(24.dp)
                        .clip(shape = RoundedCornerShape(size = 12.dp))
                        .background(Color(0xFF123344)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.status_idle),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF45D6B0)
                    )
                }
            }
        }
    }
}
