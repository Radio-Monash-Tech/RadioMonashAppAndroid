package com.radmon.radmonradio

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.radmon.radmonradio.settings.AccentChoice
import com.radmon.radmonradio.ui.theme.extendedColors
import com.radmon.radmonradio.ui.theme.schemeFromSeed
import org.junit.Assert.assertTrue
import org.junit.Test

/** Every accent, in light and dark, at standard and high contrast, keeps Material's minimum contrast ratios. */
class ColorSchemeContrastTest {

    private fun ratio(a: Color, b: Color): Double {
        val la = a.luminance() + 0.05
        val lb = b.luminance() + 0.05
        return maxOf(la, lb).toDouble() / minOf(la, lb)
    }

    private fun check(label: String, fg: Color, bg: Color, min: Double, failures: MutableList<String>) {
        val r = ratio(fg, bg)
        if (r < min) failures += "$label: %.2f < $min".format(r)
    }

    @Test
    fun allRolesMeetContrastMinimums() {
        val failures = mutableListOf<String>()
        for (accent in AccentChoice.entries) for (dark in listOf(false, true)) for (contrast in listOf(0f, 1f)) {
            val s = schemeFromSeed(accent.color(dark), dark, contrast)
            val x = extendedColors(accent.color(dark), dark, contrast)
            val tag = "${accent.name} ${if (dark) "dark" else "light"} c=$contrast"
            // text roles: 4.5:1 (WCAG AA body text), 7:1 for the main text at high contrast
            val textMin = if (contrast >= 1f) 7.0 else 4.5
            check("$tag onSurface/surface", s.onSurface, s.surface, textMin, failures)
            check("$tag onSurfaceVariant/surface", s.onSurfaceVariant, s.surface, 4.5, failures)
            check("$tag onSurfaceVariant/surfaceContainerHigh", s.onSurfaceVariant, s.surfaceContainerHigh, 4.5, failures)
            check("$tag onPrimary/primary", s.onPrimary, s.primary, 4.5, failures)
            check("$tag onPrimaryContainer/primaryContainer", s.onPrimaryContainer, s.primaryContainer, 4.5, failures)
            check("$tag onErrorContainer/errorContainer", s.onErrorContainer, s.errorContainer, 4.5, failures)
            check("$tag inverseOnSurface/inverseSurface", s.inverseOnSurface, s.inverseSurface, textMin, failures)
            // coloured text and icons on the page: 3:1 (WCAG non-text / large text)
            check("$tag primary/surface", s.primary, s.surface, 3.0, failures)
            check("$tag error/surface", s.error, s.surface, 3.0, failures)
            check("$tag warning/surface", x.warning.color, s.surface, 3.0, failures)
            check("$tag liked/inverseSurface", x.likedOnInverse, s.inverseSurface, 3.0, failures)
            check("$tag outline/surface", s.outline, s.surface, 3.0, failures)
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }
}
