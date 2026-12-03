/** The choices behind each setting: appearance, accent colour, text size and colour vision. */
package com.radmon.radmonradio.settings

import androidx.compose.ui.graphics.Color

// MARK: - Appearance

/** Light, dark or follow the phone. */
enum class AppearancePreference(val key: String, val label: String) {
    SYSTEM("system", "Match System"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

// MARK: - Accent colour

/** The app-wide accent colour, seeded from the iOS system colours (light and dark variants), except Pink. */
enum class AccentChoice(val key: String, val label: String, val light: Color, val dark: Color) {
    BLUE("blue", "Blue", Color(0xFF007AFF), Color(0xFF0A84FF)),
    PURPLE("purple", "Purple", Color(0xFFAF52DE), Color(0xFFBF5AF2)),
    // iOS's pink (#FF2D55) sits only 14° of hue from its red, so once Material moves it to tone 40/80
    // it reads as crimson/salmon; this seed is shifted toward magenta so the scheme stays pink
    PINK("pink", "Pink", Color(0xFFFF4F9A), Color(0xFFFF5CA3)),
    RED("red", "Red", Color(0xFFFF3B30), Color(0xFFFF453A)),
    ORANGE("orange", "Orange", Color(0xFFFF9500), Color(0xFFFF9F0A)),
    YELLOW("yellow", "Yellow", Color(0xFFFFCC00), Color(0xFFFFD60A)),
    GREEN("green", "Green", Color(0xFF34C759), Color(0xFF30D158)),
    GRAPHITE("graphite", "Graphite", Color(0xFF8E8E93), Color(0xFF8E8E93));

    /** The seed the whole Material colour scheme is generated from. */
    fun color(dark: Boolean) = if (dark) this.dark else light

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: BLUE
    }
}

// MARK: - Text size

/** The app's own text size, up to 3 steps either side of the phone's. */
object TextSizePreference {
    val RANGE = -3..3

    // iOS dynamic type body sizes, xSmall to xxxLarge; index 3 (17pt, "Large") is the phone default
    private val steps = listOf(14f, 15f, 16f, 17f, 19f, 21f, 23f)

    /** How much to scale the phone's text size by. */
    fun scale(offset: Int): Float = steps[(3 + offset).coerceIn(steps.indices)] / 17f

    /** "Match System", "Smaller (-2)" or "Larger (+1)". */
    fun label(offset: Int): String = when {
        offset == 0 -> "Match System"
        offset < 0 -> "Smaller ($offset)"
        else -> "Larger (+$offset)"
    }
}

// MARK: - Colour vision

/** A filter over the whole app for each type of colour blindness. */
enum class ColourVision(
    val key: String,
    val label: String,
    val summary: String,
    // hue shift per type, picked by simulating each type's vision (Machado et al. 2009)
    val hueShiftDegrees: Float,
    // stronger colours so the shifted ones stand apart
    val saturation: Float,
    // no hue left to separate, so plain greyscale
    val grayscale: Boolean
) {
    STANDARD("standard", "Standard", "Full colour vision", 0f, 1f, false),
    PROTANOMALY("protanomaly", "Protanomaly", "Red-weak", -50f, 1.6f, false),
    PROTANOPIA("protanopia", "Protanopia", "Red-blind", -55f, 1.6f, false),
    DEUTERANOMALY("deuteranomaly", "Deuteranomaly", "Green-weak", -55f, 1.6f, false),
    DEUTERANOPIA("deuteranopia", "Deuteranopia", "Green-blind", -60f, 1.6f, false),
    TRITANOMALY("tritanomaly", "Tritanomaly", "Blue-weak", 75f, 1.4f, false),
    TRITANOPIA("tritanopia", "Tritanopia", "Blue-blind", 75f, 1.4f, false),
    MONOCHROMACY("monochromacy", "Monochromacy", "No colour vision", 0f, 1f, true);

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: STANDARD
    }
}

/** Colour vision picker sections, grouped by which colours get confused. */
enum class ColourVisionGroup(val title: String, val types: List<ColourVision>) {
    STANDARD("", listOf(ColourVision.STANDARD)),
    RED_GREEN(
        "Red–green",
        listOf(
            ColourVision.PROTANOMALY, ColourVision.PROTANOPIA,
            ColourVision.DEUTERANOMALY, ColourVision.DEUTERANOPIA
        )
    ),
    BLUE_YELLOW("Blue–yellow", listOf(ColourVision.TRITANOMALY, ColourVision.TRITANOPIA)),
    NO_COLOUR("No colour", listOf(ColourVision.MONOCHROMACY))
}
