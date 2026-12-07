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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ev_dashboard.R
import com.example.ev_dashboard.ui.theme.CurrentSpeedTextCLR
import com.example.ev_dashboard.ui.theme.DarkMidnightBlue
import com.example.ev_dashboard.ui.theme.DriveDText

data class VehicleCheckItem(
    val label: String,
    val status: String,
    val statusColor: Color = DriveDText,
)

@Composable
fun VehicleCheckCard(
    modifier: Modifier,
    systemStatusText: String = "ALL SYSTEMS OK",
    items: List<VehicleCheckItem> = listOf(
        VehicleCheckItem("Doors & windows", "Closed"),
        VehicleCheckItem("Exterior lights", "Auto"),
        VehicleCheckItem("Seat belts", "Fastened"),
        VehicleCheckItem("Brake system", "Normal"),
    )
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(DarkMidnightBlue)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Column {
            Text(
                text = stringResource(R.string.vehicle_check_title),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = CurrentSpeedTextCLR
            )

            Spacer(modifier = Modifier.height(7.dp))

            StatusButton(
                modifier = Modifier,
                text = systemStatusText
            )
        }

        Spacer(modifier = Modifier.height(15.dp))

        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            items.forEach { (label, status, statusColor) ->
                VehicleStatusRow(
                    modifier = Modifier,
                    label = label,
                    status = status,
                    statusColor = statusColor,
                    showDivider = true
                )
            }
        }
    }
}
