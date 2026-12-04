package com.radmon.radmonradio.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.radmon.radmonradio.data.model.ListeningSegment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

/**
 * Every recorded stretch of listening, kept only on this device (like iOS's SwiftData store).
 * ListeningTracker writes it while the stream plays; the statistics screen reads it.
 */
@SuppressLint("StaticFieldLeak")
class ListeningStatsRepository private constructor(private val context: Context) {
    private val gson = Gson()
    private val listType = object : TypeToken<List<ListeningSegment>>() {}.type

    private val _resets = MutableStateFlow(0)

    /** Goes up on every reset, so the tracker drops the stretch it was recording. */
    val resets: StateFlow<Int> = _resets.asStateFlow()

    /** Every segment, oldest first. */
    val segments: Flow<List<ListeningSegment>> = context.statsDataStore.data.map { prefs ->
        decode(prefs[KEY_SEGMENTS]).sortedBy { it.start }
    }

    /** Adds the segment, or replaces the one with the same id. */
    suspend fun upsert(segment: ListeningSegment) {
        context.statsDataStore.edit { prefs ->
            val list = decode(prefs[KEY_SEGMENTS]).filterNot { it.id == segment.id } + segment
            prefs[KEY_SEGMENTS] = gson.toJson(list)
        }
    }

    suspend fun delete(id: String) {
        context.statsDataStore.edit { prefs ->
            prefs[KEY_SEGMENTS] = gson.toJson(decode(prefs[KEY_SEGMENTS]).filterNot { it.id == id })
        }
    }

    /** Deletes all listening time (liked songs aren't affected). */
    suspend fun reset() {
        // also clears the old running totals earlier versions kept
        context.statsDataStore.edit { it.clear() }
        _resets.value++
    }

    private fun decode(json: String?): List<ListeningSegment> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            gson.fromJson<List<ListeningSegment>>(json, listType).orEmpty()
        } catch (e: Exception) {
            Log.e(TAG, "Couldn't read listening segments", e)
            emptyList()
        }
    }

    companion object {
        private const val TAG = "ListeningStatsRepo"
        private val Context.statsDataStore: DataStore<Preferences> by preferencesDataStore(name = "listening_stats")
        private val KEY_SEGMENTS = stringPreferencesKey("segments_json")

        @Volatile
        private var INSTANCE: ListeningStatsRepository? = null

        fun getInstance(context: Context): ListeningStatsRepository =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: ListeningStatsRepository(context.applicationContext).also { INSTANCE = it }
            }
    }
}
