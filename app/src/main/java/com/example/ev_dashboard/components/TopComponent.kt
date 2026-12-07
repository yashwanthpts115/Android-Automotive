package com.example.ev_dashboard.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ev_dashboard.ui.theme.BackgroundBlue

@Composable
fun TopComponent(
    modifier: Modifier,
    topComponentTitle : String,
    topComponentSubTitle : String
) {
        Box(
            modifier = modifier
                .background(BackgroundBlue)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                Text(
                    text = topComponentTitle,
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    letterSpacing = 0.sp,
                    color = Color.White
                )
                Text(
                    text = topComponentSubTitle,
                    fontSize = 12.sp,
                    color = Color(0xFF9EB0CB)
                )
            }
        }
    }
