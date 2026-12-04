package com.radmon.radmonradio.data.network

import retrofit2.http.GET
import retrofit2.http.Query

/** iTunes search, for the Apple Music link; no key needed. */
interface ITunesApiService {
    @GET("search")
    suspend fun searchTrack(
        @Query("term") searchTerm: String,
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 25,
        @Query("country") country: String = "AU"
    ): ITunesSearchResponse
}
