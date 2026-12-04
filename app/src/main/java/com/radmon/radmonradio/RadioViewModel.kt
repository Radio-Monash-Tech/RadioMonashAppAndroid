package com.radmon.radmonradio
import com.radmon.radmonradio.playback.NowPlayingInfo
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.radmon.radmonradio.data.repository.RadioRepository
import com.radmon.radmonradio.data.repository.FavoritesRepository
import com.radmon.radmonradio.data.repository.SongFinderRepository
import com.radmon.radmonradio.data.model.FavoriteTrack
import com.radmon.radmonradio.data.model.NowPlaying
import com.radmon.radmonradio.data.model.PlayedTrack
import com.radmon.radmonradio.data.network.ScheduleLiveResponse
import com.radmon.radmonradio.data.model.ITunesTrack
import com.radmon.radmonradio.data.network.toNowPlaying
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.max

enum class Connectivity {
    GOOD,
    WEAK,
    OFFLINE
}

data class RadioUiState(
    val songTitle: String = DEFAULT_TITLE,
    // null while a show is on air and no specific song is identified, matching iOS's displayArtist
    val artistName: String? = DEFAULT_ARTIST,
    val artworkUrl: String = DEFAULT_ARTWORK_URL,
    val connectivity: Connectivity = Connectivity.GOOD,
    val isRefreshing: Boolean = false
) {
    companion object {
        private const val DEFAULT_TITLE = "Radio Monash"
        private const val DEFAULT_ARTIST = "Live Stream"
        const val DEFAULT_ARTWORK_URL =
            "https://d4mt18vwj73wk.cloudfront.net/stationImage/2025-04-22T05:02:43Z-1024x1024.jpeg"
    }
}

class RadioViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = RadioRepository()
    private val favoritesRepository = FavoritesRepository.getInstance(application)
    private val songFinderRepository = SongFinderRepository()
    private val _uiState = MutableStateFlow(RadioUiState())
    private val _songFinderState = MutableStateFlow<SongFinderState>(SongFinderState.Idle)
    val songFinderState: StateFlow<SongFinderState> = _songFinderState.asStateFlow()
    private val _historyState = MutableStateFlow<HistoryState>(HistoryState.Idle)
    val historyState: StateFlow<HistoryState> = _historyState.asStateFlow()
    
    val uiState: StateFlow<RadioUiState> = _uiState.asStateFlow()
    private var pollingJob: Job? = null
    private var songFinderJob: Job? = null
    // the song RadioCult named, kept during a show too (the screen shows the show's name instead)
    private var nowPlaying: NowPlaying = NowPlaying.offAir
    private var retryCount = 0
    init {
        initializeMetadataPolling()
    }
    
    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            fetchMetadata()
            delay(REFRESH_DISPLAY_DURATION_MS)
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }
    
    private fun initializeMetadataPolling() {
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (true) {
                val nextPollDelay = fetchMetadata()
                delay(ensureMinimumDelay(nextPollDelay))
            }
        }
    }
    
    private suspend fun fetchMetadata(): Long {
        var nextPollDelay = DEFAULT_POLL_INTERVAL_MS
        repository.liveStatus()
            .onSuccess { response ->
nextPollDelay = handleSuccessfulResponse(response)
            }
            .onFailure { error ->
                handleErrorResponse(error)
nextPollDelay = calculateBackoffDelay()
            }
        return nextPollDelay
    }

    private fun handleSuccessfulResponse(response: ScheduleLiveResponse): Long {
        val (nowPlaying, liveShow) = response.toNowPlaying()
        updateStateWithNowPlaying(nowPlaying, liveShow)
        return calculateNextFetchDelay(nowPlaying)
    }

    private fun updateStateWithNowPlaying(nowPlaying: NowPlaying, liveShow: com.radmon.radmonradio.data.model.LiveShow?) {
        // the station logo during a show, with no song named, or with no cover art - mirrors iOS's showsStationLogo
        this.nowPlaying = nowPlaying
        val showsStationLogo = liveShow != null || nowPlaying == NowPlaying.offAir || nowPlaying.artworkUrl == null
        _uiState.update { currentState ->
            currentState.copy(
                songTitle = liveShow?.name ?: nowPlaying.title,
                artistName = if (liveShow != null) null else nowPlaying.artist,
                artworkUrl = if (showsStationLogo) RadioUiState.DEFAULT_ARTWORK_URL else nowPlaying.artworkUrl!!,
                connectivity = Connectivity.GOOD
            )
        }
        // the notification shows the same: the song's cover, or the show with the station image
        val shown = _uiState.value
        NowPlayingInfo.update(
            NowPlayingInfo.OnAir(
                title = shown.songTitle,
                artist = shown.artistName,
                showName = liveShow?.name,
                artworkUrl = shown.artworkUrl
            )
        )
        resetErrorState()
    }

    private fun calculateNextFetchDelay(nowPlaying: NowPlaying): Long {
        val duration = nowPlaying.duration
        val startTimeSeconds = nowPlaying.startedAt?.let { it.time / MILLISECONDS_PER_SECOND }
        return if (duration != null && startTimeSeconds != null) {
            if (duration <= 0 || startTimeSeconds <= 0) {
                return DEFAULT_POLL_INTERVAL_MS
            }
            val currentTimeSeconds = System.currentTimeMillis() / MILLISECONDS_PER_SECOND
            val timeDiff = kotlin.math.abs(currentTimeSeconds - startTimeSeconds)
            if (timeDiff > 86400) {
                return DEFAULT_POLL_INTERVAL_MS
            }
            val elapsedSeconds = currentTimeSeconds - startTimeSeconds
            val remainingSeconds = duration - elapsedSeconds
            if (remainingSeconds <= 0) {
                return POST_TRACK_FETCH_DELAY_MS
            }
            val calculatedDelay = (remainingSeconds.toLong() * MILLISECONDS_PER_SECOND) + POST_TRACK_FETCH_DELAY_MS
            calculatedDelay.coerceIn(MINIMUM_POLL_INTERVAL_MS, 600_000L)
        } else {
            DEFAULT_POLL_INTERVAL_MS
        }
    }

    // like iOS: keep showing the last song, and let the badge say what's wrong
    private fun handleErrorResponse(error: Throwable) {
        Log.e(TAG, "Metadata fetch error", error)
        val isOffline = error is java.net.UnknownHostException || error is java.net.ConnectException
        _uiState.update { it.copy(connectivity = if (isOffline) Connectivity.OFFLINE else Connectivity.WEAK) }
    }
    
    private fun calculateBackoffDelay(): Long {
        return if (retryCount < MAX_RETRY_ATTEMPTS) {
            (BASE_RETRY_DELAY_MS * (retryCount + 1)).also {
                retryCount++
            }
        } else {
            MAX_BACKOFF_DELAY_MS
        }
    }
    
    private fun resetErrorState() {
        retryCount = 0
    }
    
    private fun ensureMinimumDelay(delay: Long): Long {
        return max(MINIMUM_POLL_INTERVAL_MS, delay)
    }
    
    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
    }
    val favorites = favoritesRepository.favorites
    fun isCurrentFavoriteFlow(): kotlinx.coroutines.flow.Flow<Boolean> =
        kotlinx.coroutines.flow.combine(favorites, uiState) { favs, state ->
            favs.any { it.title.equals(state.songTitle, true) && it.artist.equals(state.artistName, true) }
        }
    fun toggleCurrentFavorite() {
        val state = _uiState.value
        val artist = state.artistName
        if (state.songTitle.isBlank() || artist.isNullOrBlank()) return
        viewModelScope.launch {
            favoritesRepository.toggleFavorite(
                FavoriteTrack(
                    title = state.songTitle,
                    artist = artist,
                    artworkUrl = state.artworkUrl.takeIf { it.isNotBlank() },
                    likedAt = System.currentTimeMillis()
                )
            )
        }
    }
    fun toggleFavorite(track: FavoriteTrack) {
        viewModelScope.launch {
            favoritesRepository.toggleFavorite(track)
        }
    }
    /** Double-tap on the artwork: opens the streaming links once the song is known (as on iOS). */
    fun findCurrentSongPlatforms() {
        val song = nowPlaying
        // radiocult hasn't named a song, so there's nothing to look up
        if (song == NowPlaying.offAir || song.title.isBlank() || song.artist.isBlank()) return
        findSongPlatforms(song.title, song.artist, song.duration)
    }

    /** Looks up where a song is streaming, for the "Listen on" sheet (Live page and Liked Songs' Share). */
    fun findSongPlatforms(title: String, artist: String, duration: Double? = null) {
        val query = SongQuery(title, artist, duration)
        songFinderJob?.cancel()
        songFinderJob = viewModelScope.launch {
            _songFinderState.value = SongFinderState.Loading(query)
            _songFinderState.value = songFinderRepository.track(title, artist, duration).fold(
                onSuccess = { track ->
                    if (track != null) SongFinderState.Found(query, track) else SongFinderState.NotFound(query)
                },
                onFailure = { error ->
                    Log.w(TAG, "iTunes lookup failed", error)
                    SongFinderState.Failed(query)
                }
            )
        }
    }

    /** Try Again on the sheet. */
    fun retrySongFinder() {
        val query = _songFinderState.value.query ?: return
        findSongPlatforms(query.title, query.artist, query.duration)
    }

    fun dismissSongFinder() {
        songFinderJob?.cancel()
        _songFinderState.value = SongFinderState.Idle
    }
    fun loadHistory(limit: Int = 5) {
        viewModelScope.launch {
            _historyState.value = HistoryState.Loading
            _historyState.value = repository.history(limit).fold(
                onSuccess = { tracks -> HistoryState.Success(tracks) },
                onFailure = { error -> HistoryState.Error(error.message ?: "Failed to load recently played") }
            )
        }
    }
    private val _recentTracks = MutableStateFlow<List<com.radmon.radmonradio.data.model.PlayedTrack>>(emptyList())

    /** The last few songs played, for Search's "Tracks Played"; kept when a refresh fails, as on iOS. */
    val recentTracks: StateFlow<List<com.radmon.radmonradio.data.model.PlayedTrack>> = _recentTracks.asStateFlow()

    fun loadRecentTracks() {
        viewModelScope.launch {
            repository.history(RECENT_TRACKS_LIMIT).onSuccess { tracks ->
                // without the song playing now, like iOS's TrackHistory.recent(excluding:)
                val now = _uiState.value
                _recentTracks.value = tracks.filterNot {
                    it.title.equals(now.songTitle, true) && it.artist.equals(now.artistName, true)
                }
            }
        }
    }

    fun dismissHistory() {
        _historyState.value = HistoryState.Idle
    }
    companion object {
        private const val RECENT_TRACKS_LIMIT = 5
        private const val TAG = "RadioViewModel"
        private const val MAX_RETRY_ATTEMPTS = 3
        private const val BASE_RETRY_DELAY_MS = 5000L
        private const val DEFAULT_POLL_INTERVAL_MS = 10000L
        private const val MINIMUM_POLL_INTERVAL_MS = 5000L
        private const val MAX_BACKOFF_DELAY_MS = 15000L
        private const val POST_TRACK_FETCH_DELAY_MS = 2000L
        private const val REFRESH_DISPLAY_DURATION_MS = 500L
        private const val MILLISECONDS_PER_SECOND = 1000L
    }
}

/** The song the "Listen on" sheet is looking for. */
data class SongQuery(val title: String, val artist: String, val duration: Double?)

/** Where the iTunes lookup is up to, mirroring iOS's PlatformSheet.Lookup. */
sealed class SongFinderState {
    open val query: SongQuery? get() = null

    data object Idle : SongFinderState()
    data class Loading(override val query: SongQuery) : SongFinderState()
    data class Found(override val query: SongQuery, val track: ITunesTrack) : SongFinderState()
    data class NotFound(override val query: SongQuery) : SongFinderState()
    data class Failed(override val query: SongQuery) : SongFinderState()
}

sealed class HistoryState {
    data object Idle : HistoryState()
    data object Loading : HistoryState()
    data class Success(val tracks: List<PlayedTrack>) : HistoryState()
    data class Error(val message: String) : HistoryState()
}
