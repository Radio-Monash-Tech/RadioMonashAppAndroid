/** Pieces shared by the small, medium and large widgets; mirrors iOS's WidgetComponents. */
package com.radmon.radmonradio.widget

import android.content.Context
import android.content.Intent
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.action.actionStartService
import androidx.glance.appwidget.cornerRadius
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.radmon.radmonradio.MainActivity
import com.radmon.radmonradio.R
import com.radmon.radmonradio.playback.PlaybackService
import java.util.Date

// MARK: - Sizes

/** Android's minimum touch target; iOS's buttons are 40pt. */
internal val BUTTON_SIZE = 48.dp
internal val WIDGET_PADDING = 16.dp

internal val White = ColorProvider(Color.White)

// MARK: - Text

@Composable
internal fun WidgetText(
    text: String,
    color: ColorProvider,
    size: TextUnit,
    weight: FontWeight = FontWeight.Normal,
    modifier: GlanceModifier = GlanceModifier
) {
    Text(
        text = text,
        modifier = modifier,
        style = TextStyle(color = color, fontSize = size, fontWeight = weight),
        maxLines = 1
    )
}

// MARK: - Labels

/** A dot and LIVE, only while a show is on. */
@Composable
internal fun LiveLabel(colors: WidgetColors, onImage: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            provider = ImageProvider(R.drawable.widget_circle),
            contentDescription = null,
            colorFilter = ColorFilter.tint(colors.primary),
            modifier = GlanceModifier.size(6.dp)
        )
        Spacer(GlanceModifier.width(5.dp))
        WidgetText(
            text = LocalContext.current.getString(R.string.status_live),
            color = if (onImage) White else colors.primary,
            size = 11.sp,
            weight = FontWeight.Bold
        )
    }
}

/** "LIVE · RADIO MONASH" */
@Composable
internal fun StationLabel(colors: WidgetColors) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        LiveLabel(colors)
        Spacer(GlanceModifier.width(6.dp))
        WidgetText(
            text = LocalContext.current.getString(R.string.widget_station_label),
            color = colors.onSurfaceVariant,
            size = 11.sp,
            weight = FontWeight.Bold
        )
    }
}

// MARK: - Cover

/** The song's cover if the app saved one, otherwise the station logo. */
@Composable
internal fun Cover(state: RadioWidgetState, modifier: GlanceModifier = GlanceModifier, corner: Dp = 0.dp) {
    Image(
        provider = state.artwork?.let { ImageProvider(it) } ?: ImageProvider(R.drawable.notification_logo),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = if (corner > 0.dp) modifier.cornerRadius(corner) else modifier
    )
}

// MARK: - Buttons

/** Starts or stops the stream through PlaybackService, so it works when the app isn't open. */
@Composable
internal fun PlayButton(state: RadioWidgetState, colors: WidgetColors) {
    val context = LocalContext.current
    CircleButton(
        icon = if (state.isPlaying) R.drawable.ic_custom_pause else R.drawable.ic_custom_play,
        description = context.getString(if (state.isPlaying) R.string.widget_pause else R.string.widget_play),
        iconSize = 26.dp,
        tint = colors.onPrimary,
        fill = colors.primary,
        onClick = actionStartService(
            Intent(context, PlaybackService::class.java).setAction(PlaybackService.ACTION_TOGGLE),
            isForegroundService = true
        )
    )
}

/** Likes the song on air; hidden when there isn't one to like (a show, or the default playlist). */
@Composable
internal fun LikeButton(state: RadioWidgetState, colors: WidgetColors) {
    val context = LocalContext.current
    CircleButton(
        icon = if (state.isLiked) R.drawable.ic_widget_favorite else R.drawable.ic_widget_favorite_border,
        description = context.getString(if (state.isLiked) R.string.widget_unlike else R.string.widget_like),
        iconSize = 22.dp,
        tint = if (state.isLiked) colors.primary else colors.onSurface,
        fill = colors.buttonFill,
        onClick = actionRunCallback<ToggleLikeAction>()
    )
}

@Composable
private fun CircleButton(
    icon: Int,
    description: String,
    iconSize: Dp,
    tint: ColorProvider,
    fill: ColorProvider,
    onClick: Action
) {
    Box(
        modifier = GlanceModifier.size(BUTTON_SIZE).clickable(onClick),
        contentAlignment = Alignment.Center
    ) {
        // a tinted shape instead of a rounded background, which only clips on Android 12+
        Image(
            provider = ImageProvider(R.drawable.widget_circle),
            contentDescription = null,
            colorFilter = ColorFilter.tint(fill),
            modifier = GlanceModifier.fillMaxSize()
        )
        Image(
            provider = ImageProvider(icon),
            contentDescription = description,
            colorFilter = ColorFilter.tint(tint),
            modifier = GlanceModifier.size(iconSize)
        )
    }
}

// MARK: - Actions and text helpers

/** Tapping anywhere else opens the app. */
internal fun openApp(): Action = actionStartActivity<MainActivity>()

/** "10:00 am" or "10:00", by the phone's 12 or 24 hour setting. */
internal fun clockText(context: Context, millis: Long): String =
    DateFormat.getTimeFormat(context).format(Date(millis))

/** "until 10:00 am", only while a show is on. */
internal fun untilText(context: Context, content: WidgetContent): String? {
    val end = content.showEndMillis?.takeIf { content.isOnAir } ?: return null
    return context.getString(R.string.widget_until, clockText(context, end))
}
