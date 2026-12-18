
package com.example.ev_dashboard.components.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import com.example.ev_dashboard.ui.theme.CardSurfaceBlue
import com.example.ev_dashboard.ui.theme.CardTitleText
import com.example.ev_dashboard.ui.theme.HealthyBadgeBackground
import com.example.ev_dashboard.ui.theme.HealthyBadgeText
import com.example.ev_dashboard.ui.theme.WarningBadgeBackground
import com.example.ev_dashboard.ui.theme.WarningTextRed

@Composable
fun VehicleHealthCard(
    modifier: Modifier = Modifier,
    healthStatus: String = "ALL NORMAL",
    isDoorsLocked: Boolean = true,
    isTyresOk: Boolean = true,
) {
    val isAllNormal = isDoorsLocked && isTyresOk && healthStatus.equals("ALL NORMAL", ignoreCase = true)
    val badgeBackground = if (isAllNormal) HealthyBadgeBackground else WarningBadgeBackground
    val badgeTextColor = if (isAllNormal) HealthyBadgeText else WarningTextRed
    val doorsText = if (isDoorsLocked) "Doors locked" else "Doors unlocked"
    val tyresText = if (isTyresOk) "Tyres OK" else "Check tyres"

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CardSurfaceBlue)
            .padding(
                horizontal = 20.dp,
                vertical = 12.dp
            ),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {

        Text(
            text = "VEHICLE HEALTH",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = CardTitleText
        )

        Box(
            modifier = Modifier
                .widthIn(min = 112.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(50.dp))
                .background(badgeBackground)
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {

            Text(
                text = healthStatus,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = badgeTextColor
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {

            Text(
                text = doorsText,
                fontSize = 13.sp,
                color = if (isDoorsLocked) Color.White else WarningTextRed
            )

            Text(
                text = tyresText,
                fontSize = 13.sp,
                color = if (isTyresOk) Color.White else WarningTextRed
            )
        }
    }
}
