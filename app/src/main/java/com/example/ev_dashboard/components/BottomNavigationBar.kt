package com.example.ev_dashboard.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ev_dashboard.navigation.Screen
import com.example.ev_dashboard.navigation.bottomNavScreens
import com.example.ev_dashboard.ui.theme.BackgroundBlue
import com.example.ev_dashboard.ui.theme.BottomBarThinColor
import com.example.ev_dashboard.ui.theme.RockBlue

@Composable
fun BottomNavigationBar(
    selectedRoute: String,
    onItemSelected: (Screen) -> Unit,
    modifier: Modifier = Modifier,
    items: List<Screen> = bottomNavScreens
) {
    val selectedTabIndex = items.indexOfFirst { screen ->
        screen.route == selectedRoute
    }.let { if (it == -1) 0 else it }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .background(BackgroundBlue)
    ) {
        HorizontalDivider(
            thickness = 2.dp,
            color = BottomBarThinColor
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(BackgroundBlue)
        ) {
            val totalWidth = maxWidth
            val tabWidth = totalWidth / items.size.coerceAtLeast(1)

            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedTabIndex,
                animationSpec = spring(
                    stiffness = Spring.StiffnessMediumLow,
                    dampingRatio = Spring.DampingRatioNoBouncy
                ),
                label = "indicatorOffset"
            )

            // Top 3.dp RockBlue indicator line sliding smoothly to the selected tab
            Box(
                modifier = Modifier
                    .offset { IntOffset(x = indicatorOffset.roundToPx(), y = 0) }
                    .width(tabWidth)
                    .height(3.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .width(67.dp)
                        .height(3.dp)
                        .background(RockBlue)
                )
            }

            // Navigation Tabs
            Row(
                modifier = Modifier.fillMaxSize()
            ) {
                items.forEach { screen ->
                    val isSelected = screen.route == selectedRoute

                    NavigationItem(
                        title = screen.title,
                        isSelected = isSelected,
                        onClick = {
                            onItemSelected(screen)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
