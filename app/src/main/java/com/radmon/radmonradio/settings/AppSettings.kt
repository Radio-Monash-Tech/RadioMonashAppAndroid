/** Every user setting, saved in the "settings" SharedPreferences file with the same keys as iOS. */
package com.radmon.radmonradio.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AppSettings {
    private const val PREFS_NAME = "settings"

    // same keys as the iOS app's UserDefaults
    private const val KEY_APPEARANCE = "appearance"
    private const val KEY_ACCENT = "accentColor"
    private const val KEY_CONTRAST = "increaseContrast"
    private const val KEY_COLOUR_VISION = "colourVision"
    private const val KEY_TEXT_SIZE = "textSizeOffset"
    private const val KEY_RESUME_ON_LAUNCH = "resumeOnLaunch"
    private const val KEY_SHOW_REMINDERS = "showReminders"
    private const val KEY_NEW_ARTICLE_ALERTS = "newArticleAlerts"

    private lateinit var prefs: SharedPreferences

    private val _appearance = MutableStateFlow(AppearancePreference.SYSTEM)
    val appearance: StateFlow<AppearancePreference> = _appearance.asStateFlow()

    private val _accent = MutableStateFlow(AccentChoice.BLUE)
    val accent: StateFlow<AccentChoice> = _accent.asStateFlow()

    private val _increaseContrast = MutableStateFlow(false)
    val increaseContrast: StateFlow<Boolean> = _increaseContrast.asStateFlow()

    private val _colourVision = MutableStateFlow(ColourVision.STANDARD)
    val colourVision: StateFlow<ColourVision> = _colourVision.asStateFlow()

    private val _textSizeOffset = MutableStateFlow(0)
    val textSizeOffset: StateFlow<Int> = _textSizeOffset.asStateFlow()

    private val _resumeOnLaunch = MutableStateFlow(false)
    val resumeOnLaunch: StateFlow<Boolean> = _resumeOnLaunch.asStateFlow()

    private val _showReminders = MutableStateFlow(true)
    val showReminders: StateFlow<Boolean> = _showReminders.asStateFlow()

    private val _newArticleAlerts = MutableStateFlow(false)
    val newArticleAlerts: StateFlow<Boolean> = _newArticleAlerts.asStateFlow()

    /** Loads the saved values; called once from the Application. */
    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _appearance.value = AppearancePreference.fromKey(prefs.getString(KEY_APPEARANCE, null))
        _accent.value = AccentChoice.fromKey(prefs.getString(KEY_ACCENT, null))
        _increaseContrast.value = prefs.getBoolean(KEY_CONTRAST, false)
        _colourVision.value = ColourVision.fromKey(prefs.getString(KEY_COLOUR_VISION, null))
        _textSizeOffset.value = prefs.getInt(KEY_TEXT_SIZE, 0).coerceIn(TextSizePreference.RANGE)
        _resumeOnLaunch.value = prefs.getBoolean(KEY_RESUME_ON_LAUNCH, false)
        _showReminders.value = prefs.getBoolean(KEY_SHOW_REMINDERS, true)
        _newArticleAlerts.value = prefs.getBoolean(KEY_NEW_ARTICLE_ALERTS, false)
    }

    fun setAppearance(value: AppearancePreference) {
        _appearance.value = value
        prefs.edit().putString(KEY_APPEARANCE, value.key).apply()
    }

    fun setAccent(value: AccentChoice) {
        _accent.value = value
        prefs.edit().putString(KEY_ACCENT, value.key).apply()
    }

    fun setIncreaseContrast(value: Boolean) {
        _increaseContrast.value = value
        prefs.edit().putBoolean(KEY_CONTRAST, value).apply()
    }

    fun setColourVision(value: ColourVision) {
        _colourVision.value = value
        prefs.edit().putString(KEY_COLOUR_VISION, value.key).apply()
    }

    fun setTextSizeOffset(value: Int) {
        val clamped = value.coerceIn(TextSizePreference.RANGE)
        _textSizeOffset.value = clamped
        prefs.edit().putInt(KEY_TEXT_SIZE, clamped).apply()
    }

    fun setResumeOnLaunch(value: Boolean) {
        _resumeOnLaunch.value = value
        prefs.edit().putBoolean(KEY_RESUME_ON_LAUNCH, value).apply()
    }

    fun setShowReminders(value: Boolean) {
        _showReminders.value = value
        prefs.edit().putBoolean(KEY_SHOW_REMINDERS, value).apply()
    }

    fun setNewArticleAlerts(value: Boolean) {
        _newArticleAlerts.value = value
        prefs.edit().putBoolean(KEY_NEW_ARTICLE_ALERTS, value).apply()
    }
}
