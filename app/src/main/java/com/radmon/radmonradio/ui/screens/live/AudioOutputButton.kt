package com.radmon.radmonradio.ui.screens.live

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.mediarouter.app.SystemOutputSwitcherDialogController

internal enum class AudioOutput { PHONE, BLUETOOTH, WIRED }

// where audio is going now, updated as headphones and speakers connect or disconnect
@Composable
internal fun rememberAudioOutput(): AudioOutput {
    val context = LocalContext.current
    val audioManager = remember(context) { context.getSystemService(AudioManager::class.java) }
    var output by remember { mutableStateOf(currentOutput(audioManager)) }

    DisposableEffect(audioManager) {
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
                output = currentOutput(audioManager)
            }
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
                output = currentOutput(audioManager)
            }
        }
        audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        onDispose { audioManager.unregisterAudioDeviceCallback(callback) }
    }
    return output
}

@Composable
internal fun AudioOutputButton() {
    val context = LocalContext.current
    val output = rememberAudioOutput()
    val external = output != AudioOutput.PHONE
    IconButton(onClick = { showOutputPicker(context) }, modifier = Modifier.size(48.dp)) {
        Icon(
            imageVector = when (output) {
                AudioOutput.BLUETOOTH -> Icons.Default.BluetoothAudio
                AudioOutput.WIRED -> Icons.Default.Headphones
                AudioOutput.PHONE -> Icons.Default.Speaker
            },
            contentDescription = when (output) {
                AudioOutput.BLUETOOTH -> "Playing on Bluetooth. Choose audio output"
                AudioOutput.WIRED -> "Playing on headphones. Choose audio output"
                AudioOutput.PHONE -> "Choose audio output"
            },
            tint = if (external) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(28.dp)
        )
    }
}

// the system "Play radio on" picker; older phones without one get Bluetooth settings instead
private fun showOutputPicker(context: Context) {
    if (SystemOutputSwitcherDialogController.showDialog(context)) return
    try {
        context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
    } catch (_: ActivityNotFoundException) {
    }
}

private val bluetoothTypes = buildSet {
    add(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
    add(AudioDeviceInfo.TYPE_HEARING_AID)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add(AudioDeviceInfo.TYPE_BLE_HEADSET)
        add(AudioDeviceInfo.TYPE_BLE_SPEAKER)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(AudioDeviceInfo.TYPE_BLE_BROADCAST)
}

private val wiredTypes = setOf(
    AudioDeviceInfo.TYPE_WIRED_HEADSET,
    AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
    AudioDeviceInfo.TYPE_USB_HEADSET,
)

private fun currentOutput(audioManager: AudioManager): AudioOutput {
    val types = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        // exactly where media audio is routed right now
        val media = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()
        audioManager.getAudioDevicesForAttributes(media).map { it.type }
    } else {
        // older phones: media follows a connected headset or speaker
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).map { it.type }
    }
    return when {
        types.any { it in bluetoothTypes } -> AudioOutput.BLUETOOTH
        types.any { it in wiredTypes } -> AudioOutput.WIRED
        else -> AudioOutput.PHONE
    }
}
