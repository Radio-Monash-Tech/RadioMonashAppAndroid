package com.radmon.radmonradio.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * Wraps a play action: with no internet it shows a prompt instead of trying the stream.
 * iOS shows the system's "Turn Off Airplane Mode or Use Wi-Fi to Access Data" alert here; Android has
 * no such system alert, so the app shows its own with the same choices (Settings or OK).
 */
@Composable
fun rememberPlayWhenOnline(play: () -> Unit): () -> Unit {
    val context = LocalContext.current
    var prompt by remember { mutableStateOf<OfflinePrompt?>(null) }

    prompt?.let { shown ->
        AlertDialog(
            onDismissRequest = { prompt = null },
            title = { Text(shown.title) },
            text = { Text("Radio Monash needs an internet connection to play the live stream.") },
            confirmButton = {
                TextButton(onClick = { prompt = null }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = {
                    prompt = null
                    openConnectionSettings(context)
                }) { Text("Settings") }
            }
        )
    }

    return {
        if (isOnline(context)) {
            play()
        } else {
            prompt = if (isAirplaneModeOn(context)) OfflinePrompt.AIRPLANE_MODE else OfflinePrompt.NO_CONNECTION
        }
    }
}

private enum class OfflinePrompt(val title: String) {
    AIRPLANE_MODE("Turn Off Airplane Mode or Use Wi-Fi to Access Data"),
    NO_CONNECTION("Connect to Wi-Fi or Mobile Data to Play")
}

/** True when the phone has a network that can reach the internet. */
private fun isOnline(context: Context): Boolean {
    val cm = context.getSystemService(ConnectivityManager::class.java) ?: return true
    val capabilities = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

private fun isAirplaneModeOn(context: Context): Boolean =
    Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0

/** Android's internet panel (Wi-Fi, mobile data, airplane mode) where available, else the network settings. */
private fun openConnectionSettings(context: Context) {
    val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        Settings.Panel.ACTION_INTERNET_CONNECTIVITY
    } else {
        Settings.ACTION_WIRELESS_SETTINGS
    }
    try {
        context.startActivity(Intent(action))
    } catch (_: ActivityNotFoundException) {
        context.startActivity(Intent(Settings.ACTION_SETTINGS))
    }
}
