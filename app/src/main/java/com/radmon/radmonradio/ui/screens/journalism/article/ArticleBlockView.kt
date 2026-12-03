/** Draws one parsed block of an article's body: paragraph, heading, quote, list item, or image. */
package com.radmon.radmonradio.ui.screens.journalism.article

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.radmon.radmonradio.util.html.ArticleBlock
import com.radmon.radmonradio.util.squarespaceSized

@Composable
fun ArticleBlockView(
    block: ArticleBlock,
    textScale: Float = 1f,
    // the photo's url and where it is on screen, for the zoom animation
    onImageTap: (String, Rect?) -> Unit = { _, _ -> }
) {
    val cs = MaterialTheme.colorScheme
    // the reader's chosen text size, applied to every size in the body
    val s = { size: TextUnit -> size * textScale }
    when (block) {
        is ArticleBlock.Paragraph ->
            Text(
                block.text,
                color = cs.onSurface,
                fontFamily = FontFamily.Serif,
                fontSize = s(17.sp),
                lineHeight = s(26.sp),
                modifier = Modifier.padding(bottom = 16.dp)
            )
        is ArticleBlock.Heading -> {
            val (fontSize, lineHeight) = headingSizes(block.level)
            Text(
                block.text,
                color = cs.onSurface,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = s(fontSize),
                lineHeight = s(lineHeight),
                modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
            )
        }
        is ArticleBlock.Quote ->
            Row(modifier = Modifier.padding(bottom = 16.dp).height(IntrinsicSize.Min)) {
                Box(
                    Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .background(cs.primary)
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    block.text,
                    color = cs.onSurface,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = s(19.sp),
                    lineHeight = s(26.sp)
                )
            }
        is ArticleBlock.ListItem ->
            Row(modifier = Modifier.padding(bottom = 8.dp)) {
                Text(
                    block.marker,
                    color = cs.onSurface,
                    fontFamily = FontFamily.Serif,
                    fontSize = s(17.sp),
                    lineHeight = s(26.sp),
                    modifier = Modifier.width(28.dp * textScale)
                )
                Text(
                    block.text,
                    color = cs.onSurface,
                    fontFamily = FontFamily.Serif,
                    fontSize = s(17.sp),
                    lineHeight = s(26.sp)
                )
            }
        is ArticleBlock.Image ->
            Column(modifier = Modifier.padding(bottom = 16.dp)) {
                ArticleImage(url = block.url, onImageTap = onImageTap)
                block.caption?.let { caption ->
                    // long captions are really body text, short ones are small and grey (like iOS)
                    if (caption.length > LONG_CAPTION_LENGTH) {
                        Text(
                            caption,
                            color = cs.onSurface,
                            fontFamily = FontFamily.Serif,
                            fontSize = s(17.sp),
                            lineHeight = s(26.sp),
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    } else {
                        Text(
                            caption,
                            color = cs.onSurfaceVariant,
                            fontSize = s(13.sp),
                            lineHeight = s(18.sp),
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
    }
}

// captions longer than this are shown as body text
private const val LONG_CAPTION_LENGTH = 140

// a body photo at its real shape, nothing cropped (like iOS's scaledToFit).
@Composable
private fun ArticleImage(url: String, onImageTap: (String, Rect?) -> Unit) {
    val view = LocalView.current
    // where the photo is on screen; only read when tapped, so updating it doesn't redraw anything
    var screenBounds by remember { mutableStateOf<Rect?>(null) }
    // the photo's width / height, known once it has loaded
    var aspectRatio by remember(url) { mutableStateOf<Float?>(null) }
    AsyncImage(
        model = url.squarespaceSized(1000),
        contentDescription = "Image",
        // the box matches the photo's shape, so this fills it without cutting anything off
        contentScale = ContentScale.Crop,
        onSuccess = { state ->
            val size = state.painter.intrinsicSize
            if (size.width > 0f && size.height > 0f) aspectRatio = size.width / size.height
        },
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio ?: (16f / 9f))
            .clip(RoundedCornerShape(8.dp))
            .then(if (aspectRatio == null) Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh) else Modifier)
            // opens the photo full screen
            .onGloballyPositioned { screenBounds = it.boundsOnScreen(view) }
            .clickable(onClickLabel = "Open the image full screen") { onImageTap(url, screenBounds) }
    )
}

// level 1 is the biggest
private fun headingSizes(level: Int): Pair<TextUnit, TextUnit> = when (level) {
    1 -> 24.sp to 30.sp
    2 -> 21.sp to 27.sp
    else -> 18.sp to 24.sp
}
