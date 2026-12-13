package com.example.musikquiz.ui.menu

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.musikquiz.R
import com.example.musikquiz.ui.theme.MusikQuizTheme

enum class GameMode(
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
    @param:DrawableRes val icon: Int
) {
    Hitster(
        R.string.mode_hitster_title,
        R.string.mode_hitster_description,
        R.drawable.ic_ms_qr_code_scanner
    ),
    Categories(
        R.string.mode_categories_title,
        R.string.mode_categories_description,
        R.drawable.ic_ms_grid_view
    ),
    Duel(R.string.mode_duel_title, R.string.mode_duel_description, R.drawable.ic_ms_swords)
}

@Composable
fun MainMenuScreen(
    state: MainMenuUiState,
    onModeSelected: (GameMode) -> Unit,
    onLoginClick: () -> Unit,
    onLoginErrorShown: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val loginFailedMessage = state.loginError?.let {
        stringResource(R.string.spotify_login_failed, it)
    }
    LaunchedEffect(loginFailedMessage) {
        if (loginFailedMessage != null) {
            snackbarHostState.showSnackbar(loginFailedMessage)
            onLoginErrorShown()
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = { SpotifyLoginBar(isLoggedIn = state.isLoggedIn, onLoginClick = onLoginClick) }
    ) { innerPadding ->
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .background(BackgroundGradient)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MenuHeader()
            Spacer(Modifier.height(8.dp))
            GameMode.entries.forEach { mode ->
                GameModeCard(mode = mode, onClick = { onModeSelected(mode) })
            }
        }
    }
}

private val BackgroundGradient =
    Brush.verticalGradient(listOf(Color(0xFF1C1A2E), Color(0xFF121212), Color(0xFF121212)))

@Composable
private fun MenuHeader() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier =
            Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_ms_music_note),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.main_header),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.menu_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GameModeCard(mode: GameMode, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val (iconContainer, iconColor) =
        when (mode) {
            GameMode.Hitster -> colors.tertiaryContainer to colors.onTertiaryContainer
            GameMode.Categories -> colors.primaryContainer to colors.onPrimaryContainer
            GameMode.Duel -> colors.secondaryContainer to colors.onSecondaryContainer
        }

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier =
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(iconContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(mode.icon),
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(mode.title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(mode.description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SpotifyLoginBar(isLoggedIn: Boolean, onLoginClick: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isLoggedIn) {
                Row(
                    modifier = Modifier.height(56.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_check_circle),
                        contentDescription = null,
                        tint = SpotifyGreen
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.spotify_logged_in),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else {
                Button(
                    onClick = onLoginClick,
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_login),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.spotify_login),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.spotify_login_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private val SpotifyGreen = Color(0xFF1ED760)

@Preview(showBackground = true, backgroundColor = 0xFF121212, heightDp = 780)
@Composable
private fun MainMenuLoggedOutPreview() {
    MusikQuizTheme {
        MainMenuScreen(MainMenuUiState(), onModeSelected = {
        }, onLoginClick = {}, onLoginErrorShown = {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF121212, heightDp = 780)
@Composable
private fun MainMenuLoggedInPreview() {
    MusikQuizTheme {
        MainMenuScreen(
            MainMenuUiState(accessToken = "preview"),
            onModeSelected = {},
            onLoginClick = {},
            onLoginErrorShown = {}
        )
    }
}
