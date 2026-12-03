/** A bookmarked article, kept on the device (mirrors iOS's SavedArticle). */
package com.radmon.radmonradio.data.model

import java.time.Instant

data class SavedArticle(
    // the whole article, so it can be read without loading the feed
    val article: Article,
    val savedAt: Instant = Instant.now(),
    // its photos are saved too, not just the text
    val isDownloaded: Boolean = false
)
