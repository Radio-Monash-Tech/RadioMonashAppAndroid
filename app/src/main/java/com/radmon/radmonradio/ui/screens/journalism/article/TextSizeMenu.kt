/** Top bar button that opens the reader's text size picker. */
package com.radmon.radmonradio.ui.screens.journalism.article

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
fun TextSizeMenu(selected: ReaderTextSize, onSelect: (ReaderTextSize) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.FormatSize, contentDescription = "Text Size")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ReaderTextSize.entries.forEach { size ->
                DropdownMenuItem(
                    text = { Text(size.label) },
                    // a tick on the current choice, like the iOS picker
                    trailingIcon = {
                        if (size == selected) Icon(Icons.Filled.Check, contentDescription = "Selected")
                    },
                    onClick = {
                        onSelect(size)
                        expanded = false
                    }
                )
            }
        }
    }
}
