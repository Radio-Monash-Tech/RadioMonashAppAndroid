/** shared between the Journalism list and the article reader. */
package com.radmon.radmonradio.ui.screens.journalism

import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radmon.radmonradio.data.model.Article
import com.radmon.radmonradio.util.MelbourneTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val bylineDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH).withZone(MelbourneTime.zone)

/**
 * "Author · 3 Dec 2026", with a bookmark after it when the article is saved (like iOS),
 * and a download mark beside that once its photos are downloaded for offline reading.
 */
@Composable
fun ArticleByline(
    article: Article,
    modifier: Modifier = Modifier,
    isSaved: Boolean = false,
    isDownloaded: Boolean = false
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            "${article.author} · ${bylineDateFormatter.format(article.publishedAt)}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (isSaved) {
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Filled.Bookmark,
                contentDescription = "Saved",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
        }
        // the same filled mark the reader's download button shows once downloaded (iOS's arrow.down.circle.fill)
        if (isDownloaded) {
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Filled.DownloadForOffline,
                contentDescription = "Downloaded",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
