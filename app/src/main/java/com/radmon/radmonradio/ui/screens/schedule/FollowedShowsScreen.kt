/** The shows the user follows, with when each is next on (mirrors iOS's FollowedShowsView). */
package com.radmon.radmonradio.ui.screens.schedule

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
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import com.radmon.radmonradio.ui.components.MarqueeText
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.radmon.radmonradio.ScheduleViewModel
import com.radmon.radmonradio.SchedulePhase
import com.radmon.radmonradio.data.model.ShowSeries
import com.radmon.radmonradio.util.MelbourneTime
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FollowedShowsScreen(
    viewModel: ScheduleViewModel,
    onOpenShow: (String) -> Unit,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val now by viewModel.now.collectAsStateWithLifecycle()
    val followed = uiState.followedIds
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) { viewModel.loadIfNeeded() }

    // followed shows that are on this week's schedule, in schedule order
    val shows: List<ShowSeries> = remember(uiState.shows, followed) {
        uiState.shows.map { it.series }.distinctBy { it.id }.filter { it.id in followed }
    }
    // followed shows that aren't on this week
    val offScheduleCount = followed.size - shows.size

    // unfollowing also cancels its reminders; Undo follows it again
    fun unfollow(series: ShowSeries) {
        viewModel.toggleFollow(series.id)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Unfollowed ${series.title}",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.toggleFollow(series.id)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Followed Shows") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { inner ->
        if (followed.isEmpty()) {
            EmptyFollowed(Modifier.padding(inner))
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(inner)) {
                items(shows, key = { it.id }) { series ->
                    // the next time it's on, or the slot on air now
                    val next = uiState.shows.firstOrNull { it.series.id == series.id && it.end.isAfter(now) }
                    FollowedRow(
                        title = series.title,
                        next = next?.let { "Next: ${it.dayLabel}, ${MelbourneTime.clock(it.start)}" },
                        onClick = { onOpenShow(series.id) },
                        onUnfollow = { unfollow(series) }
                    )
                    HorizontalDivider(Modifier.padding(start = 20.dp))
                }
                if (uiState.phase == SchedulePhase.Loaded && offScheduleCount > 0) {
                    item {
                        Text(
                            if (offScheduleCount == 1) "1 followed show isn't on this week's schedule."
                            else "$offScheduleCount followed shows aren't on this week's schedule.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

// swipe left to unfollow, like iOS's swipe to delete
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FollowedRow(title: String, next: String?, onClick: () -> Unit, onUnfollow: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val dismissState = rememberSwipeToDismissBoxState()
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        onDismiss = { value -> if (value == SwipeToDismissBoxValue.EndToStart) onUnfollow() },
        backgroundContent = {
            Row(
                Modifier
                    .fillMaxSize()
                    .background(cs.error)
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.NotificationsOff, contentDescription = null, tint = cs.onError)
            }
        }
    ) {
        Surface(
            onClick = onClick,
            color = cs.background,
            modifier = Modifier
                .fillMaxWidth()
                // TalkBack reads the row as one item, with Unfollow as an action
                .semantics(mergeDescendants = true) {
                    customActions = listOf(CustomAccessibilityAction("Unfollow") { onUnfollow(); true })
                }
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                MarqueeText(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
                if (next != null) {
                    MarqueeText(
                        next,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyFollowed(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.Notifications, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(12.dp))
            Text("No Followed Shows", color = cs.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Text(
                "Follow a show from the Schedule and it will appear here, with a reminder before it goes to air.",
                color = cs.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
