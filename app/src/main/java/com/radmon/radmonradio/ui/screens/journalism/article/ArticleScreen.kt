/** The article reader screen: finds the article, parses its body, and lays out the reader. */
package com.radmon.radmonradio.ui.screens.journalism.article

import android.content.Intent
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.radmon.radmonradio.JournalismViewModel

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
    val isSaved = savedArticles.any { it.article.id == articleId }
    val context = LocalContext.current
    val blocks = rememberArticleBlocks(article)
    val (textSize, setTextSize) = rememberReaderTextSize()
    // the photo open full screen, if any
    var viewerUrl by remember { mutableStateOf<String?>(null) }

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
                        IconButton(onClick = { viewModel.toggleSaved(article) }) {
                            Icon(
                                if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (isSaved) "Remove from Saved" else "Save Article"
                            )
                        }
                    }
                    if (article?.webUrl != null) {
                        IconButton(onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, article.webUrl)
                            }
                            context.startActivity(Intent.createChooser(intent, null))
                        }) {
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
                    ArticleBlockView(block, textScale = textSize.scale, onImageTap = { viewerUrl = it })
                }
            }
            item { Spacer(Modifier.height(32.dp)) }
        }

        viewerUrl?.let { url ->
            ImageViewer(url = url, onDismiss = { viewerUrl = null })
        }
    }
}
