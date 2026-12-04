/** Every song the user hearted, newest first (mirrors iOS's LikedSongsView). */
package com.radmon.radmonradio.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.radmon.radmonradio.RadioUiState
import com.radmon.radmonradio.RadioViewModel
import com.radmon.radmonradio.SongFinderState
import com.radmon.radmonradio.data.model.FavoriteTrack
import com.radmon.radmonradio.ui.components.PlatformLinksBottomSheet
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val likedDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("d MMM").withZone(ZoneId.systemDefault())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(onNavigateBack: () -> Unit, viewModel: RadioViewModel) {
    val favorites by viewModel.favorites.collectAsStateWithLifecycle(initialValue = emptyList())
    val tracks = remember(favorites) { favorites.sortedByDescending { it.likedAt } }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // removes the song, with Undo (Android's usual stand-in for iOS's confirm-free delete)
    fun unlike(track: FavoriteTrack) {
        viewModel.toggleFavorite(track)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Removed from Liked Songs",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.toggleFavorite(track)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Liked Songs") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { inner ->
        if (tracks.isEmpty()) {
            EmptyLiked(Modifier.padding(inner))
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(inner)) {
                items(tracks, key = { "${it.title}\u0000${it.artist}\u0000${it.likedAt}" }) { track ->
                    LikedSongRow(
                        track = track,
                        onShare = { viewModel.findSongPlatforms(track.title, track.artist) },
                        onDelete = { unlike(track) }
                    )
                    HorizontalDivider(Modifier.padding(start = 76.dp))
                }
            }
        }
    }

    // Share: where the song streams, the same sheet as the Live page's (iOS opens its song.link page)
    val songFinderState by viewModel.songFinderState.collectAsStateWithLifecycle()
    when (val state = songFinderState) {
        is SongFinderState.Loading,
        is SongFinderState.Success,
        is SongFinderState.Error -> PlatformLinksBottomSheet(
            songData = (state as? SongFinderState.Success)?.songData,
            isLoading = state is SongFinderState.Loading,
            error = (state as? SongFinderState.Error)?.message,
            onDismiss = { viewModel.dismissSongFinder() }
        )
        SongFinderState.Idle -> Unit
    }
}

// cover, title, artist, and the date it was liked; swipe left to delete, long-press for Share and Delete
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun LikedSongRow(track: FavoriteTrack, onShare: () -> Unit, onDelete: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val dismissState = rememberSwipeToDismissBoxState()
    var menuOpen by remember { mutableStateOf(false) }
    val likedOn = likedDateFormatter.format(Instant.ofEpochMilli(track.likedAt))

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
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
                Icon(Icons.Filled.Delete, contentDescription = null, tint = cs.onError)
            }
        }
    ) {
        Surface(color = cs.background, modifier = Modifier.fillMaxWidth()) {
            Box {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {},
                            onLongClick = { menuOpen = true },
                            onLongClickLabel = "Song options"
                        )
                        // TalkBack reads the row as one item, with Share and Delete as actions
                        .semantics(mergeDescendants = true) {
                            customActions = listOf(
                                CustomAccessibilityAction("Share") { onShare(); true },
                                CustomAccessibilityAction("Delete") { onDelete(); true }
                            )
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = track.artworkUrl ?: RadioUiState.DEFAULT_ARTWORK_URL,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(cs.surfaceContainerHigh)
                    )
                    Column(
                        Modifier
                            .weight(1f)
                            .padding(start = 12.dp, end = 8.dp)
                    ) {
                        Text(
                            track.title,
                            style = MaterialTheme.typography.bodyLarge,
                            color = cs.onSurface,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee()
                        )
                        Text(
                            track.artist,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee()
                        )
                    }
                    Text(
                        likedOn,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.outline
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Share") },
                        leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                        onClick = { menuOpen = false; onShare() }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = cs.error) },
                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = cs.error) },
                        onClick = { menuOpen = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyLiked(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.FavoriteBorder, contentDescription = null, tint = cs.onSurfaceVariant, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(12.dp))
            Text("No Liked Songs", color = cs.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Text(
                "Tap the heart on the Live player and the track will be saved here.",
                color = cs.onSurfaceVariant,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
