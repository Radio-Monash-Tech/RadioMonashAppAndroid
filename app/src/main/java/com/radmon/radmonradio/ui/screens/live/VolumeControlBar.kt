@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package com.radmon.radmonradio.ui.screens.live

import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.media3.common.DeviceInfo
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import com.radmon.radmonradio.R
import com.radmon.radmonradio.playback.isDeviceSilent
import com.radmon.radmonradio.playback.toggleDeviceMute

/** Sync with device volume controller*/
@Composable
internal fun VolumeControl(mediaController: MediaController?) {
    var volume by remember { mutableFloatStateOf(1f) }
    var isMuted by remember { mutableStateOf(false) }

    var dragPosition by remember { mutableStateOf<Float?>(null) }
    DisposableEffect(mediaController) {
        if (mediaController == null) return@DisposableEffect onDispose {}
        fun sync() {
            val info = mediaController.deviceInfo
            val range = info.maxVolume - info.minVolume
            volume = if (range > 0) {
                ((mediaController.deviceVolume - info.minVolume).toFloat() / range).coerceIn(0f, 1f)
            } else {
                1f
            }
            isMuted = mediaController.isDeviceSilent
        }
        val listener = object : Player.Listener {
            override fun onDeviceVolumeChanged(volume: Int, muted: Boolean) = sync()
            override fun onDeviceInfoChanged(deviceInfo: DeviceInfo) = sync()
        }
        mediaController.addListener(listener)
        sync()
        onDispose {
            mediaController.removeListener(listener)
        }
    }
    val primary = MaterialTheme.colorScheme.onBackground
    val colorScheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val sliderColors = SliderDefaults.colors(
        thumbColor = colorScheme.primary,
        activeTrackColor = colorScheme.primary,
        inactiveTrackColor = colorScheme.secondaryContainer
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        IconButton(
            onClick = { mediaController?.toggleDeviceMute() },
            modifier = Modifier
                .size(48.dp)
                .background(
                    color = primary.copy(alpha = 0.1f),
                    shape = CircleShape
                )
        ) {
            Icon(
                imageVector = if (isMuted) {
                    Icons.AutoMirrored.Filled.VolumeOff
                } else {
                    Icons.AutoMirrored.Filled.VolumeUp
                },
                contentDescription = if (isMuted) stringResource(id = R.string.cd_unmute) else stringResource(id = R.string.cd_mute),
                tint = primary
            )
        }
        Slider(
            value = dragPosition ?: if (isMuted) 0f else volume,
            onValueChange = { position ->
                dragPosition = position
                mediaController?.let { controller ->
                    val info = controller.deviceInfo
                    val target = info.minVolume +
                        Math.round(position * (info.maxVolume - info.minVolume))
                    if (controller.isDeviceMuted && target > info.minVolume) {
                        controller.setDeviceMuted(false, 0)
                    }
                    controller.setDeviceVolume(target, 0)
                }
            },
            onValueChangeFinished = { dragPosition = null },
            valueRange = 0f..1f,
            modifier = Modifier.weight(1f),
            interactionSource = interactionSource,
            colors = sliderColors,
            // a thin upright bar, with a gap either side of it
            thumb = {
                SliderDefaults.Thumb(
                    interactionSource = interactionSource,
                    colors = sliderColors,
                    thumbSize = DpSize(4.dp, 28.dp)
                )
            },
            track = { sliderState ->
                SliderDefaults.Track(
                    sliderState = sliderState,
                    modifier = Modifier.height(12.dp),
                    colors = sliderColors,
                    thumbTrackGapSize = 4.dp,
                    trackInsideCornerSize = 2.dp,
                    drawStopIndicator = null
                )
            }
        )
    }
}
