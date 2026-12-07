/** Searches shows, articles and recently played tracks (mirrors iOS's SearchView). */
package com.radmon.radmonradio.ui.screens

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.radmon.radmonradio.JournalismViewModel
import com.radmon.radmonradio.RadioViewModel
import com.radmon.radmonradio.ScheduleViewModel
import com.radmon.radmonradio.data.model.Article
import com.radmon.radmonradio.data.model.PlayedTrack
import com.radmon.radmonradio.data.model.ShowSeries
import com.radmon.radmonradio.ui.screens.journalism.ArticleByline
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    modifier: Modifier = Modifier,
    radioViewModel: RadioViewModel,
    scheduleViewModel: ScheduleViewModel,
    journalismViewModel: JournalismViewModel,
    onOpenShow: (String) -> Unit,
    onOpenArticle: (String) -> Unit
) {
    // kept when coming back from a show or article
    var query by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val schedule by scheduleViewModel.uiState.collectAsStateWithLifecycle()
    val journalism by journalismViewModel.uiState.collectAsStateWithLifecycle()
    val history by radioViewModel.recentTracks.collectAsStateWithLifecycle()

    // load what's searched, all at the same time
    LaunchedEffect(Unit) {
        scheduleViewModel.loadIfNeeded()
        journalismViewModel.loadIfNeeded()
        radioViewModel.loadRecentTracks()
    }

    // the search without spaces at the ends
    val trimmed = query.trim()
    // shows whose title or a host matches
    val shows = remember(schedule.shows, trimmed) {
        schedule.shows.map { it.series }.distinctBy { it.id }.filter { series ->
            series.title.contains(trimmed, ignoreCase = true) || series.hosts.any { it.contains(trimmed, ignoreCase = true) }
        }
    }
    // articles whose title or author matches
    val articles = remember(journalism.articles, trimmed) {
        journalism.articles.filter { it.title.contains(trimmed, ignoreCase = true) || it.author.contains(trimmed, ignoreCase = true) }
    }
    // played songs whose title or artist matches
    val tracks = remember(history, trimmed) {
        history.filter { it.title.contains(trimmed, ignoreCase = true) || it.artist.contains(trimmed, ignoreCase = true) }
    }

    val background = MaterialTheme.colorScheme.surfaceContainerLowest
    Column(
        modifier
            .fillMaxSize()
            .background(background)
            // below the status bar, the same top inset the other tabs get from their Scaffold
            .windowInsetsPadding(ScaffoldDefaults.contentWindowInsets.only(WindowInsetsSides.Top))
            .imePadding()
    ) {
        SearchTitle()
        Box(Modifier.weight(1f)) {
            when {
                trimmed.isEmpty() -> Message(
                    icon = true,
                    title = "Search Radio Monash",
                    description = "Find shows, articles, and recently played tracks."
                )
                shows.isEmpty() && articles.isEmpty() && tracks.isEmpty() -> Message(
                    icon = true,
                    title = "No Results for “$trimmed”",
                    description = "Check the spelling or try a new search."
                )
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    if (shows.isNotEmpty()) section("Shows", shows) { series -> ShowRow(series) { onOpenShow(series.id) } }
                    if (articles.isNotEmpty()) section("Articles", articles) { article -> ArticleRow(article) { onOpenArticle(article.id) } }
                    if (tracks.isNotEmpty()) section("Tracks Played", tracks) { track -> TrackRow(track) }
                    item { Spacer(Modifier.height(12.dp)) }
                }
            }
        }
        // at the bottom, just above the tab bar (and above the keyboard while typing)
        SearchBarDefaults.InputField(
            query = query,
            onQueryChange = { query = it },
            onSearch = { focusManager.clearFocus() },
            expanded = false,
            onExpandedChange = {},
            placeholder = { Text("Shows, articles, tracks") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Close, contentDescription = "Clear search") }
                }
            },
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)
                .fillMaxWidth()
                .clip(SearchBarDefaults.inputFieldShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        )
    }
}

// "Search" in the same large title as the other tabs
@Composable
private fun SearchTitle() {
    Column(Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(16.dp))
        Text(
            "Search",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 28.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .semantics { heading() }
        )
        Spacer(Modifier.height(12.dp))
    }
}

// a grouped, rounded section with a header
private fun <T> LazyListScope.section(title: String, items: List<T>, row: @Composable (T) -> Unit) {
    item(key = "header-$title") {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(start = 32.dp, end = 32.dp, top = 20.dp, bottom = 6.dp)
                .semantics { heading() }
        )
    }
    items.forEachIndexed { index, value ->
        item {
            val shape = when {
                items.size == 1 -> RoundedCornerShape(12.dp)
                index == 0 -> RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                index == items.lastIndex -> RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
                else -> RoundedCornerShape(0.dp)
            }
            Column(
                Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                row(value)
                if (index != items.lastIndex) {
                    HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

// a row's content, with a chevron when it opens something
@Composable
private fun ResultRow(onClick: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), content = content)
        if (onClick != null) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ShowRow(series: ShowSeries, onClick: () -> Unit) {
    ResultRow(onClick) {
        Text(series.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        series.hostLine?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun ArticleRow(article: Article, onClick: () -> Unit) {
    ResultRow(onClick) {
        Text(article.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        ArticleByline(article, modifier = Modifier.padding(top = 4.dp))
    }
}

private val playedAtFormatter: DateTimeFormatter =
    DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withZone(ZoneId.systemDefault())

// "Artist · 9:41 pm" songs don't open anything
@Composable
private fun TrackRow(track: PlayedTrack) {
    ResultRow(onClick = null) {
        Text(track.title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(
            "${track.artist} · ${playedAtFormatter.format(track.playedAt.toInstant())}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

// the empty and no-results messages, centred
@Composable
private fun Message(icon: Boolean, title: String, description: String) {
    val cs = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (icon) Icon(Icons.Filled.Search, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(12.dp))
            Text(title, color = cs.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
            Text(
                description,
                color = cs.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
