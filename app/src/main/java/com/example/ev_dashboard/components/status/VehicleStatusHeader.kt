package com.example.ev_dashboard.components.status

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.ev_dashboard.R
import com.example.ev_dashboard.components.TopComponent

@Composable
fun VehicleStatusHeader(
    modifier: Modifier,
    title: String = stringResource(R.string.status_header_title),
    subtitle: String = stringResource(R.string.status_header_subtitle),
) {
    TopComponent(
        topComponentTitle = title,
        topComponentSubTitle = subtitle,
        modifier = modifier
    )
}
