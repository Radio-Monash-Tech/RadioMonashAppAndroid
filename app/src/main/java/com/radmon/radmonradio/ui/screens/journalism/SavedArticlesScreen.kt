/** Every bookmarked article, newest save first; swipe to remove (mirrors iOS's SavedArticlesView). */
package com.radmon.radmonradio.ui.screens.journalism

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.radmon.radmonradio.JournalismViewModel
import com.radmon.radmonradio.data.model.SavedArticle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedArticlesScreen(
    viewModel: JournalismViewModel,
    onOpenArticle: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val savedArticles by viewModel.savedArticles.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Saved Articles") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { inner ->
        if (savedArticles.isEmpty()) {
            EmptySaved(Modifier.padding(inner))
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(inner)) {
                items(savedArticles, key = { it.article.id }) { saved ->
                    SavedRow(
                        saved = saved,
                        onClick = { onOpenArticle(saved.article.id) },
                        onDelete = { viewModel.unsave(saved.article.id) }
                    )
                    // inset to the text
                    HorizontalDivider(Modifier.padding(start = 20.dp))
                }
            }
        }
    }
}

// swipe left to remove, like iOS's swipe to delete
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavedRow(saved: SavedArticle, onClick: () -> Unit, onDelete: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val dismissState = rememberSwipeToDismissBoxState()
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        // the row leaves the list once it's unsaved
        onDismiss = { value -> if (value == SwipeToDismissBoxValue.EndToStart) onDelete() },
        backgroundContent = {
            Row(
                Modifier
                    .fillMaxSize()
                    .background(cs.error)
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "Remove", tint = cs.onError)
            }
        }
    ) {
        Surface(
            onClick = onClick,
            color = cs.background,
            modifier = Modifier
                .fillMaxWidth()
                // TalkBack reads the row as one item, with Delete as an action (swiping is hard to find)
                .semantics(mergeDescendants = true) {
                    customActions = listOf(CustomAccessibilityAction("Delete") { onDelete(); true })
                }
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text(
                    saved.article.title,
                    color = cs.onSurface,
                    fontSize = 17.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold
                )
                ArticleByline(saved.article, modifier = Modifier.padding(top = 4.dp))
                if (saved.isDownloaded) {
                    Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.DownloadForOffline,
                            contentDescription = null,
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            "Downloaded",
                            color = cs.onSurfaceVariant,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySaved(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.BookmarkBorder, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(12.dp))
            Text("No Saved Articles", color = cs.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Text(
                "Tap the bookmark in any article to keep its text here. Tap download to keep its photos too.",
                color = cs.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
