/** Byline on the left, a "more" menu with Save and Share on the right (mirrors iOS's ArticleFooter). */
package com.radmon.radmonradio.ui.screens.journalism

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BookmarkRemove
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.radmon.radmonradio.data.model.Article

private const val SITE_URL = "https://www.radiomonash.online"

@Composable
fun ArticleFooter(
    article: Article,
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        ArticleByline(article, modifier = Modifier.weight(1f), isSaved = isSaved)
        Box {
            IconButton(onClick = { expanded = true }, modifier = Modifier.size(width = 44.dp, height = 32.dp)) {
                Icon(
                    Icons.Filled.MoreHoriz,
                    contentDescription = "More",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text(if (isSaved) "Remove from Saved" else "Save Article") },
                    leadingIcon = {
                        Icon(
                            if (isSaved) Icons.Outlined.BookmarkRemove else Icons.Outlined.BookmarkAdd,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        expanded = false
                        onToggleSave()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Share") },
                    leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                    onClick = {
                        expanded = false
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, article.webUrl ?: SITE_URL)
                        }
                        context.startActivity(Intent.createChooser(intent, null))
                    }
                )
            }
        }
    }
}
