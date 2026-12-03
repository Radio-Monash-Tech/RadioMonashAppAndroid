/** Full-screen photo from an article, with pinch, pan and double-tap zoom (mirrors iOS's ImageViewer). */
package com.radmon.radmonradio.ui.screens.journalism.article

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.request.ImageRequest
import com.radmon.radmonradio.util.squarespaceSized
import me.saket.telephoto.zoomable.coil.ZoomableAsyncImage

@Composable
fun ImageViewer(url: String, onDismiss: () -> Unit) {
    // close button visible; a single tap shows or hides it
    var showsControls by remember { mutableStateOf(true) }
    val context = LocalContext.current
    // true once the sharp image has failed and we've switched to the 1000px one
    var useFallback by remember(url) { mutableStateOf(false) }
    // true once both sizes have failed
    var loadFailed by remember(url) { mutableStateOf(false) }
    // the sharp 2500px image, showing the 1000px one the article already loaded until it arrives.
    val request = remember(url, useFallback) {
        // added 1000px image as a fallback
        val fallbackUrl = url.squarespaceSized(1000)
        ImageRequest.Builder(context)
            .data(if (useFallback) fallbackUrl else url.squarespaceSized(2500))
            .placeholderMemoryCacheKey(fallbackUrl)
            .crossfade(true)
            .listener(onError = { _, _ ->
                if (!useFallback) useFallback = true else loadFailed = true
            })
            .build()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (loadFailed) {
                // neither size loaded
                Icon(
                    Icons.Outlined.Image,
                    contentDescription = "Image couldn't load",
                    tint = Color.Gray,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(48.dp)
                )
            } else {
                ZoomableAsyncImage(
                    model = request,
                    contentDescription = "Image",
                    modifier = Modifier.fillMaxSize(),
                    onClick = { showsControls = !showsControls }
                )
            }

            // close button in the top right
            AnimatedVisibility(
                visible = showsControls,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .safeDrawingPadding()
                    .padding(top = 8.dp, end = 16.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                }
            }
        }
    }
}
