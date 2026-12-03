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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(navController: NavController, savedArticleCount: Int = 0) {
    Scaffold(
        topBar = {
            TopAppBar(title = {Text("Library")})
        }
    ) {innerPadding ->
        LazyColumn(contentPadding = innerPadding) {
            item {
                ListItem(
                    headlineContent = { Text("Liked Songs") },
                    leadingContent = { Icon(Icons.Filled.Favorite, contentDescription = null) },
                    modifier = Modifier.clickable { navController.navigate("favorites") }
                )
            }
            item {
                ListItem(
                    headlineContent = { Text("Listening Stats") },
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
