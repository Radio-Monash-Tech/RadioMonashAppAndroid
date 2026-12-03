package com.radmon.radmonradio.ui.components

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.Duration
import java.time.Instant

/**
 * "Offline · Updated 3 hours ago", shown above a saved copy of the schedule or articles; mirrors iOS's OfflineNote.
 */
@Composable
fun OfflineNote(savedAt: Instant, modifier: Modifier = Modifier) {
    val updated = relativeTime(savedAt)
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier
            .fillMaxWidth()
            // a clearer sentence for TalkBack, as iOS gives VoiceOver
            .clearAndSetSemantics { contentDescription = "Offline. Showing what was saved $updated" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Filled.WifiOff,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "Offline · Updated $updated",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = color
        )
    }
}

/** "now", "5 minutes ago", "3 hours ago", "yesterday", "4 days ago": like iOS's named relative format. */
private fun relativeTime(savedAt: Instant, now: Instant = Instant.now()): String {
    val elapsed = Duration.between(savedAt, now)
    return when {
        elapsed.toMinutes() < 1 -> "now"
        elapsed.toHours() in 24..47 -> "yesterday"
        else -> DateUtils.getRelativeTimeSpanString(
            savedAt.toEpochMilli(),
            now.toEpochMilli(),
            DateUtils.MINUTE_IN_MILLIS
        ).toString().lowercase()
    }
}
