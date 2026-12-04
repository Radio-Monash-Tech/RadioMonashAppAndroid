package com.radmon.radmonradio.playback

import com.radmon.radmonradio.data.model.ListeningSegment
import com.radmon.radmonradio.data.repository.ListeningStatsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Records how long the stream plays and which show was on, on the device only; a port of iOS's
 * ListeningTracker. Call [update] from the main thread whenever the playing state or the show changes.
 */
class ListeningTracker(
    private val repository: ListeningStatsRepository,
    private val scope: CoroutineScope
) {
    enum class State { PLAYING, CONNECTING, STOPPED }

    data class Show(val name: String, val seriesId: String?)

    // the stretch being recorded right now
    private var segment: ListeningSegment? = null
    private var sessionId: String? = null
    private var checkpointJob: Job? = null
    private var lastState = State.STOPPED
    private var lastShow: Show? = null

    fun update(state: State, show: Show?) {
        lastState = state
        lastShow = show
        when (state) {
            State.PLAYING -> {
                // same show as the open segment, so keep going
                val open = segment
                if (open != null && open.showName == show?.name && open.seriesId == show?.seriesId) return
                closeSegment()
                open(show)
            }
            // reconnecting carries on the same session
            State.CONNECTING -> closeSegment()
            State.STOPPED -> {
                closeSegment()
                sessionId = null
            }
        }
    }

    /** After the statistics are reset: forget the open stretch (already deleted) and start counting again. */
    fun onReset() {
        checkpointJob?.cancel()
        checkpointJob = null
        segment = null
        sessionId = null
        update(lastState, lastShow)
    }

    /** Saves the open stretch straight away, for when the service is shutting down. */
    suspend fun finish() {
        checkpointJob?.cancel()
        checkpointJob = null
        val open = segment ?: return
        segment = null
        save(open.copy(end = System.currentTimeMillis()))
    }

    // starts a new segment and saves it every 30 seconds, so a crash loses at most that much
    private fun open(show: Show?) {
        val id = sessionId ?: UUID.randomUUID().toString()
        sessionId = id
        val now = System.currentTimeMillis()
        val opened = ListeningSegment(
            id = UUID.randomUUID().toString(),
            sessionId = id,
            start = now,
            end = now,
            showName = show?.name,
            seriesId = show?.seriesId
        )
        segment = opened
        scope.launch { repository.upsert(opened) }
        checkpointJob = scope.launch {
            while (isActive) {
                delay(CHECKPOINT_MS)
                val current = segment ?: break
                val moved = current.copy(end = System.currentTimeMillis())
                segment = moved
                repository.upsert(moved)
            }
        }
    }

    // ends the open segment, dropping it if it was too short
    private fun closeSegment() {
        checkpointJob?.cancel()
        checkpointJob = null
        val open = segment ?: return
        segment = null
        val closed = open.copy(end = System.currentTimeMillis())
        scope.launch { save(closed) }
    }

    // quick play/pause blips aren't kept
    private suspend fun save(closed: ListeningSegment) {
        if (closed.durationMs < MINIMUM_SEGMENT_MS) repository.delete(closed.id) else repository.upsert(closed)
    }

    private companion object {
        const val CHECKPOINT_MS = 30_000L
        const val MINIMUM_SEGMENT_MS = 5_000L
    }
}
