package com.radmon.radmonradio.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LibraryScreen(
    navController: NavController,
    likedSongCount: Int = 0,
    savedArticleCount: Int = 0,
    followedShowCount: Int = 0
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        LazyColumn(contentPadding = innerPadding) {
            item { LibraryTopBar() }
            item {
                ListItem(
                    headlineContent = { Text("Liked Songs") },
                    leadingContent = { Icon(Icons.Filled.Favorite, contentDescription = null) },
                    trailingContent = { if (likedSongCount > 0) Text("$likedSongCount") },
                    modifier = Modifier.clickable { navController.navigate("favorites") }
                )
            }
            item {
                ListItem(
                    headlineContent = { Text("Listening Statistics") },
                    leadingContent = { Icon(Icons.Filled.BarChart, contentDescription = null) },
                    modifier = Modifier.clickable { navController.navigate("statistics") }
                )
            }
            item {
                ListItem(
                    headlineContent = { Text("Saved Articles") },
                    leadingContent = { Icon(Icons.Filled.Bookmark, contentDescription = null) },
                    // how many are saved, like the iOS library row
                    trailingContent = { if (savedArticleCount > 0) Text("$savedArticleCount") },
                    modifier = Modifier.clickable { navController.navigate("savedArticles") }
                )
            }
            item {
                ListItem(
                    headlineContent = { Text("Followed Shows") },
                    leadingContent = {
                        Icon(
                            Icons.Filled.Notifications,
                            contentDescription = null
                        )
                    },
                    trailingContent = { if (followedShowCount > 0) Text("$followedShowCount") },
                    modifier = Modifier.clickable { navController.navigate("followedShows") }
                )
            }
            item { HorizontalDivider() }
            item {
                ListItem(
                    headlineContent = { Text("Settings") },
                    leadingContent = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    modifier = Modifier.clickable { navController.navigate("settings") }
                )
            }
        }
    }
}

/** Large title, matching the Schedule and Journalism headers. */
@Composable
private fun LibraryTopBar() {
    Column(Modifier.fillMaxWidth()) {
        Spacer(Modifier.height(16.dp))
        Text(
            "Library",
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 28.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(Modifier.height(12.dp))
    }
}
