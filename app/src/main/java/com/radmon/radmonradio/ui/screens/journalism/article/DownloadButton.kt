/** Reader top-bar button: download photos for offline, a spinner while downloading, or remove the download. */
package com.radmon.radmonradio.ui.screens.journalism.article

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun DownloadButton(
    isDownloading: Boolean,
    isDownloaded: Boolean,
    onDownload: () -> Unit,
    onRemoveDownload: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    // haptic tap when a download finishes, not when it's removed (like iOS)
    var wasDownloaded by remember { mutableStateOf(isDownloaded) }
    LaunchedEffect(isDownloaded) {
        if (isDownloaded && !wasDownloaded) haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        wasDownloaded = isDownloaded
    }

    when {
        isDownloading ->
            // same size as an icon button so the bar doesn't jump
            Box(
                Modifier
                    .size(48.dp)
                    .semantics { contentDescription = "Downloading" },
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            }
        isDownloaded ->
            IconButton(onClick = onRemoveDownload) {
                Icon(Icons.Filled.DownloadForOffline, contentDescription = "Remove Download")
            }
        else ->
            IconButton(onClick = onDownload) {
                Icon(Icons.Outlined.DownloadForOffline, contentDescription = "Download for Offline")
            }
    }
}
