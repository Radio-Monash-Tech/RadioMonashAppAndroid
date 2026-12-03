/** The reader's text size choices, and the saved setting behind the reader's text size menu. */
package com.radmon.radmonradio.ui.screens.journalism.article

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

// matching the iOS dynamic type steps for each size. -> medium 16, large 17, xLarge 19, xxLarge 21
enum class ReaderTextSize(val label: String, val scale: Float) {
    SMALL("Small", 16f / 17f),
    STANDARD("Standard", 1f),
    LARGE("Large", 19f / 17f),
    EXTRA_LARGE("Extra Large", 21f / 17f)
}

private const val PREFS_NAME = "settings"
private const val STORAGE_KEY = "readerTextSize"

/** The saved reader text size, and a setter that saves the new choice. */
@Composable
fun rememberReaderTextSize(): Pair<ReaderTextSize, (ReaderTextSize) -> Unit> {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var size by remember {
        val saved = prefs.getString(STORAGE_KEY, null)
        mutableStateOf(ReaderTextSize.entries.firstOrNull { it.name == saved } ?: ReaderTextSize.STANDARD)
    }
    return size to { newSize ->
        size = newSize
        prefs.edit().putString(STORAGE_KEY, newSize.name).apply()
    }
}
