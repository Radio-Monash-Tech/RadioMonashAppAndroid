/** The home screen widget: what's on air now, with play and like; mirrors iOS's RadioHomeWidget. */
package com.radmon.radmonradio.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.provideContent
import com.radmon.radmonradio.settings.AppSettings

class RadioWidget : GlanceAppWidget() {
    // drawn for the size it actually has, so one widget covers iOS's small, medium and large
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        AppSettings.init(context)
        RadioWidgetUpdater.start(context)
        provideContent {
            val state by RadioWidgetUpdater.state.collectAsState()
            val appearance by AppSettings.appearance.collectAsState()
            val accent by AppSettings.accent.collectAsState()
            val increaseContrast by AppSettings.increaseContrast.collectAsState()
            val context = LocalContext.current
            val colors = remember(appearance, accent, increaseContrast) {
                widgetColors(context, appearance, accent, increaseContrast)
            }

            val size = LocalSize.current
            when {
                size.width < MEDIUM_MIN_WIDTH -> SmallRadioWidget(state, colors)
                size.height < LARGE_MIN_HEIGHT -> MediumRadioWidget(state, colors)
                else -> LargeRadioWidget(state, colors)
            }
        }
    }

    companion object {
        // narrower than this and the cover fills the widget, as in iOS's small
        private val MEDIUM_MIN_WIDTH = 250.dp
        // tall enough for the cover row and at least one "up next" show
        private val LARGE_MIN_HEIGHT = 270.dp
    }
}

class RadioWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RadioWidget()

    // every half hour and when a widget is added: "up next" moves on while the app is closed
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        RadioWidgetUpdater.refresh(context)
    }
}

/** The widget's like button; play goes straight to PlaybackService. */
class ToggleLikeAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        RadioWidgetUpdater.toggleLike(context)
    }
}
