/** What the home screen widget shows; mirrors iOS's RadioWidgetSnapshot. */
package com.radmon.radmonradio.widget

import android.content.Context
import android.graphics.Bitmap
import org.json.JSONArray
import org.json.JSONObject

/** One show in "up next". */
data class UpcomingShow(
    val startMillis: Long,
    val title: String,
    val hosts: String?,
    val seriesId: String
)

/**
 * What's on air, saved so the widget still has something to show when the app isn't running.
 * Play, like and follow state aren't here: they're read live, see [RadioWidgetState].
 */
data class WidgetContent(
    // the show while one is on, otherwise the song
    val title: String,
    val subtitle: String?,
    // set only for a song that can be liked
    val likeArtist: String?,
    // set while a show is on, not the playlist
    val showName: String?,
    val showEndMillis: Long?,
    // null shows the station logo
    val artworkUrl: String?,
    // the rest of today's shows, in start order
    val upNext: List<UpcomingShow>
) {
    val isOnAir: Boolean get() = showName != null

    fun toJson(): String = JSONObject().apply {
        put(KEY_TITLE, title)
        putOpt(KEY_SUBTITLE, subtitle)
        putOpt(KEY_LIKE_ARTIST, likeArtist)
        putOpt(KEY_SHOW_NAME, showName)
        putOpt(KEY_SHOW_END, showEndMillis)
        putOpt(KEY_ARTWORK, artworkUrl)
        put(KEY_UP_NEXT, JSONArray().apply {
            upNext.forEach { show ->
                put(JSONObject().apply {
                    put(KEY_START, show.startMillis)
                    put(KEY_TITLE, show.title)
                    putOpt(KEY_HOSTS, show.hosts)
                    put(KEY_SERIES, show.seriesId)
                })
            }
        })
    }.toString()

    companion object {
        private const val KEY_TITLE = "title"
        private const val KEY_SUBTITLE = "subtitle"
        private const val KEY_LIKE_ARTIST = "likeArtist"
        private const val KEY_SHOW_NAME = "showName"
        private const val KEY_SHOW_END = "showEnd"
        private const val KEY_ARTWORK = "artworkUrl"
        private const val KEY_UP_NEXT = "upNext"
        private const val KEY_START = "start"
        private const val KEY_HOSTS = "hosts"
        private const val KEY_SERIES = "seriesId"

        /** Shown in the widget picker and before the app has run. */
        val placeholder = WidgetContent(
            title = "Radio Monash",
            subtitle = "Default playlist",
            likeArtist = null,
            showName = null,
            showEndMillis = null,
            artworkUrl = null,
            upNext = emptyList()
        )

        fun fromJson(json: String): WidgetContent? = runCatching {
            val o = JSONObject(json)
            val shows = o.getJSONArray(KEY_UP_NEXT)
            WidgetContent(
                title = o.getString(KEY_TITLE),
                subtitle = o.stringOrNull(KEY_SUBTITLE),
                likeArtist = o.stringOrNull(KEY_LIKE_ARTIST),
                showName = o.stringOrNull(KEY_SHOW_NAME),
                showEndMillis = if (o.has(KEY_SHOW_END)) o.getLong(KEY_SHOW_END) else null,
                artworkUrl = o.stringOrNull(KEY_ARTWORK),
                upNext = (0 until shows.length()).map { i ->
                    val show = shows.getJSONObject(i)
                    UpcomingShow(
                        startMillis = show.getLong(KEY_START),
                        title = show.getString(KEY_TITLE),
                        hosts = show.stringOrNull(KEY_HOSTS),
                        seriesId = show.getString(KEY_SERIES)
                    )
                }
            )
        }.getOrNull()

        private fun JSONObject.stringOrNull(key: String): String? = if (has(key)) getString(key) else null
    }
}

/** Everything one drawing of the widget needs. */
data class RadioWidgetState(
    val content: WidgetContent = WidgetContent.placeholder,
    val isPlaying: Boolean = false,
    val isLiked: Boolean = false,
    val followedIds: Set<String> = emptySet(),
    // the song's cover; null shows the station logo
    val artwork: Bitmap? = null
)

/** Keeps the last [WidgetContent] on disk. */
internal object WidgetContentStore {
    private const val PREFS_NAME = "radio_widget"
    private const val KEY_CONTENT = "content"

    fun load(context: Context): WidgetContent? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CONTENT, null)
            ?.let(WidgetContent::fromJson)

    fun save(context: Context, content: WidgetContent) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CONTENT, content.toJson())
            .apply()
    }
}
