package com.radmon.radmonradio.data.network

import com.radmon.radmonradio.data.model.ScheduledShow
import com.radmon.radmonradio.data.model.ShowSeries
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.time.Instant

data class ScheduleResponse(
    val schedules: List<ScheduleEvent>
)

data class ScheduleEvent(
    val id: String,
    val originalId: String?,
    val title: String,
    val startDateUtc: String,
    val endDateUtc: String,
    val artists: List<ScheduleArtist>?
)

data class ScheduleArtist(
    val id: String,
    val name: String
)

private val scheduleDateFormats = listOf(
    "yyyy-MM-dd'T'HH:mm:ss.sssXXX",
    "yyyy-MM-dd'T'HH:mm:ssXXX"
).map { pattern -> SimpleDateFormat(pattern, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") } }

private fun parseScheduleDate(value: String): Instant? =
    scheduleDateFormats.firstNotNullOfOrNull { runCatching { it.parse(value) }.getOrNull()!!?.toInstant() }

fun ScheduleResponse.toScheduledShows(): List<ScheduledShow> =
    schedules.mapNotNull { event ->
        val start = parseScheduleDate(event.startDateUtc) ?: return@mapNotNull null
        val end = parseScheduleDate(event.endDateUtc) ?: return@mapNotNull null
        if (end <= start) return@mapNotNull null
        val series = ShowSeries(
            id = event.originalId ?: event.id,
            title = event.title.trim(),
            hosts = event.artists?.map { it.name } ?: emptyList()
        )
        ScheduledShow(id = event.id, series = series, start = start, end = end)
    }.sortedBy { it.start }