
package com.example.ev_dashboard.components.battery

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ev_dashboard.ui.theme.CurrentSpeedTextCLR
import com.example.ev_dashboard.ui.theme.DarkMidnightBlue

@Composable
fun CurrentChargingStatus(
    modifier: Modifier = Modifier,
    chargingStatus: String = "Not connected",
    isConnected: Boolean = false,
) {
    val hintText = if (isConnected) {
        "Charging cable connected"
    } else {
        "Connect cable to begin charging"
    }
    val badgeText = if (isConnected) {
        "CONNECTED"
    } else {
        "IDLE"
    }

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
                    text = "CHARGING STATUS",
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
                    text = hintText,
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
                        .widthIn(min = 88.dp)
                        .height(24.dp)
                        .clip(shape = RoundedCornerShape(size = 12.dp))
                        .background(Color(0xFF123344))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF45D6B0)
                    )
                }
            }
        }
    }
}
