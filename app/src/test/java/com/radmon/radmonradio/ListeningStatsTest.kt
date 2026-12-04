package com.radmon.radmonradio

import com.radmon.radmonradio.data.model.FavoriteTrack
import com.radmon.radmonradio.data.model.ListeningSegment
import com.radmon.radmonradio.ui.screens.statistics.ListeningStats
import com.radmon.radmonradio.ui.screens.statistics.StatsPeriod
import com.radmon.radmonradio.ui.screens.statistics.formatListening
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class ListeningStatsTest {
    private val zone = ZoneId.of("Australia/Melbourne")
    private fun at(day: Int, hour: Int, minute: Int = 0, month: Int = 12) =
        LocalDateTime.of(2026, month, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    private fun segment(session: String, from: Long, to: Long, show: String? = null, series: String? = null) =
        ListeningSegment("$session-$from", session, from, to, show, series)

    // Thursday 3 Dec 2026, 20:00
    private val now = LocalDateTime.of(2026, 12, 3, 20, 0).atZone(zone).toInstant()

    @Test
    fun weekTotalsBarsAndHabits() {
        val segments = listOf(
            segment("a", at(1, 9), at(1, 10), "Breakfast", "s1"),          // Tue 1h
            segment("b", at(2, 23, 30), at(3, 0, 30), "Late", null),       // Wed→Thu across midnight
            segment("b", at(3, 8), at(3, 8, 30), "Breakfast", "s1"),        // Thu, same session b
        )
        val stats = ListeningStats(StatsPeriod.WEEK, segments, emptyList(), now)
        assertEquals("30 Nov – 6 Dec", stats.periodLabel)
        assertEquals(7, stats.buckets.size)
        assertEquals("T", stats.buckets[3].axisLabel)
        assertEquals("Thursday", stats.buckets[3].title)
        assertEquals(3, stats.currentBucket)
        assertTrue(stats.buckets[4].isFuture)
        assertEquals(3600.0 * 2.5, stats.total, 0.5)
        assertEquals(2, stats.sessions)
        assertEquals(3, stats.longestStreak) // Tue, Wed, Thu
        assertEquals("Breakfast", stats.topShows.first().name)
        assertEquals(5400.0, stats.topShows.first().seconds, 0.5)
        // average from Tue (first bar with listening) to Thu: 2.5h / 3
        assertEquals(3000.0, stats.average!!, 0.5)
        assertTrue(stats.trend is ListeningStats.Trend.StartedListening)
    }

    @Test
    fun trendAgainstLastWeekAndLikes() {
        val segments = listOf(
            segment("old", at(24, 9, month = 11), at(24, 10, month = 11)), // last week 1h
            segment("new", at(2, 9), at(2, 11)),                           // this week 2h
        )
        val likes = listOf(
            FavoriteTrack("A", "Nikau", null, at(2, 9)),
            FavoriteTrack("B", "NIKAU", null, at(2, 10)),
            FavoriteTrack("C", "Ayla", null, at(2, 11)),
            FavoriteTrack("D", "Old", null, at(20, 9, month = 11)),   // outside this week
        )
        val stats = ListeningStats(StatsPeriod.WEEK, segments, likes, now)
        val trend = stats.trend as ListeningStats.Trend.More
        assertEquals(3600.0, trend.seconds, 0.5)
        assertEquals(3, stats.songsLiked)
        assertEquals("Nikau", stats.topArtists.first().name)
        assertEquals(2, stats.topArtists.first().count)
        assertEquals(1, stats.longestStreak)
    }

    @Test
    fun monthAndYearLabels() {
        val stats = ListeningStats(StatsPeriod.MONTH, listOf(segment("a", at(1, 9), at(1, 9, 1))), emptyList(), now)
        assertEquals("December", stats.periodLabel)
        assertEquals(31, stats.buckets.size)
        assertEquals("8", stats.buckets[7].axisLabel)
        assertEquals("", stats.buckets[8].axisLabel)
        // one minute on 1 Dec, averaged over 1–3 Dec
        assertEquals(20.0, stats.average!!, 0.5)
        val todayOnly = ListeningStats(StatsPeriod.MONTH, listOf(segment("a", at(3, 9), at(3, 9, 1))), emptyList(), now)
        assertNull(todayOnly.average)
        val year = ListeningStats(StatsPeriod.YEAR, emptyList(), emptyList(), now)
        assertEquals("2026", year.periodLabel)
        assertEquals(12, year.buckets.size)
        assertEquals("D", year.buckets[11].axisLabel)
        assertEquals(11, year.currentBucket)
    }

    @Test
    fun durations() {
        assertEquals("27m", formatListening(27 * 60.0))
        assertEquals("6h 00m", formatListening(6 * 3600.0))
        assertEquals("32h 14m", formatListening(32 * 3600.0 + 14 * 60))
    }
}
