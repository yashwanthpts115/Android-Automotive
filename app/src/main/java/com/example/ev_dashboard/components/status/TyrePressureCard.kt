package com.example.ev_dashboard.components.status

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ev_dashboard.R
import com.example.ev_dashboard.ui.theme.CurrentSpeedTextCLR
import com.example.ev_dashboard.ui.theme.DarkMidnightBlue

data class TyrePressureData(
    val position: String,
    val pressure: String,
)

@Composable
fun TyrePressureCard(
    modifier: Modifier,
    frontLeft: TyrePressureData = TyrePressureData("Front left", "35 PSI"),
    frontRight: TyrePressureData = TyrePressureData("Front right", "35 PSI"),
    rearLeft: TyrePressureData = TyrePressureData("Rear left", "34 PSI"),
    rearRight: TyrePressureData = TyrePressureData("Rear right", "35 PSI")
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(DarkMidnightBlue)
            .padding(horizontal = 22.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.tyre_pressure_title),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = CurrentSpeedTextCLR
        )

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            TyrePressureGrid(
                modifier = Modifier,
                frontLeft = frontLeft,
                frontRight = frontRight,
                rearLeft = rearLeft,
                rearRight = rearRight
            )
        }
    }
}

