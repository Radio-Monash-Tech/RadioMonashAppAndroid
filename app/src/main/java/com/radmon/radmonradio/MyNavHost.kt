package com.radmon.radmonradio

import androidx.compose.foundation.layout.consumeWindowInsets
import android.content.Context
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.media3.session.MediaController
import androidx.navigation.NavHostController
import androidx.navigation.navArgument
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.radmon.radmonradio.ui.screens.ArticlesScreen
import com.radmon.radmonradio.ui.screens.FavoritesScreen
import com.radmon.radmonradio.ui.screens.LibraryScreen
import com.radmon.radmonradio.ui.screens.journalism.SavedArticlesScreen
import com.radmon.radmonradio.ui.screens.journalism.article.ArticleScreen
import com.radmon.radmonradio.ui.screens.schedule.ScheduleScreen
import com.radmon.radmonradio.ui.screens.schedule.ShowDetailScreen
import com.radmon.radmonradio.ui.screens.SearchScreen
import com.radmon.radmonradio.ui.screens.statistics.StatisticsScreen
import com.radmon.radmonradio.ui.screens.ModernRadioScreen
import com.radmon.radmonradio.ui.screens.schedule.FollowedShowsScreen
import com.radmon.radmonradio.ui.screens.settings.AboutScreen
import com.radmon.radmonradio.ui.screens.settings.SettingsScreen

@Composable
//creating navhost
fun MyNavHost(
    innerPadding: PaddingValues,
    navController: NavHostController,
    uiState: RadioUiState,
    mediaController: MediaController?,
    radioViewModel: RadioViewModel,
    scheduleViewModel: ScheduleViewModel,
    journalismViewModel: JournalismViewModel
){
    NavHost(
        navController = navController,
        modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
        startDestination =

            "radio"
    ) {
        //composables for all the screens
        composable("radio") {
            ModernRadioScreen(
                uiState = uiState,
                mediaController = mediaController,
                viewModel = radioViewModel
            )
        }
        composable("statistics") {
            val likes by radioViewModel.favorites.collectAsStateWithLifecycle(initialValue = emptyList())
            val schedule by scheduleViewModel.uiState.collectAsStateWithLifecycle()
            StatisticsScreen(
                likes = likes,
                scheduledShows = schedule.shows,
                onOpenShow = { seriesId -> navController.navigate("show/$seriesId") },
                onOpenLikedSongs = { navController.navigate("favorites") },
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("favorites") {
            FavoritesScreen(
                onNavigateBack = { navController.popBackStack() },
                viewModel = radioViewModel
            )
        }
        composable("articles") {
            ArticlesScreen(
                viewModel = journalismViewModel,
                onOpenArticle = { articleId -> navController.navigate("article/$articleId") }
            )
        }
        composable(
            "article/{articleId}",
            arguments = listOf(navArgument("articleId") { type = NavType.StringType })
        ) { backStackEntry ->
            val articleId = backStackEntry.arguments?.getString("articleId").orEmpty()
            ArticleScreen(
                articleId = articleId,
                viewModel = journalismViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("schedule") {
            ScheduleScreen(
                viewModel = scheduleViewModel,
                onShowSelected = { seriesId -> navController.navigate("show/$seriesId") }
            )
        }
        composable(
            "show/{seriesId}",
            arguments = listOf(navArgument("seriesId") { type = NavType.StringType })
        ) { backStackEntry ->
            val seriesId = backStackEntry.arguments?.getString("seriesId").orEmpty()
            ShowDetailScreen(
                seriesId = seriesId,
                scheduleViewModel = scheduleViewModel,
                mediaController = mediaController,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("library") {
            val savedArticles by journalismViewModel.savedArticles.collectAsStateWithLifecycle()
            val likedSongs by radioViewModel.favorites.collectAsStateWithLifecycle(initialValue = emptyList())
            val schedule by scheduleViewModel.uiState.collectAsStateWithLifecycle()
            LibraryScreen(
                navController = navController,
                likedSongCount = likedSongs.size,
                savedArticleCount = savedArticles.size,
                followedShowCount = schedule.followedIds.size
            )
        }
        composable("savedArticles") {
            SavedArticlesScreen(
                viewModel = journalismViewModel,
                onOpenArticle = { articleId -> navController.navigate("article/$articleId") },
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("followedShows") {
            FollowedShowsScreen(
                viewModel = scheduleViewModel,
                onOpenShow = { seriesId -> navController.navigate("show/$seriesId") },
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable("settings") {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenAbout = { navController.navigate("about") }
            )
        }
        composable("about") {
            AboutScreen(onNavigateBack = { navController.popBackStack() })
        }
        composable("search") {
            SearchScreen(
                // the tab bar already covers that much of the keyboard, so the field sits right on top of it
                modifier = Modifier.consumeWindowInsets(PaddingValues(bottom = innerPadding.calculateBottomPadding())),
                radioViewModel = radioViewModel,
                scheduleViewModel = scheduleViewModel,
                journalismViewModel = journalismViewModel,
                onOpenShow = { seriesId -> navController.navigate("show/$seriesId") },
                onOpenArticle = { articleId -> navController.navigate("article/$articleId") }
            )
        }
    }
}
