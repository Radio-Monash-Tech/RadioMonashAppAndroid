package com.radmon.radmonradio.playback

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * What the stream connection is doing, beyond the player's own playing / buffering state;
 * mirrors iOS's StreamState. PlaybackService sets it, the Live page and mini player read it.
 * Failures are never shown as messages: the badge reads OFFLINE and the play button is back to play.
 */
object StreamStatus {
    private val _isReconnecting = MutableStateFlow(false)
    private val _hasFailed = MutableStateFlow(false)

    /** Waiting to reconnect after a playing stream dropped: shown like connecting. */
    val isReconnecting: StateFlow<Boolean> = _isReconnecting.asStateFlow()

    /** The stream couldn't be reached, or every reconnect failed; cleared on the next play. */
    val hasFailed: StateFlow<Boolean> = _hasFailed.asStateFlow()

    internal fun reconnecting() {
        _hasFailed.value = false
        _isReconnecting.value = true
    }

    internal fun failed() {
        _isReconnecting.value = false
        _hasFailed.value = true
    }

    internal fun clear() {
        _isReconnecting.value = false
        _hasFailed.value = false
    }
}
