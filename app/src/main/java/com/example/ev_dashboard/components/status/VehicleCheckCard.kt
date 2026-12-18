package com.example.ev_dashboard.components.status

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ev_dashboard.ui.theme.CurrentSpeedTextCLR
import com.example.ev_dashboard.ui.theme.DarkMidnightBlue
import com.example.ev_dashboard.ui.theme.DriveDText
import com.example.ev_dashboard.ui.theme.StatusHealthyBadgeBg
import com.example.ev_dashboard.ui.theme.WarningBadgeBackground
import com.example.ev_dashboard.ui.theme.WarningTextRed

data class VehicleCheckItem(
    val label: String,
    val status: String,
    val statusColor: Color = DriveDText,
    val isWarning: Boolean = false,
)

@Composable
fun VehicleCheckCard(
    modifier: Modifier = Modifier,
    systemStatusText: String? = null,
    items: List<VehicleCheckItem> = listOf(
        VehicleCheckItem("Doors & windows", "Closed"),
        VehicleCheckItem("Exterior lights", "Auto"),
        VehicleCheckItem("Seat belts", "Fastened"),
        VehicleCheckItem("Brake system", "Normal"),
    ),
) {
    val hasWarnings = items.any { it.isWarning || it.statusColor != DriveDText }
    val resolvedStatusText = systemStatusText ?: if (hasWarnings) {
        "ATTENTION REQUIRED"
    } else {
        "ALL SYSTEMS OK"
    }
    val pillTextColor = if (hasWarnings) WarningTextRed else DriveDText
    val pillBackgroundColor = if (hasWarnings) WarningBadgeBackground else StatusHealthyBadgeBg

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(DarkMidnightBlue)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Column {
            Text(
                text = "VEHICLE CHECK",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = CurrentSpeedTextCLR
            )

            Spacer(modifier = Modifier.height(7.dp))

            StatusButton(
                modifier = Modifier,
                text = resolvedStatusText,
                textColor = pillTextColor,
                backgroundColor = pillBackgroundColor,
            )
        }

        Spacer(modifier = Modifier.height(15.dp))

        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            items.forEach { item ->
                VehicleStatusRow(
                    modifier = Modifier,
                    label = item.label,
                    status = item.status,
                    statusColor = item.statusColor,
                    showDivider = true
                )
            }
        }
    }
}
