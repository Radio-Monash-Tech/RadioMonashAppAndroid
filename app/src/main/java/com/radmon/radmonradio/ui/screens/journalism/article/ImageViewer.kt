/** Full-screen photo from an article, with pinch, pan and double-tap zoom (mirrors iOS's ImageViewer). */
package com.radmon.radmonradio.ui.screens.journalism.article

import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.util.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.request.ImageRequest
import com.radmon.radmonradio.util.squarespaceSized
import kotlinx.coroutines.launch
import me.saket.telephoto.zoomable.coil.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState

private const val OPEN_MILLIS = 300
private const val CLOSE_MILLIS = 250

@Composable
fun ImageViewer(url: String, sourceBounds: Rect?, onDismiss: () -> Unit) {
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

    // 0 = sitting in the article, 1 = full screen
    val progress = remember { Animatable(if (sourceBounds == null) 1f else 0f) }
    val zoomState = rememberZoomableImageState(rememberZoomableState())
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    // where the viewer is on screen, to line the photo up with sourceBounds
    var viewerBounds by remember { mutableStateOf<Rect?>(null) }
    val view = LocalView.current

    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(OPEN_MILLIS, easing = FastOutSlowInEasing))
    }

    // un-zoom and shrink back into the article, then go away
    val close: () -> Unit = {
        if (!closing) {
            closing = true
            scope.launch {
                launch { zoomState.zoomableState.resetZoom() }
                progress.animateTo(0f, tween(CLOSE_MILLIS, easing = FastOutSlowInEasing))
                onDismiss()
            }
        }
    }

    Dialog(
        onDismissRequest = close,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { viewerBounds = it.boundsOnScreen(view) }
                // the black fades in as the photo grows
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = progress.value))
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
                    state = zoomState,
                    contentDescription = "Image",
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val from = sourceBounds
                            val viewer = viewerBounds
                            if (from == null || viewer == null || from.height <= 0f) return@graphicsLayer
                            // the photo fitted into the full-screen viewer
                            val photoAspect = from.width / from.height
                            val fittedWidth =
                                if (photoAspect > size.width / size.height) size.width else size.height * photoAspect
                            // shrink and move that onto where the photo sits in the article
                            val startScale = from.width / fittedWidth
                            val startX = from.center.x - viewer.center.x
                            val startY = from.center.y - viewer.center.y
                            val p = progress.value
                            scaleX = lerp(startScale, 1f, p)
                            scaleY = scaleX
                            translationX = lerp(startX, 0f, p)
                            translationY = lerp(startY, 0f, p)
                        },
                    onClick = { showsControls = !showsControls }
                )
            }

            // close button in the top right
            AnimatedVisibility(
                visible = showsControls && !closing,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .safeDrawingPadding()
                    .padding(top = 8.dp, end = 16.dp)
                    .graphicsLayer { alpha = progress.value }
            ) {
                IconButton(
                    onClick = close,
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
