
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
fun TripCard(
    modifier: Modifier = Modifier,
    distance: String = "24.5",
    elapsedTime: String = "42 min elapsed"
) {

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF18263D))
            .padding(
                horizontal = 20.dp,
                vertical = 12.dp
            ),
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = stringResource(R.string.trip_today_title),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFB8C5D9)
        )

        Row(
            modifier = Modifier.padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Text(
                text = distance,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Spacer(
                modifier = Modifier.width(14.dp)
            )

            Text(
                text = stringResource(R.string.unit_km),
                fontSize = 16.sp,
                color = Color(0xFF9EADC4)
            )
        }
        Text(
            text = elapsedTime,
            modifier = Modifier.padding(top = 5.dp),
            fontSize = 14.sp,
            color = Color(0xFF9EADC4)
        )
    }
}
