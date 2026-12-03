/** Opens the system share sheet for an article: its title as the subject, then the link (like iOS's ShareLink). */
package com.radmon.radmonradio.ui.screens.journalism

import android.content.Context
import android.content.Intent
import com.radmon.radmonradio.data.model.Article

// iOS shares the site's home page when an article has no link of its own
private const val SITE_URL = "https://www.radiomonash.online"

fun shareArticle(context: Context, article: Article) {
    val link = article.webUrl ?: SITE_URL
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        // email and similar apps use the subject; chat apps get the title and link as the message
        putExtra(Intent.EXTRA_SUBJECT, article.title)
        putExtra(Intent.EXTRA_TEXT, "${article.title}\n$link")
        // shown at the top of the share sheet
        putExtra(Intent.EXTRA_TITLE, article.title)
    }
    context.startActivity(Intent.createChooser(intent, null))
}
