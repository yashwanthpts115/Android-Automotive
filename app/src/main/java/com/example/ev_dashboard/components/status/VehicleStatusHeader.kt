package com.example.ev_dashboard.components.status

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.ev_dashboard.components.TopComponent

@Composable
fun VehicleStatusHeader(
    modifier: Modifier,
    title: String = "Vehicle status",
    subtitle: String = "Safety and vehicle condition",
) {
    TopComponent(
        topComponentTitle = title,
        topComponentSubTitle = subtitle,
        modifier = modifier
    )
}
