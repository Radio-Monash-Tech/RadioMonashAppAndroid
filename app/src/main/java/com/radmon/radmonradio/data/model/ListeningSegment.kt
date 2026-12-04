package com.radmon.radmonradio.data.model

/**
 * A stretch of listening during one show; segments sharing a session id are one listen.
 * Mirrors iOS's ListeningSegment. Times are epoch milliseconds.
 */
data class ListeningSegment(
    val id: String,
    val sessionId: String,
    val start: Long,
    val end: Long,
    val showName: String?,
    val seriesId: String?
) {
    val durationMs: Long get() = (end - start).coerceAtLeast(0)

    /** Milliseconds of this segment inside [from, to). */
    fun overlap(from: Long, to: Long): Long = (minOf(end, to) - maxOf(start, from)).coerceAtLeast(0)
}
