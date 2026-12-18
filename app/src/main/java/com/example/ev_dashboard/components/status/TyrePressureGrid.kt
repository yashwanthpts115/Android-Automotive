package com.example.ev_dashboard.components.status

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun TyrePressureGrid(
    modifier: Modifier = Modifier,
    frontLeft: TyrePressureData = TyrePressureData("Front left", "--"),
    frontRight: TyrePressureData = TyrePressureData("Front right", "--"),
    rearLeft: TyrePressureData = TyrePressureData("Rear left", "--"),
    rearRight: TyrePressureData = TyrePressureData("Rear right", "--")
) {
    Column(
        modifier = modifier
            .width(476.dp)
            .height(257.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TyrePressureItemBox(
                position = frontLeft.position,
                pressure = frontLeft.pressure,
                isCriticalLow = frontLeft.isCriticalLow,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            TyrePressureItemBox(
                position = frontRight.position,
                pressure = frontRight.pressure,
                isCriticalLow = frontRight.isCriticalLow,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }

        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TyrePressureItemBox(
                position = rearLeft.position,
                pressure = rearLeft.pressure,
                isCriticalLow = rearLeft.isCriticalLow,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            TyrePressureItemBox(
                position = rearRight.position,
                pressure = rearRight.pressure,
                isCriticalLow = rearRight.isCriticalLow,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}
