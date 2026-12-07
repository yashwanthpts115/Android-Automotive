package com.example.ev_dashboard.components.trip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.ev_dashboard.ui.theme.RockBlue

@Composable
fun RecentTripItem(
    modifier: Modifier,
    dayAndLocation: String,
    distance: String
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = dayAndLocation,
            fontSize = 14.sp,
            color = Color.White
        )

        Text(
            text = distance,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = RockBlue
        )
    }
}
