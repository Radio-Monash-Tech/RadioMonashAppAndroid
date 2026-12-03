package com.radmon.radmonradio.playback

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The sleep timer's end time, shared by the whole app process.
 * The Live page sets and shows it; PlaybackService waits for it and pauses the stream,
 * so the timer keeps running when the Live page is closed or the app is in the background.
 */
object SleepTimer {
    private val _endsAtMillis = MutableStateFlow<Long?>(null)

    /** When playback will stop, as epoch milliseconds, or null when no timer is set. */
    val endsAtMillis: StateFlow<Long?> = _endsAtMillis.asStateFlow()

    fun start(minutes: Int) {
        _endsAtMillis.value = System.currentTimeMillis() + minutes * 60_000L
    }

    fun cancel() {
        _endsAtMillis.value = null
    }
}
