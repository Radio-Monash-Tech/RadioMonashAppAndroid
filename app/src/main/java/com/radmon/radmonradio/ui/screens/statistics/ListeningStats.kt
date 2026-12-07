package com.radmon.radmonradio.ui.screens.statistics

import com.radmon.radmonradio.data.model.FavoriteTrack
import com.radmon.radmonradio.data.model.ListeningSegment
import com.radmon.radmonradio.util.MelbourneTime
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.abs

/** Week, month or year */
enum class StatsPeriod(val key: String, val label: String) {
    WEEK("week", "Week"), MONTH("month", "Month"), YEAR("year", "Year");

    companion object {
        fun fromKey(key: String?): StatsPeriod = entries.firstOrNull { it.key == key } ?: WEEK
    }
}

/** Everything the statistics screen shows for one period, on the Melbourne calendar*/
class ListeningStats(
    val period: StatsPeriod,
    allSegments: List<ListeningSegment>,
    allLikes: List<FavoriteTrack>,
    now: Instant = Instant.now()
) {
    /** One bar in the chart. */
    data class Bucket(val id: Int, val title: String, val axisLabel: String, val seconds: Double, val isFuture: Boolean)

    /** One row in Top shows. */
    data class ShowTotal(val id: String, val name: String, val seriesId: String?, val seconds: Double)

    /** One row in Most-liked artists. */
    data class ArtistLikes(val name: String, val count: Int)

    /** Compared with the previous period. */
    sealed interface Trend {
        data class More(val seconds: Double) : Trend
        data class Less(val seconds: Double) : Trend
        data object Same : Trend
        /** First listened during this period, so there's nothing to compare. */
        data class StartedListening(val at: Instant) : Trend
    }

    private val window = Window(period, now)

    /** "3–9 Nov", "November" or "2026". */
    val periodLabel: String = window.label
    val total: Double
    val trend: Trend?
    val buckets: List<Bucket>
    /** Today's bar, selected by default. */
    val currentBucket: Int
    val average: Double?
    val sessions: Int
    val averageSession: Double
    val longestStreak: Int
    val songsLiked: Int
    val topShows: List<ShowTotal>
    val topArtists: List<ArtistLikes>

    init {
        val segments = allSegments.filter { window.overlap(it) > 0 }
        val likes = allLikes.filter { it.likedAt >= window.startMs && it.likedAt < window.endMs }

        total = segments.sumOf { window.overlap(it) } / 1000.0
        trend = trend(total, allSegments)

        buckets = window.bars(segments)
        currentBucket = buckets.indexOfLast { !it.isFuture }.coerceAtLeast(0)
        average = average(buckets, currentBucket)

        sessions = segments.map { it.sessionId }.toSet().size
        averageSession = if (sessions == 0) 0.0 else total / sessions
        longestStreak = window.longestStreak(segments)

        songsLiked = likes.size
        topShows = window.topShows(segments)
        topArtists = topArtists(likes)
    }

    private fun trend(total: Double, allSegments: List<ListeningSegment>): Trend? {
        val previous = window.previous()
        val previousTotal = allSegments.sumOf { it.overlap(previous.first, previous.second) } / 1000.0
        if (previousTotal > 0) {
            val difference = total - previousTotal
            // within a minute counts as the same
            return when {
                abs(difference) < 60 -> Trend.Same
                difference > 0 -> Trend.More(difference)
                else -> Trend.Less(-difference)
            }
        }
        // nothing last period, but maybe you started listening during this one
        val firstListen = allSegments.minOfOrNull { it.start } ?: return null
        return if (firstListen >= window.startMs && firstListen < window.endMs) {
            Trend.StartedListening(Instant.ofEpochMilli(firstListen))
        } else {
            null
        }
    }

    private companion object {
        // average from the first bar with listening up to today, so days before you installed the app don't count
        fun average(buckets: List<Bucket>, today: Int): Double? {
            val first = buckets.indexOfFirst { it.seconds > 0 }
            if (first < 0 || today <= first) return null
            val counted = buckets.subList(first, today + 1)
            return counted.sumOf { it.seconds } / counted.size
        }

        // the three artists with the most likes, ties in alphabetical order; "Nikau" and "NIKAU" count as one
        fun topArtists(likes: List<FavoriteTrack>): List<ArtistLikes> =
            likes.filter { it.artist.isNotEmpty() }
                .groupBy { it.artist.lowercase() }
                .map { (_, group) -> ArtistLikes(group.first().artist, group.size) }
                .sortedWith(compareByDescending<ArtistLikes> { it.count }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })
                .take(3)
    }
}

/** The week (Monday first), month or year being looked at, in Melbourne time; iOS's StatsWindow. */
private class Window(val period: StatsPeriod, val now: Instant) {
    private val zone = MelbourneTime.zone
    val start: ZonedDateTime = startOf(now.atZone(zone))
    val end: ZonedDateTime = when (period) {
        StatsPeriod.WEEK -> start.plusWeeks(1)
        StatsPeriod.MONTH -> start.plusMonths(1)
        StatsPeriod.YEAR -> start.plusYears(1)
    }
    val startMs = start.toInstant().toEpochMilli()
    val endMs = end.toInstant().toEpochMilli()

    private fun startOf(at: ZonedDateTime): ZonedDateTime {
        val day = at.truncatedTo(ChronoUnit.DAYS)
        return when (period) {
            StatsPeriod.WEEK -> day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            StatsPeriod.MONTH -> day.withDayOfMonth(1)
            StatsPeriod.YEAR -> day.withDayOfYear(1)
        }
    }

    fun overlap(segment: ListeningSegment): Long = segment.overlap(startMs, endMs)

    /** The whole previous week, month or year. */
    fun previous(): Pair<Long, Long> {
        val previousStart = startOf(start.minusSeconds(1))
        return previousStart.toInstant().toEpochMilli() to startMs
    }

    val label: String
        get() = when (period) {
            StatsPeriod.WEEK -> {
                val lastDay = end.minusDays(1)
                if (start.month == lastDay.month) "${start.dayOfMonth}–${format(lastDay, "d MMM")}"
                else "${format(start, "d MMM")} – ${format(lastDay, "d MMM")}"
            }
            StatsPeriod.MONTH -> format(start, "MMMM")
            StatsPeriod.YEAR -> format(start, "yyyy")
        }

    /** One bar per day, or per month in the year view. */
    fun bars(segments: List<ListeningSegment>): List<ListeningStats.Bucket> {
        val bars = mutableListOf<ListeningStats.Bucket>()
        var barStart = start
        while (barStart.isBefore(end)) {
            val next = if (period == StatsPeriod.YEAR) barStart.plusMonths(1) else barStart.plusDays(1)
            val from = barStart.toInstant().toEpochMilli()
            val to = minOf(next.toInstant().toEpochMilli(), endMs)
            val (title, axisLabel) = labels(barStart)
            bars += ListeningStats.Bucket(
                id = bars.size,
                title = title,
                axisLabel = axisLabel,
                seconds = segments.sumOf { it.overlap(from, to) } / 1000.0,
                isFuture = barStart.toInstant().isAfter(now)
            )
            barStart = next
        }
        return bars
    }

    // "Thursday" for the pop-up and "T" under the bar
    private fun labels(barStart: ZonedDateTime): Pair<String, String> = when (period) {
        StatsPeriod.WEEK -> format(barStart, "EEEE") to format(barStart, "EEEE").take(1)
        StatsPeriod.MONTH -> {
            // only label one day a week so the numbers don't crowd
            val day = barStart.dayOfMonth
            format(barStart, "d MMMM") to (if (day in setOf(1, 8, 15, 22, 29)) "$day" else "")
        }
        StatsPeriod.YEAR -> format(barStart, "MMMM") to format(barStart, "MMMM").take(1)
    }

    /** Longest run of days in a row with any listening; a segment past midnight counts for both days. */
    fun longestStreak(segments: List<ListeningSegment>): Int {
        val days = sortedSetOf<java.time.LocalDate>()
        for (segment in segments) {
            val from = maxOf(segment.start, startMs)
            val to = minOf(segment.end, endMs)
            var day = Instant.ofEpochMilli(from).atZone(zone).toLocalDate()
            while (day.atStartOfDay(zone).toInstant().toEpochMilli() < to) {
                days += day
                day = day.plusDays(1)
            }
        }
        var longest = 0
        var run = 0
        var previous: java.time.LocalDate? = null
        for (day in days) {
            run = if (previous != null && previous.plusDays(1) == day) run + 1 else 1
            longest = maxOf(longest, run)
            previous = day
        }
        return longest
    }

    /** The four shows with the most time, grouped by schedule id when known, otherwise by name. */
    fun topShows(segments: List<ListeningSegment>): List<ListeningStats.ShowTotal> {
        val shows = linkedMapOf<String, ListeningStats.ShowTotal>()
        for (segment in segments) {
            val name = segment.showName ?: continue
            val key = segment.seriesId ?: name.lowercase()
            val earlier = shows[key]
            shows[key] = ListeningStats.ShowTotal(
                id = key,
                name = name,
                // keep an id found on an earlier segment
                seriesId = segment.seriesId ?: earlier?.seriesId,
                seconds = (earlier?.seconds ?: 0.0) + overlap(segment) / 1000.0
            )
        }
        return shows.values.sortedByDescending { it.seconds }.take(4)
    }

    private fun format(at: ZonedDateTime, pattern: String): String =
        DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH).format(at)
}

/** "27m", "6h 00m", "32h 14m" (iOS's ListeningDuration). */
fun formatListening(seconds: Double): String {
    val minutes = (seconds / 60).toInt()
    if (minutes < 60) return "${minutes}m"
    return "${minutes / 60}h ${"%02d".format(minutes % 60)}m"
}
