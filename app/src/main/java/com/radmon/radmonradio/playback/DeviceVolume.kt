package com.radmon.radmonradio.playback

import androidx.media3.common.Player

/** True when the device media stream is silent, either explicitly muted or turned all the way down. */
val Player.isDeviceSilent: Boolean
    get() = isDeviceMuted || deviceVolume <= deviceInfo.minVolume

/**
 * Mutes or unmutes the device media stream (the same volume the hardware keys control).
 * Unmuting while the volume is all the way down also raises it a little, otherwise nothing
 * would be audible.
 */
fun Player.toggleDeviceMute() {
    if (!isDeviceSilent) {
        setDeviceMuted(true, 0)
        return
    }
    setDeviceMuted(false, 0)
    val min = deviceInfo.minVolume
    val max = deviceInfo.maxVolume
    if (deviceVolume <= min && max > min) {
        setDeviceVolume(min + ((max - min) / 4).coerceAtLeast(1), 0)
    }
}
