/** Listening time, chart, tiles, top shows and most-liked artists */
package com.radmon.radmonradio.ui.screens.statistics

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.radmon.radmonradio.data.model.FavoriteTrack
import com.radmon.radmonradio.data.model.ScheduledShow
import com.radmon.radmonradio.data.repository.ListeningStatsRepository
import com.radmon.radmonradio.util.MelbourneTime
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val PERIOD_KEY = "statisticsPeriod"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    likes: List<FavoriteTrack>,
    scheduledShows: List<ScheduledShow>,
    onOpenShow: (String) -> Unit,
    onOpenLikedSongs: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val repository = remember { ListeningStatsRepository.getInstance(context) }
    val segments by repository.segments.collectAsStateWithLifecycle(initialValue = null)
    val prefs = remember { context.getSharedPreferences("settings", Context.MODE_PRIVATE) }
    // remembered between visits, like iOS's @AppStorage
    var period by remember { mutableStateOf(StatsPeriod.fromKey(prefs.getString(PERIOD_KEY, null))) }
    var confirmingReset by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val background = MaterialTheme.colorScheme.surfaceContainerLowest

    Scaffold(
        containerColor = background,
        topBar = {
            TopAppBar(
                title = { Text("Listening Statistics") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = background)
            )
        }
    ) { inner ->
        val all = segments
        when {
            // still reading the saved listening
            all == null -> Unit
            all.isEmpty() -> EmptyStatistics(Modifier.padding(inner))
            else -> {
                // worked out fresh whenever the listening, likes or period change
                val stats = remember(all, likes, period) { ListeningStats(period, all, likes) }
                StatisticsContent(
                    stats = stats,
                    onPeriodChange = {
                        period = it
                        prefs.edit().putString(PERIOD_KEY, it.key).apply()
                    },
                    seriesIdFor = { show -> seriesIdFor(show, scheduledShows) },
                    onOpenShow = onOpenShow,
                    onOpenLikedSongs = onOpenLikedSongs,
                    onReset = { confirmingReset = true },
                    modifier = Modifier.padding(inner)
                )
            }
        }
    }

    if (confirmingReset) {
        AlertDialog(
            onDismissRequest = { confirmingReset = false },
            title = { Text("Reset listening statistics?") },
            text = { Text("All recorded listening time on this device will be deleted. Liked songs aren't affected.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmingReset = false
                    scope.launch { repository.reset() }
                }) { Text("Reset Statistics", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmingReset = false }) { Text("Cancel") }
            }
        )
    }
}

// the show's page; the schedule only has this week, so only shows on it can be opened
private fun seriesIdFor(show: ListeningStats.ShowTotal, scheduled: List<ScheduledShow>): String? {
    val series = scheduled.map { it.series }
    show.seriesId?.let { id -> series.firstOrNull { it.id == id }?.let { return it.id } }
    // no id recorded (or not on this week's schedule), match by name instead
    return series.firstOrNull { it.title.equals(show.name, ignoreCase = true) }?.id
}

@Composable
private fun StatisticsContent(
    stats: ListeningStats,
    onPeriodChange: (StatsPeriod) -> Unit,
    seriesIdFor: (ListeningStats.ShowTotal) -> String?,
    onOpenShow: (String) -> Unit,
    onOpenLikedSongs: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    // the bar the user picked; null means today. A new period starts on today's bar.
    var selectedBucket by rememberSaveable(stats.period) { mutableStateOf<Int?>(null) }
    val cs = MaterialTheme.colorScheme

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SingleChoiceSegmentedButtonRow(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 4.dp)
        ) {
            StatsPeriod.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option == stats.period,
                    onClick = { onPeriodChange(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, StatsPeriod.entries.size),
                    icon = {}
                ) { Text(option.label) }
            }
        }

        TotalListeningCard(stats, selection = selectedBucket ?: stats.currentBucket, onSelect = { selectedBucket = it })

        // two columns of small tiles
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile("${stats.sessions}", if (stats.sessions == 1) "Session" else "Sessions", Modifier.weight(1f))
            StatTile(formatListening(stats.averageSession), "Average session", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(if (stats.longestStreak == 1) "1 day" else "${stats.longestStreak} days", "Longest streak", Modifier.weight(1f))
            StatTile("${stats.songsLiked}", if (stats.songsLiked == 1) "Song liked" else "Songs liked", Modifier.weight(1f))
        }

        if (stats.topShows.isNotEmpty()) TopShowsCard(stats.topShows, seriesIdFor, onOpenShow)
        if (stats.topArtists.isNotEmpty()) MostLikedArtistsCard(stats.topArtists, onOpenLikedSongs)

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
                .padding(top = 4.dp)
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                "Tracked while the stream plays and stored only on this phone. Nothing is sent to Radio Monash.",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )
        }

        Text(
            "Reset statistics",
            color = cs.error,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardShape)
                .background(cs.surfaceContainerHigh)
                .clickable(onClick = onReset)
                .padding(16.dp)
        )
    }
}

// MARK: cards

private val CardShape = RoundedCornerShape(20.dp)

// the rounded card every statistics section uses (iOS's statsCard)
@Composable
private fun StatsCard(
    modifier: Modifier = Modifier,
    padding: Int = 20,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(padding.dp),
        content = content
    )
}

// a card title with something optional on the right
@Composable
private fun CardHeader(title: String, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        trailing()
    }
}

// the big card: total time, trend and the bar chart
@Composable
private fun TotalListeningCard(stats: ListeningStats, selection: Int, onSelect: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    StatsCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "TOTAL LISTENING",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 1.sp,
                color = cs.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(stats.periodLabel, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        }

        TotalTime(stats.total, Modifier.padding(top = 8.dp))

        stats.trend?.let { TrendLabel(it, stats, Modifier.padding(top = 6.dp)) }

        // a new chart per period, so the bars grow in again
        key(stats.period) {
            ListeningBarChart(
                buckets = stats.buckets,
                average = stats.average,
                selection = selection,
                onSelect = onSelect,
                modifier = Modifier.padding(top = 20.dp)
            )
        }
    }
}

// "6h 05m" in big numbers
@Composable
private fun TotalTime(seconds: Double, modifier: Modifier = Modifier) {
    val minutes = (seconds / 60).toInt()
    val hours = minutes / 60
    val big = TextStyle(fontSize = 60.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum", color = MaterialTheme.colorScheme.onSurface)
    val unit = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    val spoken = buildString {
        append("Total listening, ")
        if (hours > 0) append("$hours ${if (hours == 1) "hour" else "hours"}, ")
        append("${minutes % 60} ${if (minutes % 60 == 1) "minute" else "minutes"}")
    }
    Row(
        modifier.clearAndSetSemantics { contentDescription = spoken },
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("$hours", style = big, modifier = Modifier.alignByBaseline(), maxLines = 1)
        Text("h", style = unit, modifier = Modifier.alignByBaseline().padding(end = 10.dp))
        Text("%02d".format(minutes % 60), style = big, modifier = Modifier.alignByBaseline(), maxLines = 1)
        Text("m", style = unit, modifier = Modifier.alignByBaseline())
    }
}

// "↑ 1h 20m more than last week", in the accent colour when it went up
@Composable
private fun TrendLabel(trend: ListeningStats.Trend, stats: ListeningStats, modifier: Modifier = Modifier) {
    val last = "last ${stats.period.label.lowercase()}"
    val (icon, text, isUp) = when (trend) {
        is ListeningStats.Trend.More -> Triple(Icons.Filled.ArrowUpward, "${formatListening(trend.seconds)} more than $last", true)
        is ListeningStats.Trend.Less -> Triple(Icons.Filled.ArrowDownward, "${formatListening(trend.seconds)} less than $last", false)
        ListeningStats.Trend.Same -> Triple(null, "About the same as $last", false)
        is ListeningStats.Trend.StartedListening -> {
            val at = trend.at.atZone(MelbourneTime.zone)
            fun f(p: String) = DateTimeFormatter.ofPattern(p, Locale.ENGLISH).format(at)
            val started = when (stats.period) {
                StatsPeriod.WEEK -> "Since you started listening on ${f("EEEE")}"
                StatsPeriod.MONTH -> "Since you started listening on ${f("d MMMM")}"
                StatsPeriod.YEAR -> "Since you started listening in ${f("MMMM")}"
            }
            Triple(Icons.Filled.ArrowUpward, started, true)
        }
    }
    val color = if (isUp) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = color)
    }
}

// one number with a label under it
@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    StatsCard(modifier.clearAndSetSemantics { contentDescription = "$value $label" }) {
        Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun TopShowsCard(
    shows: List<ListeningStats.ShowTotal>,
    seriesIdFor: (ListeningStats.ShowTotal) -> String?,
    onOpenShow: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val top = shows.first().seconds.coerceAtLeast(1.0)
    StatsCard {
        CardHeader("Top shows")
        shows.forEachIndexed { rank, show ->
            val seriesId = seriesIdFor(show)
            // rank, name, time and a bar sized against the top show; only rows with a page are links
            Row(
                Modifier
                    .padding(top = 18.dp)
                    .fillMaxWidth()
                    .then(if (seriesId != null) Modifier.clickable { onOpenShow(seriesId) } else Modifier)
                    .clearAndSetSemantics { contentDescription = "${rank + 1}. ${show.name}, ${formatListening(show.seconds)}" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "${rank + 1}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.width(18.dp)
                )
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(show.name, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            formatListening(show.seconds),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                            color = cs.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    // grey track with the coloured bar on top
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(cs.surfaceContainerHighest)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth((show.seconds / top).toFloat().coerceIn(0f, 1f))
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (rank == 0) cs.primary else cs.primary.copy(alpha = 0.4f))
                        )
                    }
                }
                // hidden, not removed, so every row lines up
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = cs.outline,
                    modifier = Modifier
                        .size(18.dp)
                        .alpha(if (seriesId != null) 1f else 0f)
                )
            }
        }
    }
}

@Composable
private fun MostLikedArtistsCard(artists: List<ListeningStats.ArtistLikes>, onOpenLikedSongs: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    StatsCard {
        CardHeader("Most-liked artists") {
            Text(
                "Liked Songs",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onOpenLikedSongs)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
        artists.forEach { artist ->
            Row(
                Modifier
                    .padding(top = 14.dp)
                    .fillMaxWidth()
                    .clearAndSetSemantics { contentDescription = "${artist.name}, ${artist.count} liked" }
            ) {
                Text(artist.name, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(14.dp))
                Text("${artist.count} liked", color = cs.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun EmptyStatistics(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.BarChart, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(12.dp))
            Text("No Listening Yet", color = cs.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Text(
                "Your listening time and top shows will appear here once you've tuned in.",
                color = cs.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
            Text(
                "Statistics are calculated and stored only on this device.",
                color = cs.onSurfaceVariant,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}

