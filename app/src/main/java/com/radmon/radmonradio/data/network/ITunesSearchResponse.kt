package com.radmon.radmonradio.data.network

import com.google.gson.annotations.SerializedName

/** The JSON from iTunes search. */
data class ITunesSearchResponse(
    @SerializedName("resultCount")
    val resultCount: Int,
    @SerializedName("results")
    val results: List<ITunesSong>?
)

/** One result; every field nullable so one bad entry can't fail the whole response. */
data class ITunesSong(
    @SerializedName("trackId")
    val trackId: Long?,
    @SerializedName("trackName")
    val trackName: String?,
    @SerializedName("artistName")
    val artistName: String?,
    @SerializedName("trackViewUrl")
    val trackViewUrl: String?,
    @SerializedName("artworkUrl100")
    val artworkUrl100: String?,
    @SerializedName("trackTimeMillis")
    val trackTimeMillis: Double?
)
