package com.example.ev_dashboard.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.ev_dashboard.ui.theme.BackgroundBlue
import com.example.ev_dashboard.ui.theme.RockBlue
import java.util.Date

@Composable
fun TopBarComponent(
    modifier: Modifier = Modifier,
    statusText: String = "10:30 • LTE • 24°C",
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(BackgroundBlue)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(RockBlue)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "VOLT / EV",
                color = RockBlue,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = statusText,
                color = Color(0xFFA6B5CC),
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun rememberLiveTopBarStatus(outsideTemperatureText: String): String {
    val context = LocalContext.current
    val currentTime = rememberSystemTimeText(context)
    val networkStatus = rememberNetworkStatusText(context)
    return "$currentTime • $networkStatus • $outsideTemperatureText"
}

@Composable
private fun rememberSystemTimeText(context: Context): String {
    var timeText by remember(context) { mutableStateOf(formatCurrentTime(context)) }

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                timeText = formatCurrentTime(context)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
                // Already unregistered
            }
        }
    }

    return timeText
}

@Composable
private fun rememberNetworkStatusText(context: Context): String {
    val connectivityManager = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }

    var networkLabel by remember(context) {
        mutableStateOf(resolveNetworkLabel(connectivityManager))
    }

    DisposableEffect(connectivityManager) {
        if (connectivityManager == null) {
            return@DisposableEffect onDispose {}
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                networkLabel = resolveNetworkLabel(connectivityManager)
            }

            override fun onLost(network: Network) {
                networkLabel = resolveNetworkLabel(connectivityManager)
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                networkLabel = resolveLabelFromCapabilities(networkCapabilities)
            }
        }

        val registered = try {
            connectivityManager.registerDefaultNetworkCallback(callback)
            true
        } catch (_: SecurityException) {
            false
        } catch (_: RuntimeException) {
            false
        }

        onDispose {
            if (registered) {
                try {
                    connectivityManager.unregisterNetworkCallback(callback)
                } catch (_: RuntimeException) {
                    // Already unregistered or unavailable
                }
            }
        }
    }

    return networkLabel
}

private fun formatCurrentTime(context: Context): String {
    return DateFormat.getTimeFormat(context).format(Date())
}

private fun resolveNetworkLabel(connectivityManager: ConnectivityManager?): String {
    if (connectivityManager == null) return "Offline"
    return try {
        val activeNetwork = connectivityManager.activeNetwork ?: return "Offline"
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork) ?: return "Offline"
        resolveLabelFromCapabilities(capabilities)
    } catch (_: SecurityException) {
        "Offline"
    }
}

private fun resolveLabelFromCapabilities(capabilities: NetworkCapabilities): String {
    return when {
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "LTE"
        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ETH"
        else -> "Offline"
    }
}
