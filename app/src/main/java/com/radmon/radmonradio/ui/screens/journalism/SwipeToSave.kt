/** Swipe an article left to save or unsave it (mirrors iOS's trailing swipe action on the Journalism list). */
package com.radmon.radmonradio.ui.screens.journalism

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkRemove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeToSave(
    isSaved: Boolean,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    content: @Composable () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val currentIsSaved by rememberUpdatedState(isSaved)
    val currentOnToggle by rememberUpdatedState(onToggleSave)
    val state = rememberSwipeToDismissBoxState()
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    // accent colour to save, grey to unsave, like iOS
    val background = if (isSaved) cs.surfaceVariant else cs.primary
    val foreground = if (isSaved) cs.onSurfaceVariant else cs.onPrimary

    SwipeToDismissBox(
        state = state,
        modifier = modifier,
        enableDismissFromStartToEnd = false,
        onDismiss = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                if (!currentIsSaved) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                currentOnToggle()
            }
            // never stay dismissed: the row springs back after saving
            scope.launch { state.reset() }
        },
        backgroundContent = {
            Row(
                Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(background)
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        if (isSaved) Icons.Filled.BookmarkRemove else Icons.Filled.Bookmark,
                        contentDescription = null,
                        tint = foreground
                    )
                    Text(
                        if (isSaved) "Unsave" else "Save",
                        color = foreground,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    ) {
        content()
    }
}
