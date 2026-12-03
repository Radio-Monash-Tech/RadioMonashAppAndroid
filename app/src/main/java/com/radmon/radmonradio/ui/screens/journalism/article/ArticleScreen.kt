/** The article reader screen: finds the article, parses its body, and lays out the reader. */
package com.radmon.radmonradio.ui.screens.journalism.article

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.radmon.radmonradio.JournalismViewModel
import com.radmon.radmonradio.ui.screens.journalism.shareArticle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleScreen(
    articleId: String,
    viewModel: JournalismViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedArticles by viewModel.savedArticles.collectAsStateWithLifecycle()
    // from the feed, or the saved copy when opened from Saved Articles
    val article = uiState.articles.firstOrNull { it.id == articleId }
        ?: savedArticles.firstOrNull { it.article.id == articleId }?.article
    val savedCopy = savedArticles.firstOrNull { it.article.id == articleId }
    val isSaved = savedCopy != null
    val isDownloaded = savedCopy?.isDownloaded == true
    val downloadingIds by viewModel.downloadingIds.collectAsStateWithLifecycle()
    val isDownloading = articleId in downloadingIds
    val downloadFailed by viewModel.downloadFailed.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val blocks = rememberArticleBlocks(article)
    val (textSize, setTextSize) = rememberReaderTextSize()
    // the photo open full screen, if any, and where it was on screen
    var viewerImage by remember { mutableStateOf<Pair<String, Rect?>?>(null) }
    val haptics = LocalHapticFeedback.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextSizeMenu(selected = textSize, onSelect = setTextSize)
                    // save or unsave
                    if (article != null) {
                        IconButton(onClick = {
                            // haptic tap when it becomes saved, not when removed (like iOS)
                            if (!isSaved) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            viewModel.toggleSaved(article)
                        }) {
                            Icon(
                                if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (isSaved) "Remove from Saved" else "Save Article"
                            )
                        }
                    }
                    // spinner while downloading, remove when downloaded, download otherwise
                    if (article != null) {
                        DownloadButton(
                            isDownloading = isDownloading,
                            isDownloaded = isDownloaded,
                            onDownload = { viewModel.download(article) },
                            onRemoveDownload = { viewModel.removeDownload(article.id) }
                        )
                    }
                    // share, falling back to the site's home page like iOS
                    if (article != null) {
                        IconButton(onClick = { shareArticle(context, article) }) {
                            Icon(Icons.Filled.Share, contentDescription = "Share")
                        }
                    }
                }
            )
        }
    ) { inner ->
        if (article == null) return@Scaffold

        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 20.dp)
        ) {
            item { ArticleHeader(article) }
            if (blocks == null) {
                item {
                    Box(Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                items(blocks) { block ->
                    ArticleBlockView(block, textScale = textSize.scale, onImageTap = { url, bounds -> viewerImage = url to bounds })
                }
            }
            item { Spacer(Modifier.height(32.dp)) }
        }

        if (downloadFailed) {
            AlertDialog(
                onDismissRequest = viewModel::dismissDownloadError,
                confirmButton = { TextButton(onClick = viewModel::dismissDownloadError) { Text("OK") } },
                title = { Text("Couldn't Download") },
                text = {
                    Text("Some photos couldn't be downloaded. The text is still saved. Check your connection and try again.")
                }
            )
        }

        viewerImage?.let { (url, bounds) ->
            ImageViewer(url = url, sourceBounds = bounds, onDismiss = { viewerImage = null })
        }
    }
}
