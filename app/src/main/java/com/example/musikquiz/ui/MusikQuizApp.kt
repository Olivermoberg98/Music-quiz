package com.example.musikquiz.ui

import android.app.Application
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.musikquiz.data.PlayerSnapshot
import com.example.musikquiz.data.SpotifyPlayer
import com.example.musikquiz.ui.categories.CategoriesRoute
import com.example.musikquiz.ui.categories.CategoriesViewModel
import com.example.musikquiz.ui.duel.DuelRoute
import com.example.musikquiz.ui.duel.DuelViewModel
import com.example.musikquiz.ui.hitster.HitsterRoute
import com.example.musikquiz.ui.hitster.HitsterViewModel
import com.example.musikquiz.ui.menu.GameMode
import com.example.musikquiz.ui.menu.MainMenuScreen
import com.example.musikquiz.ui.menu.MainMenuViewModel
import com.example.musikquiz.ui.theme.StageBackground
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private object Routes {
    const val MENU = "menu"
    const val HITSTER = "hitster"
    const val CATEGORIES = "categories"
    const val DUEL = "duel"
}

/**
 * The whole app: one activity, one Spotify connection ([player]) and a screen per destination.
 * Each game screen's ViewModel lives as long as the screen is on the back stack; what must
 * outlive that (current card, Duel game, answer bar) is saved by the ViewModels themselves.
 */
@Composable
fun MusikQuizApp(
    menuViewModel: MainMenuViewModel,
    player: SpotifyPlayer,
    onLoginClick: () -> Unit,
    navController: NavHostController = rememberNavController()
) {
    val menuState by menuViewModel.uiState.collectAsStateWithLifecycle()
    val application = LocalContext.current.applicationContext as Application

    // One backdrop for all screens, so it stays still while screens fade in and out
    StageBackground {
        NavHost(
            navController = navController,
            startDestination = Routes.MENU,
            enterTransition = { fadeIn(tween(250)) },
            exitTransition = { fadeOut(tween(250)) }
        ) {
            composable(Routes.MENU) {
                MainMenuScreen(
                    state = menuState,
                    onModeSelected = { mode ->
                        val route =
                            when (mode) {
                                GameMode.Hitster -> Routes.HITSTER
                                GameMode.Categories -> Routes.CATEGORIES
                                GameMode.Duel -> Routes.DUEL
                            }
                        navController.navigate(route) { launchSingleTop = true }
                    },
                    onLoginClick = onLoginClick,
                    onLoginErrorShown = menuViewModel::onLoginErrorShown
                )
            }

            composable(Routes.HITSTER) {
                val viewModel = viewModel { HitsterViewModel(application, menuState.accessToken) }
                FollowPlayer(
                    player = player,
                    onConnectionChanged = viewModel::onSpotifyConnectionChanged,
                    onState = {
                        viewModel.onPlayerState(
                            it.trackUri,
                            it.trackName,
                            it.artists,
                            it.imageUri,
                            it.isPaused
                        )
                    }
                )
                HitsterRoute(
                    viewModel = viewModel,
                    // Ignore a second tap while the screen is already closing
                    onBack = dropUnlessResumed { navController.popBackStack() },
                    onPlayTrack = player::play,
                    onLoadCover = { trackUri, imageUri ->
                        player.loadImage(imageUri) {
                            viewModel.onCoverLoaded(trackUri, it.asImageBitmap())
                        }
                    },
                    onTogglePlayPause = player::togglePlayPause
                )
            }

            composable(Routes.CATEGORIES) {
                val viewModel = viewModel { CategoriesViewModel(application) }
                FollowPlayer(
                    player = player,
                    onConnectionChanged = viewModel::onSpotifyConnectionChanged,
                    onState = { viewModel.onPlayerState(it.trackUri, it.isPaused) }
                )
                CategoriesRoute(
                    viewModel = viewModel,
                    onBack = dropUnlessResumed { navController.popBackStack() },
                    onPlayTrack = player::play,
                    onTogglePlayPause = player::togglePlayPause
                )
            }

            composable(Routes.DUEL) {
                val viewModel = viewModel { DuelViewModel(application, menuState.accessToken) }
                FollowPlayer(
                    player = player,
                    onConnectionChanged = viewModel::onSpotifyConnectionChanged,
                    onState = { viewModel.onPlayerState(it.isPaused) }
                )
                DuelRoute(
                    viewModel = viewModel,
                    onExit = dropUnlessResumed { navController.popBackStack() },
                    onPlayTrack = player::play,
                    onPause = player::pause,
                    onTogglePlayPause = player::togglePlayPause
                )
            }
        }
    }
}

/** Opens the Spotify connection (if needed) and forwards its state while the screen is shown. */
@Composable
private fun FollowPlayer(
    player: SpotifyPlayer,
    onConnectionChanged: (Boolean) -> Unit,
    onState: (PlayerSnapshot) -> Unit
) {
    val currentOnConnectionChanged by rememberUpdatedState(onConnectionChanged)
    val currentOnState by rememberUpdatedState(onState)
    LaunchedEffect(player) {
        player.ensureConnected()
        launch {
            player.state
                .map { it.isConnected }
                .distinctUntilChanged()
                .collect { currentOnConnectionChanged(it) }
        }
        player.state.collect { currentOnState(it) }
    }
}
