/**
 * Keeps the home screen widget in step with the app; mirrors iOS's SystemPlayerSync.
 * Started from the Application, so it also runs when a widget button or refresh wakes the app up.
 */
package com.radmon.radmonradio.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.glance.appwidget.updateAll
import com.radmon.radmonradio.data.model.FavoriteTrack
import com.radmon.radmonradio.data.model.NowPlaying
import com.radmon.radmonradio.data.model.ScheduledShow
import com.radmon.radmonradio.data.network.toNowPlaying
import com.radmon.radmonradio.data.repository.FavoritesRepository
import com.radmon.radmonradio.data.repository.RadioRepository
import com.radmon.radmonradio.data.repository.ScheduleRepository
import com.radmon.radmonradio.playback.NowPlayingInfo
import com.radmon.radmonradio.playback.StreamStatus
import com.radmon.radmonradio.settings.AppSettings
import com.radmon.radmonradio.util.MelbourneTime
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Duration
import java.time.Instant
import java.util.concurrent.atomic.AtomicBoolean

object RadioWidgetUpdater {
    // a refresh fetches at most this often; the widget asks every half hour, and whenever one is added
    private const val MIN_REFRESH_INTERVAL_MS = 10 * 60 * 1000L
    private const val REFRESH_TIMEOUT_MS = 20_000L
    // a burst of changes (a new song brings a new cover and like state) becomes one or two redraws
    private const val REDRAW_SPACING_MS = 250L
    private val scheduleStaleAfter: Duration = Duration.ofHours(3)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val started = AtomicBoolean(false)
    // done once the saved content is back in memory
    private val loaded = CompletableDeferred<Unit>()

    private val content = MutableStateFlow(WidgetContent.placeholder)
    private val artwork = MutableStateFlow<Bitmap?>(null)
    private val _state = MutableStateFlow(RadioWidgetState())
    @Volatile
    private var lastRefreshAt = 0L

    /** What the widget draws; it redraws itself whenever this changes. */
    val state: StateFlow<RadioWidgetState> = _state.asStateFlow()

    // MARK: - Starting

    fun start(context: Context) {
        if (!started.compareAndSet(false, true)) return
        val app = context.applicationContext
        val favorites = FavoritesRepository.getInstance(app).favorites
        val followed = ScheduleRepository.getInstance(app).followedShowIds

        scope.launch {
            // what was on air last time, until the app or a refresh says otherwise
            WidgetContentStore.load(app)?.let { content.value = it }
            loaded.complete(Unit)

            // the Live page and schedule, while the app is open
            launch {
                combine(NowPlayingInfo.current, NowPlayingInfo.shows) { _, _ -> }.collect { rebuild(app) }
            }

            // the cover; the old one stays until the new one is ready
            launch {
                content.map { it.artworkUrl }.distinctUntilChanged().collectLatest { url ->
                    artwork.value = url?.let { WidgetArtworkStore.load(app, it) }
                }
            }

            launch {
                combine(content, StreamStatus.isActive, favorites, followed, artwork) { content, isPlaying, favorites, followedIds, artwork ->
                    RadioWidgetState(
                        content = content,
                        isPlaying = isPlaying,
                        isLiked = content.likeArtist != null && favorites.any {
                            it.title.equals(content.title, true) && it.artist.equals(content.likeArtist, true)
                        },
                        followedIds = followedIds,
                        artwork = artwork
                    )
                }.distinctUntilChanged().conflate().collect { latest ->
                    _state.value = latest
                    redraw(app)
                    delay(REDRAW_SPACING_MS)
                }
            }

            // the widget takes its colours from these settings
            launch {
                combine(AppSettings.appearance, AppSettings.accent, AppSettings.increaseContrast) { _, _, _ -> }
                    .drop(1)
                    .collect { redraw(app) }
            }
        }
    }

    // MARK: - Widget actions

    /** The widget's like button: the song on air, as on the Live page. */
    suspend fun toggleLike(context: Context) {
        start(context)
        loaded.await()
        val current = content.value
        val artist = current.likeArtist ?: return
        FavoritesRepository.getInstance(context).toggleFavorite(
            FavoriteTrack(
                title = current.title,
                artist = artist,
                artworkUrl = current.artworkUrl ?: NowPlayingInfo.STATION_ARTWORK_URL,
                likedAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * The widget's own refresh, every half hour and when one is added: asks RadioCult what's on,
     * since nothing else does while the app is closed. Returns straight away.
     */
    fun refresh(context: Context) {
        start(context)
        val app = context.applicationContext
        scope.launch {
            loaded.await()
            val now = SystemClock.elapsedRealtime()
            if (lastRefreshAt == 0L || now - lastRefreshAt >= MIN_REFRESH_INTERVAL_MS) {
                lastRefreshAt = now
                withTimeoutOrNull(REFRESH_TIMEOUT_MS) { fetch(app) }
            }
            // time has passed either way, so "up next" may have moved on
            rebuild(app)
            redraw(app)
        }
    }

    private suspend fun fetch(app: Context) {
        val radio = RadioRepository()
        radio.liveStatus().onSuccess { response ->
            val (nowPlaying, liveShow) = response.toNowPlaying()
            NowPlayingInfo.update(NowPlayingInfo.OnAir.from(nowPlaying, liveShow))
        }

        // the schedule tab's saved copy if it's recent, otherwise this week's shows again
        val scheduleRepository = ScheduleRepository.getInstance(app)
        val cached = scheduleRepository.cachedShows()
        val isFresh = cached != null && Duration.between(cached.second, Instant.now()) < scheduleStaleAfter
        if (!isFresh) {
            val week = MelbourneTime.weekDays()
            radio.schedule(
                start = MelbourneTime.startOfDay(week.first()),
                end = MelbourneTime.startOfDay(week.last().plusDays(1))
            ).onSuccess { shows ->
                scheduleRepository.saveCache(shows)
                NowPlayingInfo.updateSchedule(shows)
                return
            }
        }
        if (NowPlayingInfo.shows.value.isEmpty() && cached != null) {
            NowPlayingInfo.updateSchedule(cached.first)
        }
    }

    // MARK: - Building

    // nothing is known until the first now-playing fetch, so the saved content stays
    private fun rebuild(app: Context) {
        val now = NowPlayingInfo.current.value ?: return
        val built = build(now, NowPlayingInfo.shows.value, Instant.now())
        if (built == content.value) return
        content.value = built
        WidgetContentStore.save(app, built)
    }

    private fun build(now: NowPlayingInfo.OnAir, shows: List<ScheduledShow>, at: Instant): WidgetContent {
        // the schedule's slot for the show on air: it knows the hosts and when the show ends
        val onAir = now.showName?.let { name ->
            shows.firstOrNull { it.isOnAir(at) && it.series.title.equals(name, ignoreCase = true) }
                ?: shows.firstOrNull { it.isOnAir(at) }
        }
        val isStationArtwork = now.artworkUrl.isBlank() || now.artworkUrl == NowPlayingInfo.STATION_ARTWORK_URL
        // radiocult named the song, so it can be liked
        val isIdentifiedTrack = now.showName == null && !now.artist.isNullOrBlank() &&
            !(now.title == NowPlaying.offAir.title && now.artist == NowPlaying.offAir.artist)
        val today = at.atZone(MelbourneTime.zone).toLocalDate()

        return WidgetContent(
            title = now.title,
            subtitle = now.artist ?: onAir?.series?.hostLine,
            likeArtist = now.artist.takeIf { isIdentifiedTrack },
            showName = now.showName,
            showEndMillis = onAir?.end?.toEpochMilli(),
            artworkUrl = now.artworkUrl.takeUnless { isStationArtwork },
            // the rest of today, by the melbourne date
            upNext = shows
                .filter { it.start.isAfter(at) && MelbourneTime.isSameDay(it.start, today) }
                .map { show ->
                    UpcomingShow(
                        startMillis = show.start.toEpochMilli(),
                        title = show.series.title,
                        hosts = show.series.hostLine,
                        seriesId = show.series.id
                    )
                }
        )
    }

    // MARK: - Redrawing

    private suspend fun redraw(app: Context) {
        val ids = AppWidgetManager.getInstance(app)
            ?.getAppWidgetIds(ComponentName(app, RadioWidgetReceiver::class.java))
        // nothing on the home screen to draw
        if (ids == null || ids.isEmpty()) return
        runCatching { RadioWidget().updateAll(app) }
    }
}
