@file:Suppress("DEPRECATION")
package com.radmon.radmonradio.ui.theme

import android.app.Activity
import android.app.UiModeManager
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.radmon.radmonradio.settings.AccentChoice
import com.radmon.radmonradio.settings.AppSettings
import com.radmon.radmonradio.settings.AppearancePreference
import com.radmon.radmonradio.settings.ColourVision
import com.radmon.radmonradio.settings.TextSizePreference
import kotlin.math.cos
import kotlin.math.sin

/** The accent colour picked in settings, for screens that need the choice itself (e.g. its swatch). */
val LocalAccentChoice = staticCompositionLocalOf { AccentChoice.BLUE }

/** True when the app is drawing dark, from the Appearance setting or the phone. */
val LocalIsDarkTheme = staticCompositionLocalOf { false }

/** True when Increase Contrast is on, in the app or in the phone's settings. */
val LocalHighContrast = staticCompositionLocalOf { false }

@Composable
fun RadmonradioTheme(content: @Composable () -> Unit) {
    val appearance by AppSettings.appearance.collectAsStateWithLifecycle()
    val accent by AppSettings.accent.collectAsStateWithLifecycle()
    val increaseContrast by AppSettings.increaseContrast.collectAsStateWithLifecycle()
    val textSizeOffset by AppSettings.textSizeOffset.collectAsStateWithLifecycle()

    val darkTheme = when (appearance) {
        AppearancePreference.SYSTEM -> isSystemInDarkTheme()
        AppearancePreference.LIGHT -> false
        AppearancePreference.DARK -> true
    }
    // Material's contrast level: the app's switch asks for high, or whatever the phone is set to
    val contrastLevel = maxOf(if (increaseContrast) 1f else 0f, systemContrastLevel())

    // every colour role is generated from the accent, so all of them share its hue
    val seed = accent.color(darkTheme)
    val colorScheme = remember(seed, darkTheme, contrastLevel) { schemeFromSeed(seed, darkTheme, contrastLevel) }
    val extended = remember(seed, darkTheme, contrastLevel) { extendedColors(seed, darkTheme, contrastLevel) }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    // moves the phone's text size up or down by some steps
    val density = LocalDensity.current
    val scaledDensity = Density(
        density = density.density,
        fontScale = density.fontScale * TextSizePreference.scale(textSizeOffset)
    )

    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalAccentChoice provides accent,
        LocalIsDarkTheme provides darkTheme,
        LocalHighContrast provides (contrastLevel >= 0.5f),
        LocalExtendedColors provides extended
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

/** The phone's own contrast setting (Android 14+): 0 standard, 0.5 medium, 1 high. */
@Composable
fun systemContrastLevel(): Float {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return 0f
    val context = LocalContext.current
    val uiMode = context.getSystemService(UiModeManager::class.java) ?: return 0f
    return uiMode.contrast.coerceIn(0f, 1f)
}

/** True when the phone's own contrast setting is raised (Android 14+). */
@Composable
fun isSystemContrastIncreased(): Boolean = systemContrastLevel() >= 0.5f

// MARK: - Colour vision filter

/** Applies the colour vision filter to this view and everything in it; standard leaves colours as they are. */
fun Modifier.colourVisionFilter(vision: ColourVision): Modifier {
    if (vision == ColourVision.STANDARD) return this
    val paint = Paint().apply { colorFilter = ColorFilter.colorMatrix(colourVisionMatrix(vision)) }
    return drawWithContent {
        drawIntoCanvas { canvas ->
            canvas.saveLayer(Rect(0f, 0f, size.width, size.height), paint)
            drawContent()
            canvas.restore()
        }
    }
}

// hue rotation, then saturation, then greyscale, like SwiftUI's modifiers in that order
private fun colourVisionMatrix(vision: ColourVision): ColorMatrix {
    var m = hueRotation(vision.hueShiftDegrees)
    m = multiply(saturation(vision.saturation), m)
    if (vision.grayscale) m = multiply(saturation(0f), m)
    return ColorMatrix(
        floatArrayOf(
            m[0], m[1], m[2], 0f, 0f,
            m[3], m[4], m[5], 0f, 0f,
            m[6], m[7], m[8], 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

// the SVG feColorMatrix hueRotate matrix, 3x3 row-major
private fun hueRotation(degrees: Float): FloatArray {
    val r = Math.toRadians(degrees.toDouble())
    val c = cos(r).toFloat()
    val s = sin(r).toFloat()
    return floatArrayOf(
        0.213f + c * 0.787f - s * 0.213f, 0.715f - c * 0.715f - s * 0.715f, 0.072f - c * 0.072f + s * 0.928f,
        0.213f - c * 0.213f + s * 0.143f, 0.715f + c * 0.285f + s * 0.140f, 0.072f - c * 0.072f - s * 0.283f,
        0.213f - c * 0.213f - s * 0.787f, 0.715f - c * 0.715f + s * 0.715f, 0.072f + c * 0.928f + s * 0.072f
    )
}

// the SVG feColorMatrix saturate matrix, 3x3 row-major
private fun saturation(s: Float): FloatArray = floatArrayOf(
    0.213f + 0.787f * s, 0.715f - 0.715f * s, 0.072f - 0.072f * s,
    0.213f - 0.213f * s, 0.715f + 0.285f * s, 0.072f - 0.072f * s,
    0.213f - 0.213f * s, 0.715f - 0.715f * s, 0.072f + 0.928f * s
)

private fun multiply(a: FloatArray, b: FloatArray): FloatArray = FloatArray(9) { i ->
    val row = i / 3
    val col = i % 3
    (0 until 3).sumOf { k -> (a[row * 3 + k] * b[k * 3 + col]).toDouble() }.toFloat()
}
