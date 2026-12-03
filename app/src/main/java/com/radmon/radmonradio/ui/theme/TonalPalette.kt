package com.radmon.radmonradio.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

// MARK: - Tonal palette

/** Every tone (0 black to 100 white) of one hue and chroma. */
internal class TonalPalette(val hue: Double, val chroma: Double) {
    /** The colour at [tone], with chroma reduced only as far as sRGB requires. */
    fun tone(tone: Double): Color = labToColorInGamut(tone, hue, chroma)

    fun tone(tone: Int): Color = tone(tone.toDouble())

    companion object {
        fun fromColor(color: Color): TonalPalette {
            val (_, c, h) = colorToLch(color)
            return TonalPalette(h, c)
        }
    }
}

/** The five key palettes of a Material 3 scheme, plus the error palette. */
internal class CorePalettes(seed: Color) {
    private val seedLch = colorToLch(seed)

    // primary keeps the seed's own chroma, so the user's picked colour stays recognisable;
    // a grey seed (graphite) stays grey, anything else gets at least tonal spot's chroma of 36
    val primary = TonalPalette(seedLch.h, if (seedLch.c < 10.0) seedLch.c else maxOf(seedLch.c, 36.0))
    val secondary = TonalPalette(seedLch.h, minOf(seedLch.c, 16.0))
    val tertiary = TonalPalette((seedLch.h + 60.0) % 360.0, minOf(seedLch.c, 24.0))
    val neutral = TonalPalette(seedLch.h, minOf(seedLch.c, 4.0))
    val neutralVariant = TonalPalette(seedLch.h, minOf(seedLch.c, 8.0))
    val error = TonalPalette.fromColor(Color(0xFFB3261E))

    /** A custom colour's palette with its hue pulled toward the primary, as Material's harmonize does. */
    fun harmonized(color: Color): TonalPalette {
        val (_, c, h) = colorToLch(color)
        return TonalPalette(harmonizeHue(h, seedLch.h), c)
    }
}

// MARK: - Schemes

/**
 * The full Material 3 colour scheme for a seed.
 * [contrast] is Material's contrast level: 0 standard, 0.5 medium, 1 high.
 */
internal fun schemeFromSeed(seed: Color, dark: Boolean, contrast: Float): ColorScheme {
    val p = CorePalettes(seed)
    // foreground tones move away from the background as contrast rises
    val k = contrast.coerceIn(0f, 1f).toDouble()
    // fidelity: primary keeps the seed's own tone, moved only as far as needed to stay readable on the page
    val primaryTone = fidelityTone(
        seedTone = colorToLch(seed).l,
        surfaceTone = if (dark) 6.0 else 98.0,
        minRatio = 4.5 + 2.5 * k,
        dark = dark
    )
    val primary = p.primary.tone(primaryTone)
    val onPrimary = listOf(p.primary.tone(100), p.primary.tone(10)).maxBy { contrastRatio(it, primary) }
    fun fg(lightTone: Double, darkTone: Double, lightHigh: Double, darkHigh: Double) =
        if (dark) darkTone + (darkHigh - darkTone) * k else lightTone + (lightHigh - lightTone) * k

    return if (dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = p.primary.tone(30.0),
            onPrimaryContainer = p.primary.tone(fg(10.0, 90.0, 0.0, 100.0)),
            inversePrimary = p.primary.tone(40.0),
            secondary = p.secondary.tone(fg(40.0, 80.0, 20.0, 92.0)),
            onSecondary = p.secondary.tone(20.0),
            secondaryContainer = p.secondary.tone(30.0),
            onSecondaryContainer = p.secondary.tone(fg(10.0, 90.0, 0.0, 100.0)),
            tertiary = p.tertiary.tone(fg(40.0, 80.0, 20.0, 92.0)),
            onTertiary = p.tertiary.tone(20.0),
            tertiaryContainer = p.tertiary.tone(30.0),
            onTertiaryContainer = p.tertiary.tone(fg(10.0, 90.0, 0.0, 100.0)),
            error = p.error.tone(fg(40.0, 80.0, 20.0, 92.0)),
            onError = p.error.tone(20.0),
            errorContainer = p.error.tone(30.0),
            onErrorContainer = p.error.tone(fg(10.0, 90.0, 0.0, 100.0)),
            background = p.neutral.tone(6),
            onBackground = p.neutral.tone(fg(10.0, 90.0, 0.0, 100.0)),
            surface = p.neutral.tone(6),
            onSurface = p.neutral.tone(fg(10.0, 90.0, 0.0, 100.0)),
            surfaceVariant = p.neutralVariant.tone(30),
            onSurfaceVariant = p.neutralVariant.tone(fg(30.0, 80.0, 10.0, 95.0)),
            surfaceTint = primary,
            inverseSurface = p.neutral.tone(90),
            inverseOnSurface = p.neutral.tone(20),
            outline = p.neutralVariant.tone(fg(50.0, 60.0, 25.0, 85.0)),
            outlineVariant = p.neutralVariant.tone(fg(80.0, 30.0, 50.0, 60.0)),
            scrim = Color.Black,
            surfaceBright = p.neutral.tone(24),
            surfaceDim = p.neutral.tone(6),
            surfaceContainerLowest = p.neutral.tone(4),
            surfaceContainerLow = p.neutral.tone(10),
            surfaceContainer = p.neutral.tone(12),
            surfaceContainerHigh = p.neutral.tone(17),
            surfaceContainerHighest = p.neutral.tone(22)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = p.primary.tone(90),
            onPrimaryContainer = p.primary.tone(fg(10.0, 90.0, 0.0, 100.0)),
            inversePrimary = p.primary.tone(80),
            secondary = p.secondary.tone(fg(40.0, 80.0, 20.0, 92.0)),
            onSecondary = p.secondary.tone(100),
            secondaryContainer = p.secondary.tone(90),
            onSecondaryContainer = p.secondary.tone(fg(10.0, 90.0, 0.0, 100.0)),
            tertiary = p.tertiary.tone(fg(40.0, 80.0, 20.0, 92.0)),
            onTertiary = p.tertiary.tone(100),
            tertiaryContainer = p.tertiary.tone(90),
            onTertiaryContainer = p.tertiary.tone(fg(10.0, 90.0, 0.0, 100.0)),
            error = p.error.tone(fg(40.0, 80.0, 20.0, 92.0)),
            onError = p.error.tone(100),
            errorContainer = p.error.tone(90),
            onErrorContainer = p.error.tone(fg(10.0, 90.0, 0.0, 100.0)),
            background = p.neutral.tone(98),
            onBackground = p.neutral.tone(fg(10.0, 90.0, 0.0, 100.0)),
            surface = p.neutral.tone(98),
            onSurface = p.neutral.tone(fg(10.0, 90.0, 0.0, 100.0)),
            surfaceVariant = p.neutralVariant.tone(90),
            onSurfaceVariant = p.neutralVariant.tone(fg(30.0, 80.0, 10.0, 95.0)),
            surfaceTint = primary,
            inverseSurface = p.neutral.tone(20),
            inverseOnSurface = p.neutral.tone(95),
            outline = p.neutralVariant.tone(fg(50.0, 60.0, 25.0, 85.0)),
            outlineVariant = p.neutralVariant.tone(fg(80.0, 30.0, 50.0, 60.0)),
            scrim = Color.Black,
            surfaceBright = p.neutral.tone(98),
            surfaceDim = p.neutral.tone(87),
            surfaceContainerLowest = p.neutral.tone(100),
            surfaceContainerLow = p.neutral.tone(96),
            surfaceContainer = p.neutral.tone(94),
            surfaceContainerHigh = p.neutral.tone(92),
            surfaceContainerHighest = p.neutral.tone(90)
        )
    }
}

// MARK: - Fidelity

/**
 * The tone closest to [seedTone] that still has [minRatio] contrast against [surfaceTone]:
 * lighter in dark mode, darker in light mode. This is how Material's fidelity schemes keep a brand colour,
 * where tonal spot would always use tone 40 / 80 and turn e.g. red into crimson / salmon.
 */
private fun fidelityTone(seedTone: Double, surfaceTone: Double, minRatio: Double, dark: Boolean): Double {
    var tone = seedTone.coerceIn(0.0, 100.0)
    val step = if (dark) 0.5 else -0.5
    while (toneContrast(tone, surfaceTone) < minRatio && tone in 0.5..99.5) tone += step
    return tone
}

/** WCAG contrast ratio between two tones (L*), from their relative luminance. */
private fun toneContrast(a: Double, b: Double): Double {
    fun y(t: Double) = if (t > 8.0) ((t + 16.0) / 116.0).pow(3) else t / 903.3
    val ya = y(a)
    val yb = y(b)
    return (maxOf(ya, yb) + 0.05) / (minOf(ya, yb) + 0.05)
}

private fun contrastRatio(a: Color, b: Color): Double = toneContrast(colorToLch(a).l, colorToLch(b).l)

// MARK: - CIELAB conversions

internal data class Lch(val l: Double, val c: Double, val h: Double)

// D65 reference white
private const val XN = 95.047
private const val YN = 100.0
private const val ZN = 108.883

internal fun colorToLch(color: Color): Lch {
    fun linear(v: Float): Double {
        val d = v.toDouble()
        return if (d <= 0.04045) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
    }
    val r = linear(color.red)
    val g = linear(color.green)
    val b = linear(color.blue)
    val x = (0.4124 * r + 0.3576 * g + 0.1805 * b) * 100.0
    val y = (0.2126 * r + 0.7152 * g + 0.0722 * b) * 100.0
    val z = (0.0193 * r + 0.1192 * g + 0.9505 * b) * 100.0
    fun f(t: Double) = if (t > 0.008856) cbrt(t) else (903.3 * t + 16.0) / 116.0
    val fx = f(x / XN)
    val fy = f(y / YN)
    val fz = f(z / ZN)
    val l = 116.0 * fy - 16.0
    val a = 500.0 * (fx - fy)
    val bb = 200.0 * (fy - fz)
    val hue = (Math.toDegrees(atan2(bb, a)) + 360.0) % 360.0
    return Lch(l, hypot(a, bb), hue)
}

/** sRGB channels for an L*C*h colour, or null when it falls outside sRGB. */
private fun lchToRgb(l: Double, c: Double, h: Double): DoubleArray? {
    val rad = Math.toRadians(h)
    val a = c * cos(rad)
    val b = c * sin(rad)
    val fy = (l + 16.0) / 116.0
    val fx = fy + a / 500.0
    val fz = fy - b / 200.0
    fun finv(t: Double): Double {
        val t3 = t * t * t
        return if (t3 > 0.008856) t3 else (116.0 * t - 16.0) / 903.3
    }
    val x = XN * finv(fx) / 100.0
    val y = (if (l > 8.0) fy * fy * fy else l / 903.3) * YN / 100.0
    val z = ZN * finv(fz) / 100.0
    val lin = doubleArrayOf(
        3.2406 * x - 1.5372 * y - 0.4986 * z,
        -0.9689 * x + 1.8758 * y + 0.0415 * z,
        0.0557 * x - 0.2040 * y + 1.0570 * z
    )
    val eps = 1e-4
    if (lin.any { it < -eps || it > 1.0 + eps }) return null
    return DoubleArray(3) { i ->
        val v = lin[i].coerceIn(0.0, 1.0)
        if (v <= 0.0031308) 12.92 * v else 1.055 * v.pow(1.0 / 2.4) - 0.055
    }
}

/** The colour at tone [l] and [hue], with the most chroma up to [chroma] that sRGB can show. */
private fun labToColorInGamut(l: Double, hue: Double, chroma: Double): Color {
    val tone = l.coerceIn(0.0, 100.0)
    lchToRgb(tone, chroma, hue)?.let { return it.toColor() }
    var low = 0.0
    var high = chroma
    repeat(16) {
        val mid = (low + high) / 2.0
        if (lchToRgb(tone, mid, hue) != null) low = mid else high = mid
    }
    return (lchToRgb(tone, low, hue) ?: lchToRgb(tone, 0.0, hue)!!).toColor()
}

private fun DoubleArray.toColor() = Color(this[0].toFloat(), this[1].toFloat(), this[2].toFloat())

/** Moves [hue] toward [towards] by half the gap, at most 15 degrees, like Material's harmonize. */
private fun harmonizeHue(hue: Double, towards: Double): Double {
    val diff = ((towards - hue + 540.0) % 360.0) - 180.0
    val rotation = minOf(abs(diff) * 0.5, 15.0) * if (diff >= 0) 1 else -1
    return (hue + rotation + 360.0) % 360.0
}
