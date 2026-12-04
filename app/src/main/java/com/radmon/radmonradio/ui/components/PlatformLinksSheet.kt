package com.radmon.radmonradio.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.radmon.radmonradio.R
import com.radmon.radmonradio.SongFinderState
import com.radmon.radmonradio.ui.theme.LocalIsDarkTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlatformLinksBottomSheet(
    state: SongFinderState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val query = state.query ?: return
    val context = LocalContext.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Listen on",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = query.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                textAlign = TextAlign.Center
            )
            Text(
                text = query.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 176.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                when (state) {
                    is SongFinderState.Loading -> CircularProgressIndicator(Modifier.padding(top = 48.dp))
                    is SongFinderState.Found -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // opens the Apple Music app if installed, otherwise its web page
                        PlatformRow(
                            title = "Apple Music",
                            onClick = {
                                openUrl(context, state.track.trackViewUrl)
                                onDismiss()
                            }
                        ) {
                            AppleMusicLogo(48.dp)
                        }
                        // opens song.link in the app; its links still open other apps
                        PlatformRow(
                            title = "Other platforms",
                            subtitle = "Spotify, YouTube Music, Deezer and more",
                            onClick = { openInApp(context, state.track.songLinkUrl) }
                        ) {
                            OtherPlatformsBadge()
                        }
                    }
                    is SongFinderState.NotFound -> Unavailable(
                        icon = Icons.AutoMirrored.Filled.QueueMusic,
                        title = "Not on Streaming Services",
                        description = "Local and student tracks often aren't released online."
                    )
                    is SongFinderState.Failed -> Unavailable(
                        icon = Icons.Default.WifiOff,
                        title = "Couldn't Load Links",
                        description = "Check your connection and try again.",
                        action = { TextButton(onClick = onRetry) { Text("Try Again") } }
                    )
                    SongFinderState.Idle -> Unit
                }
            }
        }
    }
}

// ---- Platform row ----

/** One service: icon, name, optional subtitle and a chevron. */
@Composable
private fun PlatformRow(
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // the text already names the service
        Box(Modifier.size(48.dp).clearAndSetSemantics {}, contentAlignment = Alignment.Center) { icon() }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
        )
    }
}

// ---- Other platforms badge ----

/** 2x2 grid of logos, since song.link has no icon of its own. */
@Composable
private fun OtherPlatformsBadge() {
    val cell = 22.dp
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            BrandLogo(R.drawable.platform_spotify, Color(0xFF1DB954), cell)
            BrandLogo(R.drawable.platform_deezer, Color(0xFFA238FF), cell)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            BrandLogo(R.drawable.platform_bandcamp, Color(0xFF1DA1C2), cell)
            Box(
                modifier = Modifier
                    .size(cell)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.MoreHoriz,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.size(cell * 0.75f)
                )
            }
        }
    }
}

/** A brand glyph (white in the drawable) on its brand-coloured circle. */
@Composable
private fun BrandLogo(
    drawable: Int,
    color: Color,
    size: Dp,
    glyphColor: Color = Color.White,
    border: Color? = null
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
            .then(if (border != null) Modifier.border(1.dp, border, CircleShape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painterResource(drawable),
            contentDescription = null,
            colorFilter = ColorFilter.tint(glyphColor),
            modifier = Modifier.size(size * 0.58f)
        )
    }
}

@Composable
private fun AppleMusicLogo(size: Dp) {
    val dark = LocalIsDarkTheme.current
    BrandLogo(
        drawable = R.drawable.platform_apple_music,
        color = if (dark) Color.Black else Color.White,
        size = size,
        glyphColor = if (dark) Color.White else Color.Black,
        border = MaterialTheme.colorScheme.outlineVariant
    )
}

// ---- Empty states ----

/** Like iOS's ContentUnavailableView: icon, title, description and an optional action. */
@Composable
private fun Unavailable(
    icon: ImageVector,
    title: String,
    description: String,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$title. $description" },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Spacer(Modifier.height(4.dp))
        Text(
            description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        action?.invoke()
    }
}

// ---- Opening links ----

/** Hands the link to whichever app claims it (Apple Music), or the browser. */
private fun openUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
    }
}

private fun openInApp(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        putExtras(Bundle().apply { putBinder("android.support.customtabs.extra.SESSION", null) })
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
    }
}
