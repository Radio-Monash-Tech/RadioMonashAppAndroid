/** Finds RadioCult's songs on iTunes, for the Apple Music and song.link links */
package com.radmon.radmonradio.data.repository

import com.radmon.radmonradio.data.model.ITunesTrack
import com.radmon.radmonradio.data.music.SongCredit
import com.radmon.radmonradio.data.music.TrackName
import com.radmon.radmonradio.data.network.ApiClient
import kotlinx.coroutines.CancellationException

class SongFinderRepository {
    private val iTunesApi = ApiClient.iTunesApiService

    suspend fun track(title: String, artist: String, duration: Double? = null): Result<ITunesTrack?> {
        val term = TrackName.searchTerm(title, artist)
        if (term.isEmpty()) return Result.success(null)
        return try {
            val results = iTunesApi.searchTrack(term).results.orEmpty()
            val match = TrackName.bestMatch(results, title, artist, duration) { song ->
                val name = song.trackName ?: return@bestMatch null
                val by = song.artistName ?: return@bestMatch null
                SongCredit(name, by, song.trackTimeMillis?.div(1000))
            }
            val track = match?.let { song ->
                val id = song.trackId ?: return@let null
                val url = song.trackViewUrl ?: return@let null
                ITunesTrack(id, song.trackName!!, song.artistName!!, url)
            }
            Result.success(track)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
