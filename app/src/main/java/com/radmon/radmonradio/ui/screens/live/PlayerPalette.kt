/** Status colours for the Live page that stay readable in light, dark and increased contrast; mirrors iOS's PlayerPalette. */
package com.radmon.radmonradio.ui.screens.live

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.radmon.radmonradio.ui.theme.LocalHighContrast
import com.radmon.radmonradio.ui.theme.LocalIsDarkTheme

internal object PlayerPalette {
    /** Buffering. */
    val warn: Color
        @Composable get() = contrastAdaptive(
            standard = Color(0xFFFFA726),
            highContrastLight = Color(0xFFB45309),
            highContrastDark = Color(0xFFFFCC80)
        )

    /** Offline and errors. */
    val error: Color
        @Composable get() = contrastAdaptive(
            standard = Color(0xFFEF5350),
            highContrastLight = Color(0xFFC62828),
            highContrastDark = Color(0xFFFF8A80)
        )

    /** The filled heart in dark mode; light mode uses [error]. */
    val favoriteFilled = Color(0xFF8B0000)

    @Composable
    private fun contrastAdaptive(standard: Color, highContrastLight: Color, highContrastDark: Color): Color {
        if (!LocalHighContrast.current) return standard
        return if (LocalIsDarkTheme.current) highContrastDark else highContrastLight
    }
}
