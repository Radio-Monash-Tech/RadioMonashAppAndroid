/** About Radio Monash: intro, features, contact and acknowledgement; mirrors the iOS AboutView. */
package com.radmon.radmonradio.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radmon.radmonradio.R

// each tab and what it does
private val whatWeDo = listOf(
    "Live" to "Stream Radio Monash with live captions for lyrics and hosts",
    "Schedule" to "See what is on and get a reminder before shows you follow",
    "Journalism" to "Reviews, features and opinion from student writers",
    "Library" to "Your liked songs, recently played and listening stats"
)

private val HeroHeight = 330.dp

@Composable
fun AboutScreen(onNavigateBack: () -> Unit) {
    val background = MaterialTheme.colorScheme.surfaceContainerLowest
    Box(
        Modifier
            .fillMaxSize()
            .background(background)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Hero(background)
            Column(
                Modifier
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 40.dp)
            ) {
                Intro()
                SectionHeader("What's in Radapp")
                WhatWeDoList()
                SectionHeader("Contact")
                ContactCard()
                Spacer(Modifier.height(26.dp))
                Acknowledgement()
                Footer()
            }
        }

        // back button floating over the hero, like the transparent iOS nav bar
        IconButton(
            onClick = onNavigateBack,
            modifier = Modifier
                .statusBarsPadding()
                .padding(start = 8.dp, top = 4.dp),
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = Color.Black.copy(alpha = 0.35f),
                contentColor = Color.White
            )
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
    }
}

// MARK: - Sections

/** The station logo fading into the background. */
@Composable
private fun Hero(background: Color) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(HeroHeight)
    ) {
        Image(
            painter = painterResource(R.drawable.station_logo),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.35f),
                        0.3f to Color.Transparent,
                        0.7f to background.copy(alpha = 0.6f),
                        1f to background
                    )
                )
        )
    }
}

/** The badge, title, description and website button; pulled up over the hero's fade. */
@Composable
private fun Intro() {
    val context = LocalContext.current
    val accent = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    Column(Modifier.pullUp(98.dp)) {
        Text(
            "SINCE 1972",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = accent,
            modifier = Modifier
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.18f))
                .border(1.dp, accent.copy(alpha = 0.5f), CircleShape)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        )
        Text(
            "About Radapp",
            fontSize = 34.sp,
            lineHeight = 41.sp,
            fontWeight = FontWeight.Bold,
            color = onBackground,
            modifier = Modifier.padding(top = 10.dp)
        )
        Text(
            "The official app of Radio Monash, independent student radio from the Clayton campus of Monash University.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
        Text(
            "Radapp puts the station in your pocket. Listen live, follow the shows you love and read the latest from our Journalism Director, wherever you are. Radio Monash has been on air in various guises since 1972, championing the Melbourne music scene and the students who make it.",
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 22.sp,
            color = onBackground.copy(alpha = 0.85f),
            modifier = Modifier.padding(top = 20.dp)
        )
        Row(
            Modifier
                .padding(top = 18.dp)
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clickable(onClickLabel = "Open in browser") {
                    open(context, "https://www.radiomonash.online")
                },
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Visit radiomonash.online", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Filled.ArrowOutward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

/** An accent dot, the tab name and what it does; not tappable. */
@Composable
private fun WhatWeDoList() {
    val accent = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    Column(
        Modifier.padding(horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        whatWeDo.forEach { (title, detail) ->
            Row(
                Modifier.semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    Modifier
                        .padding(top = 8.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = onBackground)) { append(title) }
                        withStyle(SpanStyle(color = onBackground.copy(alpha = 0.85f))) { append(" : $detail") }
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun ContactCard() {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        ContactRow("Email", "info@radiomonash.online", "mailto:info@radiomonash.online")
        HorizontalDivider(Modifier.padding(start = 14.dp), color = MaterialTheme.colorScheme.outlineVariant)
        ContactRow("Phone", "9905 8257", "tel:0399058257")
    }
}

/** Tapping opens the mail or phone app. */
@Composable
private fun ContactRow(label: String, value: String, link: String) {
    val context = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { open(context, link) }
            .heightIn(min = 46.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun Acknowledgement() {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text("Acknowledgement of Country", style = MaterialTheme.typography.titleSmall)
        Text(
            "Radio Monash recognises the stolen land of the peoples of the Kulin Nation, where our studios are located and we conduct our activities. We pay our respects to Elders past, present and emerging. Sovereignty was never ceded.",
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 20.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
        )
    }
}

@Composable
private fun Footer() {
    val context = LocalContext.current
    Text(
        "Radapp ${appVersion(context, withBuild = false)} · Made by Radio Monash\nRadio Monash Inc. · ABN 86 692 750 357",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 22.dp)
    )
}

// MARK: - Helpers

/** Draws this view some distance higher and gives that space back, so what follows moves up too. */
private fun Modifier.pullUp(distance: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val shift = distance.roundToPx()
    layout(placeable.width, (placeable.height - shift).coerceAtLeast(0)) {
        placeable.place(0, -shift)
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 2.dp, top = 26.dp, bottom = 8.dp)
    )
}

private fun open(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        // no app can open it; nothing to do
    }
}
