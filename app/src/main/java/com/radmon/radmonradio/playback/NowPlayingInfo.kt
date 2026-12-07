package com.radmon.radmonradio.playback

import com.radmon.radmonradio.data.model.LiveShow
import com.radmon.radmonradio.data.model.NowPlaying
import com.radmon.radmonradio.data.model.ScheduledShow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.Instant

object NowPlayingInfo {
    const val STATION_NAME = "Radio Monash"
    const val STATION_ARTWORK_URL =
        "https://d4mt18vwj73wk.cloudfront.net/stationImage/2025-04-22T05:02:43Z-1024x1024.jpeg"

    /** What the Live page shows: a song (with its cover) or a show (with the station image). */
    data class OnAir(val title: String, val artist: String?, val showName: String?, val artworkUrl: String) {
        companion object {
            /** The show's name while one is on, otherwise the song; mirrors iOS's displayTitle and displayArtist. */
            fun from(nowPlaying: NowPlaying, liveShow: LiveShow?): OnAir {
                // the station logo during a show, with no song named, or with no cover art - mirrors iOS's showsStationLogo
                val showsStationLogo = liveShow != null || nowPlaying == NowPlaying.offAir || nowPlaying.artworkUrl == null
                return OnAir(
                    title = liveShow?.name ?: nowPlaying.title,
                    artist = if (liveShow != null) null else nowPlaying.artist,
                    showName = liveShow?.name,
                    artworkUrl = if (showsStationLogo) STATION_ARTWORK_URL else nowPlaying.artworkUrl!!
                )
            }
        }
    }

    /** What the notification shows. */
    data class Entry(val title: String, val subtitle: String, val artworkUrl: String)

    private val onAir = MutableStateFlow<OnAir?>(null)
    private val schedule = MutableStateFlow<List<ScheduledShow>>(emptyList())

    /** What's on air, for the home screen widget; null until the first now-playing fetch succeeds. */
    val current: StateFlow<OnAir?> = onAir.asStateFlow()

    /** This week's shows, for the widget's "up next". */
    val shows: StateFlow<List<ScheduledShow>> = schedule.asStateFlow()

    fun update(now: OnAir) {
        onAir.value = now
    }

    fun updateSchedule(shows: List<ScheduledShow>) {
        schedule.value = shows
    }

    /** The show on air for listening statistics, with its schedule id when the names match (as iOS). */
    val listeningShow: Flow<ListeningTracker.Show?> = combine(onAir, schedule) { now, shows ->
        val name = now?.showName ?: return@combine null
        val slot = shows.firstOrNull { it.isOnAir(Instant.now()) }
            ?.takeIf { it.series.title.equals(name, ignoreCase = true) }
        ListeningTracker.Show(name, slot?.series?.id)
    }.distinctUntilChanged()

    /** Null until the first now-playing fetch succeeds. */
    val entry: Flow<Entry?> = combine(onAir, schedule) { now, shows ->
        now ?: return@combine null
        val subtitle = if (now.showName != null) {
            // the presenters, from the schedule's on-air slot for this show
            val at = Instant.now()
            val slot = shows.firstOrNull { it.isOnAir(at) && it.series.title.equals(now.showName, ignoreCase = true) }
                ?: shows.firstOrNull { it.isOnAir(at) }
            slot?.series?.hostLine ?: STATION_NAME
        } else {
            now.artist ?: STATION_NAME
        }
        Entry(title = now.title, subtitle = subtitle, artworkUrl = now.artworkUrl)
    }
}
