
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ev_dashboard.R

@Composable
fun VehicleHealthCard(
    modifier: Modifier = Modifier
) {

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF18263D))
            .padding(
                horizontal = 20.dp,
                vertical = 12.dp
            ),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {

        Text(
            text = stringResource(R.string.vehicle_health_title),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFB8C5D9)
        )

        Box(
            modifier = Modifier
                .width(112.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(50.dp))
                .background(Color(0xFF204743)),
            contentAlignment = Alignment.Center
        ) {

            Text(
                text = stringResource(R.string.status_all_normal),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF65DDB7)
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {

            Text(
                text = stringResource(R.string.status_doors_locked),
                fontSize = 13.sp,
                color = Color.White
            )

            Text(
                text = stringResource(R.string.status_tyres_ok),
                fontSize = 13.sp,
                color = Color.White
            )
        }
    }
}
