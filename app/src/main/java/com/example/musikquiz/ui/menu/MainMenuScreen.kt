package com.example.musikquiz.ui.menu

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.musikquiz.R
import com.example.musikquiz.ui.theme.BottomDock
import com.example.musikquiz.ui.theme.MusikQuizTheme
import com.example.musikquiz.ui.theme.StageBackground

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
        // Transparent to show the stage backdrop, so the text color must be set explicitly
        contentColor = MaterialTheme.colorScheme.onBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = { SpotifyLoginBar(isLoggedIn = state.isLoggedIn, onLoginClick = onLoginClick) }
    ) { innerPadding ->
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            MenuHeader()
            Spacer(Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.menu_subtitle).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            GameMode.entries.forEach { mode ->
                GameModeCard(mode = mode, onClick = { onModeSelected(mode) })
            }
        }
    }
}

/** Logo mark, then the title poster style: a small spaced-out OLIVERS over a big MUSIKQUIZ. */
@Composable
private fun MenuHeader() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier =
            Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_ms_music_note),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(Modifier.height(28.dp))
        Text(
            text = stringResource(R.string.main_header_owner).uppercase(),
            style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 0.4.em),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // Scales to fill the width, like a poster headline, on any phone size
        BasicText(
            text = stringResource(R.string.main_header).uppercase(),
            style = MaterialTheme.typography.displayLarge.copy(
                color = MaterialTheme.colorScheme.primary
            ),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 32.sp, maxFontSize = 96.sp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** A big, easy-to-hit card per game mode: lavender icon tile, title, description and an arrow. */
@Composable
private fun GameModeCard(mode: GameMode, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainer),
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier =
                Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(mode.icon),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(mode.title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(mode.description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                painter = painterResource(R.drawable.ic_ms_arrow_forward),
                contentDescription = null,
                tint = colors.primary
            )
        }
    }
}

@Composable
private fun SpotifyLoginBar(isLoggedIn: Boolean, onLoginClick: () -> Unit) {
    BottomDock {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isLoggedIn) {
                Row(
                    modifier = Modifier.height(48.dp),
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
                Button(onClick = onLoginClick, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_login),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.spotify_login),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Spacer(Modifier.height(8.dp))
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

@Preview(heightDp = 800)
@Composable
private fun MainMenuLoggedOutPreview() {
    MusikQuizTheme {
        StageBackground {
            MainMenuScreen(MainMenuUiState(), onModeSelected = {
            }, onLoginClick = {}, onLoginErrorShown = {})
        }
    }
}

@Preview(heightDp = 800)
@Composable
private fun MainMenuLoggedInPreview() {
    MusikQuizTheme {
        StageBackground {
            MainMenuScreen(
                MainMenuUiState(accessToken = "preview"),
                onModeSelected = {},
                onLoginClick = {},
                onLoginErrorShown = {}
            )
        }
    }
}
