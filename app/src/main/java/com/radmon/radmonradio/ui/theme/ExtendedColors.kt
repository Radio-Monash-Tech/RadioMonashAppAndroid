package com.radmon.radmonradio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** A custom colour with the same four roles Material gives primary, secondary and so on. */
@Immutable
data class CustomColor(
    val color: Color,
    val onColor: Color,
    val container: Color,
    val onContainer: Color
)

@Immutable
data class ExtendedColors(
    /** Buffering, weak connection and other warnings. */
    val warning: CustomColor,
    /** A liked heart drawn on inverseSurface, such as the Live page's like button. */
    val likedOnInverse: Color
)

internal fun extendedColors(seed: Color, dark: Boolean, contrast: Float): ExtendedColors {
    val palettes = CorePalettes(seed)
    val warning = palettes.harmonized(Color(0xFFFFA726))
    val k = contrast.coerceIn(0f, 1f).toDouble()
    val strong = if (dark) 80.0 + 12.0 * k else 40.0 - 20.0 * k
    return ExtendedColors(
        warning = CustomColor(
            color = warning.tone(strong),
            onColor = warning.tone(if (dark) 20 else 100),
            container = warning.tone(if (dark) 30 else 90),
            onContainer = warning.tone(if (dark) 90 else 10)
        ),
        // inverseSurface is light in dark mode and dark in light mode, so the heart takes the opposite tone
        likedOnInverse = palettes.error.tone(if (dark) 40.0 - 20.0 * k else 80.0 + 12.0 * k)
    )
}

internal val LocalExtendedColors = staticCompositionLocalOf {
    extendedColors(Color(0xFF007AFF), dark = false, contrast = 0f)
}

/** The app's custom colours, read like MaterialTheme.colorScheme. */
val MaterialTheme.extendedColors: ExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalExtendedColors.current
