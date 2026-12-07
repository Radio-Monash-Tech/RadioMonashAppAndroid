/** The widget's colours: the app's own Material scheme, from the accent and appearance picked in settings. */
package com.radmon.radmonradio.widget

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider
import com.radmon.radmonradio.settings.AccentChoice
import com.radmon.radmonradio.settings.AppearancePreference
import com.radmon.radmonradio.ui.theme.schemeFromSeed

internal class WidgetColors(
    val background: ColorProvider,
    val onSurface: ColorProvider,
    val onSurfaceVariant: ColorProvider,
    // the quietest text, such as "until 10:00"
    val outline: ColorProvider,
    val divider: ColorProvider,
    val primary: ColorProvider,
    val onPrimary: ColorProvider,
    // behind the like button
    val buttonFill: ColorProvider
)

internal fun widgetColors(
    context: Context,
    appearance: AppearancePreference,
    accent: AccentChoice,
    increaseContrast: Boolean
): WidgetColors {
    val contrast = maxOf(if (increaseContrast) 1f else 0f, systemContrastLevel(context))
    val light = schemeFromSeed(accent.color(false), dark = false, contrast = contrast)
    val dark = schemeFromSeed(accent.color(true), dark = true, contrast = contrast)
    // "Match System" follows the phone; a picked appearance is used day and night
    val (day, night) = when (appearance) {
        AppearancePreference.SYSTEM -> light to dark
        AppearancePreference.LIGHT -> light to light
        AppearancePreference.DARK -> dark to dark
    }
    fun role(pick: ColorScheme.() -> Color) = ColorProvider(day = day.pick(), night = night.pick())

    return WidgetColors(
        background = role { surface },
        onSurface = role { onSurface },
        onSurfaceVariant = role { onSurfaceVariant },
        outline = role { outline },
        divider = role { outlineVariant },
        primary = role { primary },
        onPrimary = role { onPrimary },
        buttonFill = role { surfaceContainerHighest }
    )
}

// the phone's own contrast setting (Android 14+): 0 standard, 0.5 medium, 1 high
private fun systemContrastLevel(context: Context): Float {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return 0f
    val uiMode = context.getSystemService(UiModeManager::class.java) ?: return 0f
    return uiMode.contrast.coerceIn(0f, 1f)
}
