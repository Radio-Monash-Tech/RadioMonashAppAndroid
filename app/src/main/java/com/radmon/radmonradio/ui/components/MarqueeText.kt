/** One line of text that scrolls when it's too wide to fit */
package com.radmon.radmonradio.ui.components

import android.provider.Settings
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// space between the end of the text and the next copy
private val Gap = 36.dp
// scroll speed per second
private val Speed = 30.dp
// pause at the start of each loop so the beginning can be read
private const val PAUSE_MILLIS = 2_500
// room at each end where the text fades out; it sits just outside the line
private val EdgeInset = 10.dp

@Composable
fun MarqueeText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    alignment: Alignment.Horizontal = Alignment.Start,
) {
    val context = LocalContext.current
    // "Remove animations" in accessibility settings sets this scale to 0
    val reduceMotion = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }

    // centred or end-aligned text needs the full width to align within; start-aligned text
    // hugs its content so whatever sits beside it (like a badge) stays next to it
    val width = if (alignment == Alignment.Start) Modifier else Modifier.fillMaxWidth()
    Column(modifier.then(width), horizontalAlignment = alignment) {
        if (reduceMotion) {
            Text(
                text = text,
                style = style,
                color = color,
                fontWeight = fontWeight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            // restart the loop when the song changes
            key(text) {
                Text(
                    text = text,
                    style = style,
                    color = color,
                    fontWeight = fontWeight,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .bleed(EdgeInset)
                        .edgeFade(EdgeInset)
                        .basicMarquee(
                            iterations = Int.MAX_VALUE,
                            initialDelayMillis = PAUSE_MILLIS,
                            repeatDelayMillis = PAUSE_MILLIS,
                            // the padding on both copies adds 2 insets to the visible gap
                            spacing = MarqueeSpacing(Gap - EdgeInset * 2),
                            velocity = Speed,
                        )
                        .padding(horizontal = EdgeInset),
                )
            }
        }
    }
}

// lets the content spill [inset] past each side, so the fade sits just outside the line
private fun Modifier.bleed(inset: Dp) = layout { measurable, constraints ->
    val px = inset.roundToPx()
    val maxWidth = if (constraints.hasBoundedWidth) constraints.maxWidth + px * 2 else Constraints.Infinity
    val placeable = measurable.measure(constraints.copy(minWidth = 0, maxWidth = maxWidth))
    val width = (placeable.width - px * 2).coerceIn(constraints.minWidth, constraints.maxWidth)
    layout(width, placeable.height) { placeable.place(-px, 0) }
}

// fades the content out over [inset] at both edges
private fun Modifier.edgeFade(inset: Dp) = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val w = inset.toPx()
        drawRect(
            brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = w),
            size = Size(w, size.height),
            blendMode = BlendMode.DstIn,
        )
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(Color.Black, Color.Transparent),
                startX = size.width - w,
                endX = size.width,
            ),
            topLeft = Offset(size.width - w, 0f),
            size = Size(w, size.height),
            blendMode = BlendMode.DstIn,
        )
    }
