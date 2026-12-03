/** Grey placeholder cards shown while the first articles load (mirrors iOS's redacted placeholders). */
package com.radmon.radmonradio.ui.screens.journalism

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// one lead card then four rows, like iOS
private const val PLACEHOLDER_ROWS = 4

/** The whole loading placeholder: a lead card and a few rows, gently pulsing. */
@Composable
fun JournalismSkeleton() {
    // slow fade in and out so it reads as "loading"
    val pulse by rememberInfiniteTransition(label = "skeleton").animateFloat(
        initialValue = 1f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "skeletonAlpha"
    )
    Column(
        Modifier
            .alpha(pulse)
            // talkback reads one "loading" instead of empty shapes
            .semantics { contentDescription = "Loading articles" }
    ) {
        LeadCardSkeleton(Modifier.padding(horizontal = 16.dp))
        Box(Modifier.height(8.dp))
        repeat(PLACEHOLDER_ROWS) { ArticleRowSkeleton() }
    }
}

// same shape as LeadCard: photo, topic, two-line title, excerpt, byline
@Composable
private fun LeadCardSkeleton(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainer
    ) {
        Column {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .background(cs.surfaceContainerHigh)
            )
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Bar(width = 80.dp, height = 10.dp)
                Bar(fraction = 0.95f, height = 20.dp)
                Bar(fraction = 0.7f, height = 20.dp)
                Bar(fraction = 1f, height = 12.dp)
                Bar(fraction = 0.85f, height = 12.dp)
                Bar(width = 140.dp, height = 10.dp, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

// same shape as ArticleRow: topic, two-line title, byline, 72dp thumbnail
@Composable
private fun ArticleRowSkeleton() {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Bar(width = 64.dp, height = 10.dp)
            Bar(fraction = 1f, height = 14.dp)
            Bar(fraction = 0.6f, height = 14.dp)
            Bar(width = 120.dp, height = 10.dp)
        }
        Box(
            Modifier
                .size(72.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp))
        )
    }
}

// a grey rounded bar standing in for a line of text
@Composable
private fun Bar(
    height: Dp,
    modifier: Modifier = Modifier,
    width: Dp? = null,
    fraction: Float = 1f
) {
    Box(
        modifier
            .then(if (width != null) Modifier.size(width, height) else Modifier.fillMaxWidth(fraction).height(height))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(4.dp))
    )
}
