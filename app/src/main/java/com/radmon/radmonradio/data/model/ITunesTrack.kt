package com.radmon.radmonradio.data.model

/** A song found on iTunes that matches the one RadioCult named. */
data class ITunesTrack(
    val id: Long,
    val title: String,
    val artist: String,
    /** The song's Apple Music page. */
    val trackViewUrl: String
) {
    /** song.link's page listing the song on every streaming service. */
    val songLinkUrl: String get() = "https://song.link/i/$id"
}
