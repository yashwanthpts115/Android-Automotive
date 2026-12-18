
package com.example.ev_dashboard.components.battery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ev_dashboard.ui.theme.BatteryAccentGreen
import com.example.ev_dashboard.ui.theme.CurrentSpeedTextCLR
import com.example.ev_dashboard.ui.theme.DarkMidnightBlue
import com.example.ev_dashboard.ui.theme.ProgressTrackColor
import com.example.ev_dashboard.ui.theme.RockBlue
import com.example.ev_dashboard.ui.theme.StepperButtonDisabledBg
import com.example.ev_dashboard.ui.theme.StepperButtonDisabledText
import com.example.ev_dashboard.ui.theme.StepperButtonEnabledBg
import com.example.ev_dashboard.ui.theme.lightTextColor

private const val MIN_CHARGING_LIMIT = 50
private const val MAX_CHARGING_LIMIT = 100
private const val CHARGING_LIMIT_STEP = 5

@Composable
fun ChargingLimitCard(
    modifier: Modifier = Modifier,
    batteryLevel: Int = 80,
    onLimitChange: (Int) -> Unit = {},
) {
    val clampedLevel = batteryLevel.coerceIn(MIN_CHARGING_LIMIT, MAX_CHARGING_LIMIT)
    val progress = clampedLevel / 100f
    val canDecrease = clampedLevel > MIN_CHARGING_LIMIT
    val canIncrease = clampedLevel < MAX_CHARGING_LIMIT
    val decreaseDesc = "Decrease charging limit"
    val increaseDesc = "Increase charging limit"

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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "CHARGING LIMIT",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = CurrentSpeedTextCLR
                )

                Text(
                    text = "$clampedLevel%",
                    fontSize = 29.sp,
                    fontWeight = FontWeight.Bold,
                    color = BatteryAccentGreen
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChargingLimitStepperButton(
                    symbol = "-",
                    enabled = canDecrease,
                    contentDesc = decreaseDesc,
                    onClick = {
                        onLimitChange((clampedLevel - CHARGING_LIMIT_STEP).coerceIn(MIN_CHARGING_LIMIT, MAX_CHARGING_LIMIT))
                    },
                )
                ChargingLimitStepperButton(
                    symbol = "+",
                    enabled = canIncrease,
                    contentDesc = increaseDesc,
                    onClick = {
                        onLimitChange((clampedLevel + CHARGING_LIMIT_STEP).coerceIn(MIN_CHARGING_LIMIT, MAX_CHARGING_LIMIT))
                    },
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(ProgressTrackColor)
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
            text = "Recommended for daily charging",
            fontSize = 11.sp,
            color = lightTextColor
        )
    }
}

@Composable
private fun ChargingLimitStepperButton(
    symbol: String,
    enabled: Boolean,
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (enabled) StepperButtonEnabledBg else StepperButtonDisabledBg)
            .semantics { contentDescription = contentDesc }
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = if (enabled) RockBlue else StepperButtonDisabledText
        )
    }
}
