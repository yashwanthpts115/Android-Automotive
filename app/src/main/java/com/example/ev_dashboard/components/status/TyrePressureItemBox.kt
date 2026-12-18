package com.example.ev_dashboard.components.status

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import com.example.ev_dashboard.ui.theme.CriticalWarningRed
import com.example.ev_dashboard.ui.theme.MutedLabelText
import com.example.ev_dashboard.ui.theme.TyreBoxBackground

@Composable
fun TyrePressureItemBox(
    position: String,
    pressure: String,
    modifier: Modifier = Modifier,
    isCriticalLow: Boolean = false
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(TyreBoxBackground)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = position,
                fontSize = 13.sp,
                color = MutedLabelText
            )
            Text(
                text = pressure,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = if (isCriticalLow) CriticalWarningRed else Color.White
            )
        }
    }
}
