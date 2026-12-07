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
    modifier: Modifier ,
    frontLeft: TyrePressureData = TyrePressureData("Front left", "35 PSI"),
    frontRight: TyrePressureData = TyrePressureData("Front right", "35 PSI"),
    rearLeft: TyrePressureData = TyrePressureData("Rear left", "34 PSI"),
    rearRight: TyrePressureData = TyrePressureData("Rear right", "35 PSI")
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
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()

            )
            TyrePressureItemBox(
                position = frontRight.position,
                pressure = frontRight.pressure,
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
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            TyrePressureItemBox(
                position = rearRight.position,
                pressure = rearRight.pressure,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}
