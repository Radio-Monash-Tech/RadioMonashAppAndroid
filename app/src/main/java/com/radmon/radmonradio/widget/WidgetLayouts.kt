/** The three layouts, picked by the widget's size; mirror iOS's SmallRadioView, MediumRadioView and LargeRadioView. */
package com.radmon.radmonradio.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.unit.ColorProvider
import com.radmon.radmonradio.R

// the widget's own shape and background; Android 12+ rounds it to the launcher's radius
private fun GlanceModifier.widgetSurface(colors: WidgetColors): GlanceModifier =
    fillMaxSize()
        .appWidgetBackground()
        .cornerRadius(R.dimen.widget_corner_radius)
        .background(colors.background)
        .clickable(openApp())

// MARK: - Small

/** The cover fills the widget, with the title over a dark fade. */
@Composable
internal fun SmallRadioWidget(state: RadioWidgetState, colors: WidgetColors) {
    val content = state.content
    Box(modifier = GlanceModifier.widgetSurface(colors)) {
        Cover(state, GlanceModifier.fillMaxSize())
        // keeps white text readable on any cover: the bottom 62% of the widget
        Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
            Image(
                provider = ImageProvider(R.drawable.widget_scrim),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = GlanceModifier.fillMaxWidth().height(LocalSize.current.height * 0.62f)
            )
        }
        Column(modifier = GlanceModifier.fillMaxSize().padding(12.dp)) {
            Row(modifier = GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                PlayButton(state, colors)
            }
            Spacer(GlanceModifier.defaultWeight())
            if (content.isOnAir) {
                LiveLabel(colors, onImage = true)
                Spacer(GlanceModifier.height(2.dp))
            }
            WidgetText(content.title, White, 15.sp, FontWeight.Medium)
            content.subtitle?.let { WidgetText(it, WhiteSecondary, 13.sp) }
        }
    }
}

private val WhiteSecondary = ColorProvider(Color.White.copy(alpha = 0.82f))

// MARK: - Medium

/** Cover on the left, title and buttons on the right. */
@Composable
internal fun MediumRadioWidget(state: RadioWidgetState, colors: WidgetColors) {
    val context = LocalContext.current
    val size = LocalSize.current
    val content = state.content
    val inner = size.height - WIDGET_PADDING * 2
    // on a short widget the labels go first, so the title and buttons always fit
    val showsStationLabel = content.isOnAir && inner >= 108.dp
    val showsOnAirLine = content.isOnAir && inner >= 132.dp
    // square, as tall as the widget allows without squeezing the text beside it
    val cover = min(inner, (size.width - WIDGET_PADDING * 2) * 0.42f)

    Row(
        modifier = GlanceModifier.widgetSurface(colors).padding(WIDGET_PADDING),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Cover(state, GlanceModifier.size(cover), corner = COVER_CORNER)
        Spacer(GlanceModifier.width(14.dp))
        // as tall as the cover, so the title lines up with its top and the buttons with its bottom
        Column(modifier = GlanceModifier.defaultWeight().height(cover)) {
            if (showsStationLabel) {
                StationLabel(colors)
            }
            if (showsOnAirLine) {
                Spacer(GlanceModifier.height(6.dp))
                // the title is already the show
                WidgetText(context.getString(R.string.widget_on_air_now), colors.onSurfaceVariant, 12.sp, FontWeight.Medium)
            }
            if (showsStationLabel) {
                Spacer(GlanceModifier.height(2.dp))
            }
            WidgetText(content.title, colors.onSurface, 16.sp, FontWeight.Medium)
            content.subtitle?.let { WidgetText(it, colors.onSurfaceVariant, 14.sp) }

            Spacer(GlanceModifier.defaultWeight())

            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Buttons(state, colors)
                Spacer(GlanceModifier.defaultWeight())
                untilText(context, content)?.let { WidgetText(it, colors.outline, 12.sp, FontWeight.Medium) }
            }
        }
    }
}

// MARK: - Large

/** The medium layout, plus when the show ends and the rest of today. */
@Composable
internal fun LargeRadioWidget(state: RadioWidgetState, colors: WidgetColors) {
    val context = LocalContext.current
    val content = state.content
    val upNext = upNext(content, LocalSize.current.height)

    Column(modifier = GlanceModifier.widgetSurface(colors).padding(WIDGET_PADDING)) {
        if (content.isOnAir) {
            StationLabel(colors)
            Spacer(GlanceModifier.height(12.dp))
        }

        Row(modifier = GlanceModifier.fillMaxWidth()) {
            Cover(state, GlanceModifier.size(LARGE_COVER), corner = COVER_CORNER)
            Spacer(GlanceModifier.width(14.dp))
            Column(modifier = GlanceModifier.defaultWeight().height(LARGE_COVER)) {
                WidgetText(content.title, colors.onSurface, 16.sp, FontWeight.Medium)
                content.subtitle?.let { WidgetText(it, colors.onSurfaceVariant, 14.sp) }
                Spacer(GlanceModifier.defaultWeight())
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Buttons(state, colors)
                }
            }
        }

        // the show's name and "until 10:00 am"
        if (content.isOnAir) {
            Spacer(GlanceModifier.height(14.dp))
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                WidgetText(
                    content.showName ?: content.title, colors.onSurface, 13.sp, FontWeight.Medium,
                    modifier = GlanceModifier.defaultWeight()
                )
                untilText(context, content)?.let {
                    Spacer(GlanceModifier.width(8.dp))
                    WidgetText(it, colors.outline, 12.sp, FontWeight.Medium)
                }
            }
        }

        Spacer(GlanceModifier.height(14.dp))
        Divider(colors)
        Spacer(GlanceModifier.height(10.dp))

        WidgetText(context.getString(R.string.widget_up_next), colors.onSurfaceVariant, 13.sp, FontWeight.Medium)
        Spacer(GlanceModifier.height(4.dp))

        if (upNext.isEmpty()) {
            WidgetText(context.getString(R.string.widget_no_more_shows), colors.outline, 13.sp)
        }
        upNext.forEachIndexed { index, show ->
            // a line between shows
            if (index > 0) {
                Divider(colors)
            }
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(UP_NEXT_ROW),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WidgetText(
                    clockText(context, show.startMillis), colors.onSurface, 14.sp, FontWeight.Medium,
                    modifier = GlanceModifier.width(72.dp)
                )
                Column(modifier = GlanceModifier.defaultWeight()) {
                    WidgetText(show.title, colors.onSurface, 14.sp, FontWeight.Medium)
                    show.hosts?.let { WidgetText(it, colors.onSurfaceVariant, 12.sp) }
                }
                if (show.seriesId in state.followedIds) {
                    Spacer(GlanceModifier.width(8.dp))
                    Image(
                        provider = ImageProvider(R.drawable.ic_widget_notifications),
                        contentDescription = context.getString(R.string.widget_following),
                        colorFilter = ColorFilter.tint(colors.primary),
                        modifier = GlanceModifier.size(18.dp)
                    )
                }
            }
        }
    }
}

// the next shows that haven't started: up to three, fewer on a shorter widget
private fun upNext(content: WidgetContent, height: Dp): List<UpcomingShow> {
    // everything above the list: padding, cover row, divider and heading, plus the two show lines when on air
    val above = if (content.isOnAir) 233.dp else 175.dp
    val rows = ((height - above) / UP_NEXT_ROW).toInt().coerceIn(1, 3)
    val now = System.currentTimeMillis()
    return content.upNext.filter { it.startMillis > now }.take(rows)
}

// MARK: - Parts

private val COVER_CORNER = 14.dp
private val LARGE_COVER = 96.dp
private val UP_NEXT_ROW = 45.dp

@Composable
private fun Buttons(state: RadioWidgetState, colors: WidgetColors) {
    PlayButton(state, colors)
    if (state.content.likeArtist != null) {
        Spacer(GlanceModifier.width(8.dp))
        LikeButton(state, colors)
    }
}

@Composable
private fun Divider(colors: WidgetColors) {
    Spacer(GlanceModifier.fillMaxWidth().height(1.dp).background(colors.divider))
}
