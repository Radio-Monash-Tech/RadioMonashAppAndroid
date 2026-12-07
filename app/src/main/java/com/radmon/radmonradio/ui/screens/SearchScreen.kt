package com.radmon.radmonradio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.radmon.radmonradio.HistoryState
import com.radmon.radmonradio.JournalismViewModel
import com.radmon.radmonradio.RadioViewModel
import com.radmon.radmonradio.ScheduleViewModel
import com.radmon.radmonradio.data.model.Article
import com.radmon.radmonradio.data.model.PlayedTrack
import com.radmon.radmonradio.data.model.ShowSeries

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    scheduleViewModel: ScheduleViewModel,
    journalismViewModel: JournalismViewModel,
    radioViewModel: RadioViewModel,
    onShowSelected: (String) -> Unit,
    onOpenArticle: (String) -> Unit
) {
    val scheduleUiState by scheduleViewModel.uiState.collectAsStateWithLifecycle()
    val journalismUiState by journalismViewModel.uiState.collectAsStateWithLifecycle()
    val historyState by radioViewModel.historyState.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    val trimmed = query.trim()

    LaunchedEffect(Unit) {
        scheduleViewModel.loadIfNeeded()
        journalismViewModel.loadIfNeeded()
        radioViewModel.loadHistory(50)
    }

    // unique series matching title or host
    val matchedShows: List<ShowSeries> = if (trimmed.isEmpty()) emptyList() else
        scheduleUiState.shows
            .distinctBy { it.series.id }
            .map { it.series }
            .filter { series ->
                series.title.contains(trimmed, ignoreCase = true)
                    || series.hosts.any { it.contains(trimmed, ignoreCase = true) }
            }

    // articles matching title or author
    val matchedArticles: List<Article> = if (trimmed.isEmpty()) emptyList() else
        journalismUiState.articles.filter { article ->
            article.title.contains(trimmed, ignoreCase = true)
                || article.author.contains(trimmed, ignoreCase = true)
        }

    // recently played tracks matching title or artist
    val matchedTracks: List<PlayedTrack> = if (trimmed.isEmpty()) emptyList() else
        (historyState as? HistoryState.Success)?.tracks?.filter { track ->
            track.title.contains(trimmed, ignoreCase = true)
                || track.artist.contains(trimmed, ignoreCase = true)
        } ?: emptyList()

    val hasResults = matchedShows.isNotEmpty() || matchedArticles.isNotEmpty() || matchedTracks.isNotEmpty()

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Search") })
        }
    ) { innerPadding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = innerPadding.calculateTopPadding())
    ) {
        // search bar
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Shows, articles, tracks") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(28.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedBorderColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )

        when {
            trimmed.isEmpty() -> {
                // prompt state
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Search Radio Monash",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Find shows, articles, and recently played tracks.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            !hasResults -> {
                // no results
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No results for \"$trimmed\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(32.dp)
                    )
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (matchedShows.isNotEmpty()) {
                        item {
                            SectionHeader(text = "Shows", icon = { Icon(Icons.Filled.Tv, contentDescription = null, modifier = Modifier.size(16.dp)) })
                        }
                        items(matchedShows, key = { it.id }) { series ->
                            SearchResultRow(
                                title = series.title,
                                subtitle = series.hostLine,
                                onClick = { onShowSelected(series.id) }
                            )
                            HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                        }
                    }
                    if (matchedArticles.isNotEmpty()) {
                        item {
                            SectionHeader(text = "Articles", icon = { Icon(Icons.Filled.Newspaper, contentDescription = null, modifier = Modifier.size(16.dp)) })
                        }
                        items(matchedArticles, key = { it.id }) { article ->
                            SearchResultRow(
                                title = article.title,
                                subtitle = article.author,
                                onClick = { onOpenArticle(article.id) }
                            )
                            HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                        }
                    }
                    if (matchedTracks.isNotEmpty()) {
                        item {
                            SectionHeader(text = "Tracks Played", icon = { Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp)) })
                        }
                        items(matchedTracks, key = { it.title + it.artist }) { track ->
                            SearchResultRow(
                                title = track.title,
                                subtitle = track.artist,
                                onClick = {}
                            )
                            HorizontalDivider(modifier = Modifier.padding(start = 16.dp))
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun SectionHeader(text: String, icon: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
    ) {
        icon()
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SearchResultRow(
    title: String,
    subtitle: String?,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp, horizontal = 4.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
