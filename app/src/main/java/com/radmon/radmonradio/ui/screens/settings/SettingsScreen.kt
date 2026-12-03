/** Every setting, grouped into sections; mirrors the iOS SettingsView. */
@file:OptIn(ExperimentalMaterial3Api::class)
package com.radmon.radmonradio.ui.screens.settings

import android.content.Context
import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.PackageInfoCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.imageLoader
import com.radmon.radmonradio.settings.AccentChoice
import com.radmon.radmonradio.settings.AppSettings
import com.radmon.radmonradio.settings.AppearancePreference
import com.radmon.radmonradio.settings.ColourVision
import com.radmon.radmonradio.settings.ColourVisionGroup
import com.radmon.radmonradio.settings.TextSizePreference
import com.radmon.radmonradio.ui.theme.isSystemContrastIncreased

@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val context = LocalContext.current
    val appearance by AppSettings.appearance.collectAsStateWithLifecycle()
    val accent by AppSettings.accent.collectAsStateWithLifecycle()
    val textSizeOffset by AppSettings.textSizeOffset.collectAsStateWithLifecycle()
    val increaseContrast by AppSettings.increaseContrast.collectAsStateWithLifecycle()
    val colourVision by AppSettings.colourVision.collectAsStateWithLifecycle()
    val resumeOnLaunch by AppSettings.resumeOnLaunch.collectAsStateWithLifecycle()
    val showReminders by AppSettings.showReminders.collectAsStateWithLifecycle()
    val newArticleAlerts by AppSettings.newArticleAlerts.collectAsStateWithLifecycle()

    // "dark" or "light", for the appearance footer
    val currentAppearance = if (isSystemInDarkTheme()) "dark" else "light"
    val systemContrast = isSystemContrastIncreased()
    var cacheBytes by remember { mutableLongStateOf(artworkCacheBytes(context)) }

    Scaffold(
        containerColor = groupedBackground(),
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = groupedBackground())
            )
        }
    ) { inner ->
        LazyColumn(contentPadding = PaddingValues(top = inner.calculateTopPadding(), bottom = 32.dp)) {
            // Appearance
            item {
                Section(
                    header = "Appearance",
                    footer = if (appearance == AppearancePreference.SYSTEM) {
                        "Following Android appearance, currently $currentAppearance."
                    } else null
                ) {
                    SingleChoiceSegmentedButtonRow(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        AppearancePreference.entries.forEachIndexed { index, preference ->
                            SegmentedButton(
                                selected = appearance == preference,
                                onClick = { AppSettings.setAppearance(preference) },
                                shape = SegmentedButtonDefaults.itemShape(index, AppearancePreference.entries.size),
                                icon = {}
                            ) {
                                Text(preference.label, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Customization
            item {
                Section(header = "Customization") {
                    MenuRow(title = "Colour", subtitle = "Accent used across the app") {
                        AccentMenu(accent)
                    }
                }
            }

            // Accessibility
            item {
                Section(
                    header = "Accessibility",
                    // the phone's settings already turned it on
                    footer = if (!increaseContrast && systemContrast) {
                        "Already on because contrast is turned up in Android Settings."
                    } else null
                ) {
                    StepperRow(
                        title = "Text Size",
                        value = TextSizePreference.label(textSizeOffset),
                        canDecrement = textSizeOffset > TextSizePreference.RANGE.first,
                        canIncrement = textSizeOffset < TextSizePreference.RANGE.last,
                        onDecrement = { AppSettings.setTextSizeOffset(textSizeOffset - 1) },
                        onIncrement = { AppSettings.setTextSizeOffset(textSizeOffset + 1) }
                    )
                    RowDivider()
                    ToggleRow(
                        title = "Increase Contrast",
                        subtitle = "Darker text, stronger colours and solid backgrounds",
                        checked = increaseContrast,
                        onCheckedChange = AppSettings::setIncreaseContrast
                    )
                    RowDivider()
                    MenuRow(title = "Colour Vision", subtitle = "Colour filter over the whole app") {
                        ColourVisionMenu(colourVision)
                    }
                }
            }

            // Playback
            item {
                Section(header = "Playback") {
                    ValueRow(title = "Stream Quality", value = "128 kbps AAC")
                    RowDivider()
                    ToggleRow(
                        title = "Resume on Launch",
                        subtitle = "Start the stream when the app opens",
                        checked = resumeOnLaunch,
                        onCheckedChange = AppSettings::setResumeOnLaunch
                    )
                }
            }

            // Notifications
            item {
                Section(header = "Notifications") {
                    ToggleRow(
                        title = "Show Reminders",
                        subtitle = "10 minutes before a followed show",
                        checked = showReminders,
                        onCheckedChange = AppSettings::setShowReminders
                    )
                    RowDivider()
                    ToggleRow(
                        title = "New Articles",
                        checked = newArticleAlerts,
                        onCheckedChange = AppSettings::setNewArticleAlerts
                    )
                }
            }

            // Storage
            item {
                Section(header = "Storage") {
                    ValueRow(title = "Offline Cache", value = Formatter.formatFileSize(context, cacheBytes))
                    RowDivider()
                    TextButton(
                        onClick = {
                            clearArtworkCache(context)
                            cacheBytes = artworkCacheBytes(context)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(0.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        Text(
                            "Clear Cached Artwork",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // About
            item {
                Section {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAbout)
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("About Radapp", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item { VersionFooter(context) }
        }
    }
}

// MARK: - Accent menu

@Composable
private fun AccentMenu(accent: AccentChoice) {
    val dark = isSystemInDarkThemeForApp()
    var expanded by remember { mutableStateOf(false) }
    Box {
        MenuButton(onClick = { expanded = true }) {
            Swatch(accent.color(dark))
            Spacer(Modifier.width(6.dp))
            Text(accent.label)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            AccentChoice.entries.forEach { choice ->
                DropdownMenuItem(
                    text = { Text(choice.label) },
                    leadingIcon = { Swatch(choice.color(dark)) },
                    trailingIcon = { if (choice == accent) Icon(Icons.Filled.Check, contentDescription = "Selected") },
                    onClick = {
                        AppSettings.setAccent(choice)
                        expanded = false
                    }
                )
            }
        }
    }
}

// MARK: - Colour vision menu

@Composable
private fun ColourVisionMenu(vision: ColourVision) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        MenuButton(onClick = { expanded = true }) { Text(vision.label) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ColourVisionGroup.entries.forEachIndexed { index, group ->
                if (index > 0) HorizontalDivider()
                if (group.title.isNotEmpty()) {
                    Text(
                        group.title,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                group.types.forEach { type ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(type.label)
                                Text(
                                    type.summary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        trailingIcon = { if (type == vision) Icon(Icons.Filled.Check, contentDescription = "Selected") },
                        onClick = {
                            AppSettings.setColourVision(type)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

// MARK: - Rows

/** A title, subtitle and dropdown, laid out like the toggle rows. */
@Composable
private fun MenuRow(title: String, subtitle: String, menu: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TitleAndSubtitle(title, subtitle, Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        menu()
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TitleAndSubtitle(title, subtitle, Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Title and current value, with minus and plus buttons; like an iOS Stepper. */
@Composable
private fun StepperRow(
    title: String,
    value: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TitleAndSubtitle(title, value, Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedIconButton(onClick = onDecrement, enabled = canDecrement) {
                Icon(Icons.Filled.Remove, contentDescription = "Smaller text")
            }
            OutlinedIconButton(onClick = onIncrement, enabled = canIncrement) {
                Icon(Icons.Filled.Add, contentDescription = "Larger text")
            }
        }
    }
}

@Composable
private fun ValueRow(title: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TitleAndSubtitle(title: String, subtitle: String?, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge)
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** The current choice and an up/down chevron; opens a dropdown. */
@Composable
private fun MenuButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    TextButton(onClick = onClick, contentPadding = PaddingValues(horizontal = 8.dp)) {
        content()
        Spacer(Modifier.width(2.dp))
        Icon(Icons.Filled.UnfoldMore, contentDescription = null, modifier = Modifier.size(18.dp))
    }
}

/** A coloured dot. */
@Composable
private fun Swatch(color: Color) {
    Box(
        Modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(color)
    )
}

// MARK: - Section

/** An inset, rounded group of rows with an optional header and footer, like an iOS Form section. */
@Composable
private fun Section(
    header: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Spacer(Modifier.size(if (header != null) 20.dp else 28.dp))
        if (header != null) {
            Text(
                header.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, bottom = 6.dp)
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            content = content
        )
        if (footer != null) {
            Text(
                footer,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp)
            )
        }
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(Modifier.padding(start = 16.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun VersionFooter(context: Context) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            "RADIO MONASH",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.5.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "Version ${appVersion(context)} · Radio Monash, Clayton",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

// MARK: - Helpers

/** The page background behind the grouped sections. */
@Composable
private fun groupedBackground(): Color = MaterialTheme.colorScheme.surfaceContainerLowest

/** Whether the app is currently drawing dark, for the swatches; the accent's dark variant then. */
@Composable
private fun isSystemInDarkThemeForApp(): Boolean =
    MaterialTheme.colorScheme.background.luminance() < 0.5f

private fun Color.luminance(): Float = 0.2126f * red + 0.7152f * green + 0.0722f * blue

/** e.g. "a2.5 (2)". */
internal fun appVersion(context: Context, withBuild: Boolean = true): String {
    val info = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
    val name = info?.versionName ?: "1.0"
    if (!withBuild) return name
    val code = info?.let { PackageInfoCompat.getLongVersionCode(it) } ?: 1L
    return "$name ($code)"
}

private fun artworkCacheBytes(context: Context): Long = context.imageLoader.diskCache?.size ?: 0L

private fun clearArtworkCache(context: Context) {
    context.imageLoader.memoryCache?.clear()
    context.imageLoader.diskCache?.clear()
}
