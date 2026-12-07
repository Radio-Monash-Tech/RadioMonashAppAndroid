package com.radmon.radmonradio.playback

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object StreamStatus {
    private val _isReconnecting = MutableStateFlow(false)
    private val _hasFailed = MutableStateFlow(false)
    private val _isActive = MutableStateFlow(false)

    /** Play is on: playing, connecting or reconnecting. The home screen widget's button shows pause for it. */
    val isActive: StateFlow<Boolean> = _isActive.asStateFlow()

    internal fun setActive(active: Boolean) {
        _isActive.value = active
    }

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
