package com.radmon.radmonradio.ui.screens.live

import com.radmon.radmonradio.ui.theme.LocalHighContrast
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

/** Full-screen backdrop: the page background with the current artwork blurred and faded into it; solid with increased contrast. */
@Composable
internal fun ArtworkBackgroundLayer(artworkUrl: String) {
    val background = MaterialTheme.colorScheme.background
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
    ) {
        // a blur behind text costs contrast, so keep it solid
        if (LocalHighContrast.current) return@Box
        AsyncImage(
            model = artworkUrl,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .blur(100.dp)
                .scale(1.2f),
            contentScale = ContentScale.Crop,
            alpha = 0.3f
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            background.copy(alpha = 0.7f),
                            background.copy(alpha = 0.4f),
                            background.copy(alpha = 0.8f)
                        )
                    )
                )
        )
    }
}
