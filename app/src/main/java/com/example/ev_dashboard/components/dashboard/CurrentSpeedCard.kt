package com.example.ev_dashboard.components.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ev_dashboard.ui.theme.*

@Composable
fun CurrentSpeedCard(
    modifier: Modifier = Modifier,
    speed: Any = 68,
    title : String,
    unit : String,
    buttonTitle : String,
    arcColor: Color,
    onButtonClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(CurrentSpeedBG)
    ) {
            Text(
                text = title,
                modifier = Modifier.padding(start = 18.dp, top = 10.dp),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = CurrentSpeedTextCLR
            )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                val strokeWidth = 12.58.dp.toPx()
                val inset = strokeWidth * 0.8f

                val availableWidth = size.width - inset * 2
                val availableHeight = size.height - inset * 2

                val ovalRatio = 213.7125f / 167.1861f

                val ovalWidth = minOf(
                    availableWidth,
                    availableHeight * ovalRatio
                )

                val ovalHeight = ovalWidth / ovalRatio

                val ovalSize = Size(
                    width = ovalWidth,
                    height = ovalHeight
                )

                val ovalTopLeft = Offset(
                    x = (size.width - ovalWidth) / 2,
                    y = (size.height - ovalHeight) / 2
                )
                drawOval(
                    color = curveBackground.copy(alpha = 0.45f),
                    topLeft = ovalTopLeft,
                    size = ovalSize,
                    style = Stroke(
                        width = strokeWidth,
                        cap = StrokeCap.Round
                    )
                )
                val arcAngles = listOf(
                    -103f,
                    -13f,
                    77f,
                    167f
                )

                arcAngles.forEach { angle ->
                    drawArc(
                        color = arcColor,
                        startAngle = angle,
                        sweepAngle = 26f,
                        useCenter = false,
                        topLeft = ovalTopLeft,
                        size = ovalSize,
                        style = Stroke(
                            width = strokeWidth,
                            cap = StrokeCap.Round
                        )
                    )
                }
            }


            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {

                Text(
                    text = speed.toString(),
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight.Bold,
                    fontSize = 58.sp,
                    lineHeight = 54.sp,
                    letterSpacing = 0.sp,
                    textAlign = TextAlign.Center,
                    color = Color.White
                )
                Text(
                    text = unit,
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight.Normal,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                    letterSpacing = 0.sp,
                    textAlign = TextAlign.Center,
                    color = Color(0xFF91A6BF)
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(
                    top = 3.dp,
                    bottom = 3.dp
                )
                .widthIn(min = 110.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(DriveD)
                .padding(horizontal = 12.dp)
                .let {
                    if (onButtonClick != null) {
                        it.clickable(onClick = onButtonClick)
                    } else it
                },
            contentAlignment = Alignment.Center
        ) {

            Text(
                text = buttonTitle,
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 18.sp,
                letterSpacing = 0.sp,
                textAlign = TextAlign.Center,
                color = DriveDText
            )
        }
    }
}
