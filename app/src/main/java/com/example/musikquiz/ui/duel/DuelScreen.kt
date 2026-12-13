@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.musikquiz.ui.duel

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.musikquiz.R
import com.example.musikquiz.data.TrackInfo
import com.example.musikquiz.data.parsePlaylistId
import com.example.musikquiz.ui.theme.BottomDock
import com.example.musikquiz.ui.theme.Gold
import com.example.musikquiz.ui.theme.Ink
import com.example.musikquiz.ui.theme.MusikQuizTheme
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Connects [DuelScreen] to the ViewModel: state, snackbars and playback effects. */
@Composable
fun DuelRoute(
    viewModel: DuelViewModel,
    onExit: () -> Unit,
    onPlayTrack: (uri: String) -> Unit,
    onPause: () -> Unit,
    onTogglePlayPause: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        val scope = this
        viewModel.effects.collect { effect ->
            when (effect) {
                is DuelEffect.PlayTrack -> onPlayTrack(effect.uri)
                DuelEffect.Pause -> onPause()
                is DuelEffect.ShowMessage -> scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        context.getString(effect.message, *effect.args.toTypedArray())
                    )
                }
                DuelEffect.PlayedSongsReset -> scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result =
                        snackbarHostState.showSnackbar(
                            message = context.getString(R.string.duel_reset_done),
                            actionLabel = context.getString(R.string.undo),
                            duration = SnackbarDuration.Long
                        )
                    if (result == SnackbarResult.ActionPerformed) viewModel.undoResetPlayedSongs()
                }
                is DuelEffect.TeamRemoved -> scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result =
                        snackbarHostState.showSnackbar(
                            message = context.getString(
                                R.string.duel_team_removed,
                                effect.displayName
                            ),
                            actionLabel = context.getString(R.string.undo),
                            duration = SnackbarDuration.Long
                        )
                    if (result == SnackbarResult.ActionPerformed) viewModel.undoRemoveTeam()
                }
            }
        }
    }

    DuelScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        actions =
        DuelActions(
            onExit = onExit,
            onChangePlaylist = viewModel::changePlaylist,
            onRetryPlaylist = viewModel::retryPlaylist,
            onSongCountChange = viewModel::setSongCount,
            onAddTeam = viewModel::addTeam,
            onRenameTeam = viewModel::renameTeam,
            onRemoveTeam = viewModel::removeTeam,
            onStart = viewModel::startGame,
            onNext = viewModel::next,
            onToggleReveal = viewModel::toggleReveal,
            onTogglePlayPause = onTogglePlayPause,
            onScoreChange = viewModel::changeScore,
            onBackToSetup = viewModel::backToSetup,
            onResetPlayed = viewModel::resetPlayedSongs
        )
    )
}

/** Everything the screen can ask for, bundled to keep the composable signatures short. */
data class DuelActions(
    val onExit: () -> Unit = {},
    val onChangePlaylist: (playlistId: String) -> Unit = {},
    val onRetryPlaylist: () -> Unit = {},
    val onSongCountChange: (Int) -> Unit = {},
    val onAddTeam: () -> Unit = {},
    val onRenameTeam: (id: Long, name: String) -> Unit = { _, _ -> },
    val onRemoveTeam: (id: Long, displayName: String) -> Unit = { _, _ -> },
    val onStart: () -> Unit = {},
    val onNext: () -> Unit = {},
    val onToggleReveal: () -> Unit = {},
    val onTogglePlayPause: () -> Unit = {},
    val onScoreChange: (teamId: Long, delta: Int) -> Unit = { _, _ -> },
    val onBackToSetup: () -> Unit = {},
    val onResetPlayed: () -> Unit = {}
)

@Composable
fun DuelScreen(
    state: DuelUiState,
    snackbarHostState: SnackbarHostState,
    actions: DuelActions,
    modifier: Modifier = Modifier
) {
    var confirmEndGame by rememberSaveable { mutableStateOf(false) }

    // Back just leaves: the game is saved and is still there when the screen is opened again.
    // Ending a game is in the menu.
    val onBack = actions.onExit

    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        // Transparent to show the stage backdrop, so the text color must be set explicitly
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            DuelTopBar(
                phase = state.phase,
                onBack = onBack,
                onEndGame = { confirmEndGame = true },
                onResetPlayed = actions.onResetPlayed
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            BottomDock {
                when (state.phase) {
                    DuelPhase.Setup -> SetupBottomBar(state, actions)
                    DuelPhase.Playing -> PlayingBottomBar(state, actions)
                    DuelPhase.Results -> ResultsBottomBar(state, actions)
                }
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = state.phase,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "phase"
        ) { phase ->
            val contentPadding = PaddingValues(16.dp)
            Box(Modifier.padding(padding).fillMaxSize()) {
                when (phase) {
                    DuelPhase.Setup -> SetupContent(state, actions, contentPadding)
                    DuelPhase.Playing -> PlayingContent(state, actions, contentPadding)
                    DuelPhase.Results -> ResultsContent(state, contentPadding)
                }
            }
        }
    }

    if (confirmEndGame) {
        AlertDialog(
            onDismissRequest = { confirmEndGame = false },
            title = { Text(stringResource(R.string.duel_end_game_title)) },
            text = { Text(stringResource(R.string.duel_end_game_text)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmEndGame = false
                    actions.onBackToSetup()
                }) { Text(stringResource(R.string.duel_end_game)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    confirmEndGame = false
                }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun DuelTopBar(
    phase: DuelPhase,
    onBack: () -> Unit,
    onEndGame: () -> Unit,
    onResetPlayed: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    TopAppBar(
        title = { Text(stringResource(R.string.duel_title)) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_ms_arrow_back), stringResource(R.string.back))
            }
        },
        actions = {
            IconButton(onClick = { menuOpen = true }) {
                Icon(
                    painterResource(R.drawable.ic_ms_more_vert),
                    stringResource(R.string.more_options)
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                if (phase == DuelPhase.Playing) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.duel_end_game)) },
                        leadingIcon = {
                            Icon(painterResource(R.drawable.ic_ms_emoji_events), null)
                        },
                        onClick = {
                            menuOpen = false
                            onEndGame()
                        }
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.duel_reset)) },
                    leadingIcon = { Icon(painterResource(R.drawable.ic_ms_restart_alt), null) },
                    onClick = {
                        menuOpen = false
                        onResetPlayed()
                    }
                )
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent
        )
    )
}

// --- Setup ---

@Composable
private fun SetupContent(state: DuelUiState, actions: DuelActions, contentPadding: PaddingValues) {
    var showPlaylistDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "playlist") {
            PlaylistCard(
                playlist = state.playlist,
                onChange = { showPlaylistDialog = true },
                onRetry = actions.onRetryPlaylist
            )
        }
        item(key = "songCount") {
            SongCountCard(songCount = state.songCount, onChange = actions.onSongCountChange)
        }
        item(key = "teamsHeader") {
            Column(Modifier.padding(top = 12.dp)) {
                Text(
                    stringResource(R.string.duel_teams),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    stringResource(R.string.duel_swipe_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        itemsIndexed(state.teams, key = { _, team -> team.id }) { index, team ->
            TeamInputRow(
                team = team,
                number = index + 1,
                canRemove = state.teams.size > 1,
                onRename = { actions.onRenameTeam(team.id, it) },
                onRemove = { actions.onRemoveTeam(team.id, it) },
                modifier = Modifier.animateItem()
            )
        }
        item(key = "addTeam") {
            OutlinedButton(onClick = actions.onAddTeam, modifier = Modifier.fillMaxWidth()) {
                Icon(painterResource(R.drawable.ic_ms_person_add), null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.duel_add_team))
            }
        }
    }

    if (showPlaylistDialog) {
        PlaylistDialog(
            onDismiss = { showPlaylistDialog = false },
            onConfirm = { id ->
                showPlaylistDialog = false
                actions.onChangePlaylist(id)
            }
        )
    }
}

@Composable
private fun PlaylistCard(playlist: PlaylistState, onChange: () -> Unit, onRetry: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_ms_queue_music),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text =
                    playlist.name
                        ?: if (playlist.id == DEFAULT_PLAYLIST_ID) {
                            stringResource(R.string.duel_playlist_default)
                        } else {
                            playlist.id
                        },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val status =
                    when {
                        playlist.isLoading -> stringResource(R.string.duel_playlist_loading)
                        playlist.error == PlaylistError.NotLoggedIn -> stringResource(
                            R.string.duel_playlist_error_login
                        )
                        playlist.error == PlaylistError.LoadFailed -> stringResource(
                            R.string.duel_playlist_error_load
                        )
                        playlist.error == PlaylistError.Empty -> stringResource(
                            R.string.duel_playlist_error_empty
                        )
                        else -> stringResource(R.string.duel_playlist_tracks, playlist.trackCount)
                    }
                Text(
                    status,
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                    if (playlist.error != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
            if (playlist.isLoading) {
                CircularProgressIndicator(Modifier.padding(12.dp).size(24.dp), strokeWidth = 3.dp)
            } else if (playlist.error == PlaylistError.LoadFailed) {
                IconButton(onClick = onRetry) {
                    Icon(
                        painterResource(R.drawable.ic_ms_restart_alt),
                        stringResource(R.string.duel_retry)
                    )
                }
            }
            IconButton(onClick = onChange) {
                Icon(
                    painterResource(R.drawable.ic_ms_link),
                    stringResource(R.string.duel_playlist_change)
                )
            }
        }
    }
}

@Composable
private fun PlaylistDialog(onDismiss: () -> Unit, onConfirm: (playlistId: String) -> Unit) {
    var link by rememberSaveable { mutableStateOf("") }
    var showError by rememberSaveable { mutableStateOf(false) }
    val submit = {
        val id = parsePlaylistId(link)
        if (id != null) onConfirm(id) else showError = true
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(painterResource(R.drawable.ic_ms_queue_music), null) },
        title = { Text(stringResource(R.string.duel_playlist_change)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.duel_playlist_dialog_text))
                OutlinedTextField(
                    value = link,
                    onValueChange = {
                        link = it
                        showError = false
                    },
                    label = { Text(stringResource(R.string.duel_playlist_link_label)) },
                    isError = showError,
                    supportingText =
                    if (showError) {
                        { Text(stringResource(R.string.duel_playlist_invalid)) }
                    } else {
                        null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = submit, enabled = link.isNotBlank()) {
                Text(stringResource(R.string.duel_use))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun SongCountCard(songCount: Int, onChange: (Int) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.duel_song_count),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                FilledTonalIconButton(
                    onClick = { onChange(songCount - 1) },
                    enabled =
                    songCount > MIN_SONGS
                ) {
                    Icon(painterResource(R.drawable.ic_ms_remove), null)
                }
                Text(
                    songCount.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(min = 48.dp)
                )
                FilledTonalIconButton(
                    onClick = { onChange(songCount + 1) },
                    enabled =
                    songCount < MAX_SONGS
                ) {
                    Icon(painterResource(R.drawable.ic_ms_add), null)
                }
            }
            val sliderState =
                rememberSliderState(
                    songCount.toFloat(),
                    MAX_SONGS - MIN_SONGS - 1,
                    MIN_SONGS.toFloat()..MAX_SONGS.toFloat()
                )
            // Follow changes made with the -/+ buttons
            LaunchedEffect(songCount) { sliderState.value = songCount.toFloat() }
            Slider(state = sliderState, onValueChange = { onChange(it.roundToInt()) })
        }
    }
}

@Composable
private fun TeamInputRow(
    team: Team,
    number: Int,
    canRemove: Boolean,
    onRename: (String) -> Unit,
    onRemove: (displayName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val displayName = teamDisplayName(team, number)
    val dismissState = rememberSwipeToDismissBoxState()
    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        gesturesEnabled = canRemove,
        onDismiss = { onRemove(displayName) },
        backgroundContent = {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        MaterialTheme.colorScheme.errorContainer,
                        RoundedCornerShape(12.dp)
                    )
            ) {
                Icon(
                    painterResource(R.drawable.ic_ms_delete),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    ) {
        Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 8.dp)
            ) {
                OutlinedTextField(
                    value = team.name,
                    onValueChange = onRename,
                    label = { Text(stringResource(R.string.duel_team_name_label)) },
                    placeholder = { Text(stringResource(R.string.duel_team_placeholder, number)) },
                    singleLine = true,
                    keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onRemove(displayName) }, enabled = canRemove) {
                    Icon(
                        painterResource(R.drawable.ic_ms_delete),
                        stringResource(R.string.duel_remove_team)
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupBottomBar(state: DuelUiState, actions: DuelActions) {
    Button(
        onClick = actions.onStart,
        enabled = state.canStart,
        modifier = Modifier.fillMaxWidth().height(56.dp)
    ) {
        Icon(painterResource(R.drawable.ic_ms_play_arrow), null)
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.duel_start), style = MaterialTheme.typography.titleMedium)
    }
}

// --- Playing ---

@Composable
private fun PlayingContent(
    state: DuelUiState,
    actions: DuelActions,
    contentPadding: PaddingValues
) {
    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "progress") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.duel_song_progress, state.songsPlayed, state.songCount),
                    style = MaterialTheme.typography.titleMedium
                )
                LinearProgressIndicator(
                    progress = { state.songsPlayed / state.songCount.toFloat() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item(key = "card") {
            SongCard(
                track = state.currentTrack,
                isRevealed = state.isRevealed,
                onClick = actions.onToggleReveal
            )
        }
        item(key = "scoresHeader") {
            Text(
                stringResource(R.string.duel_scores),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        itemsIndexed(state.teams, key = { _, team -> team.id }) { index, team ->
            ScoreRow(
                name = teamDisplayName(team, index + 1),
                score = team.score,
                onScoreChange = { actions.onScoreChange(team.id, it) }
            )
        }
    }
}

/** A card that flips (rotates around the Y axis) between "tap to reveal" and the song details. */
@Composable
private fun SongCard(track: TrackInfo?, isRevealed: Boolean, onClick: () -> Unit) {
    val rotation = remember { Animatable(0f) }
    // A new song hides instantly, so its title never shows during the flip back
    LaunchedEffect(track?.id) { rotation.snapTo(0f) }
    LaunchedEffect(isRevealed) {
        rotation.animateTo(if (isRevealed) 180f else 0f, tween(durationMillis = 400))
    }

    val showBack = rotation.value > 90f
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        // Hidden: a dark panel. Revealed: solid lavender with dark text
        colors =
        if (showBack) {
            CardDefaults.cardColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            )
        } else {
            CardDefaults.cardColors(
                containerColor = colors.surfaceContainerHigh,
                contentColor = colors.onSurface
            )
        },
        border = if (showBack) {
            null
        } else {
            BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            )
        },
        modifier =
        Modifier
            .fillMaxWidth()
            .height(220.dp)
            .graphicsLayer {
                rotationY = rotation.value
                cameraDistance = 12f * density
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier =
            Modifier
                .fillMaxSize()
                .padding(20.dp)
                // Counter-rotate the back face so its text isn't mirrored
                .graphicsLayer { rotationY = if (showBack) 180f else 0f }
        ) {
            if (showBack && track != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        track.name,
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        track.artists.joinToString(", "),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(R.string.duel_hide_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = Ink.copy(alpha = 0.7f)
                    )
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        painterResource(R.drawable.ic_ms_visibility),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(R.string.duel_reveal_hint),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreRow(name: String, score: Int, onScoreChange: (delta: Int) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
        ) {
            Text(
                name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            FilledTonalIconButton(onClick = { onScoreChange(-1) }, enabled = score > 0) {
                Icon(
                    painterResource(R.drawable.ic_ms_remove),
                    stringResource(R.string.duel_score_remove, name)
                )
            }
            Text(
                score.toString(),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 56.dp)
            )
            FilledIconButton(onClick = { onScoreChange(1) }, modifier = Modifier.size(48.dp)) {
                Icon(
                    painterResource(R.drawable.ic_ms_add),
                    stringResource(R.string.duel_score_add, name)
                )
            }
        }
    }
}

@Composable
private fun PlayingBottomBar(state: DuelUiState, actions: DuelActions) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FilledTonalIconButton(
            onClick = actions.onTogglePlayPause,
            modifier = Modifier.size(56.dp)
        ) {
            if (state.isPaused) {
                Icon(painterResource(R.drawable.ic_ms_play_arrow), stringResource(R.string.play))
            } else {
                Icon(painterResource(R.drawable.ic_ms_pause), stringResource(R.string.pause))
            }
        }
        Button(onClick = actions.onNext, modifier = Modifier.weight(1f).height(56.dp)) {
            if (state.isLastSong) {
                Icon(painterResource(R.drawable.ic_ms_emoji_events), null)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.duel_show_results),
                    style = MaterialTheme.typography.titleMedium
                )
            } else {
                Icon(painterResource(R.drawable.ic_ms_skip_next), null)
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.duel_next_song),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

// --- Results ---

@Composable
private fun ResultsContent(state: DuelUiState, contentPadding: PaddingValues) {
    val names = state.teams.mapIndexed { index, team ->
        team.id to teamDisplayName(team, index + 1)
    }.toMap()
    val ranked = rankTeams(state.teams)
    val winners = ranked.filter { it.rank == 1 }.map { names.getValue(it.team.id) }

    LazyColumn(
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "header") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 16.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                    Modifier
                        .size(104.dp)
                        .clip(CircleShape)
                        .background(Gold)
                ) {
                    Icon(
                        painterResource(R.drawable.ic_ms_emoji_events),
                        contentDescription = null,
                        tint = Ink,
                        modifier = Modifier.size(56.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    stringResource(R.string.duel_results_title),
                    style = MaterialTheme.typography.displaySmall
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(
                        if (winners.size > 1) R.string.duel_tie else R.string.duel_winner,
                        winners.joinToString(", ")
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    textAlign = TextAlign.Center
                )
            }
        }
        itemsIndexed(ranked, key = { _, it -> it.team.id }) { _, (team, rank) ->
            val isWinner = rank == 1
            Card(
                colors =
                CardDefaults.cardColors(
                    containerColor =
                    if (isWinner) Gold else MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = if (isWinner) Ink else MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        medalFor(rank),
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(40.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        names.getValue(team.id),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = if (isWinner) FontWeight.Bold else null,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        stringResource(R.string.duel_points, team.score),
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultsBottomBar(state: DuelUiState, actions: DuelActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = actions.onStart,
            enabled = state.canStart,
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Icon(painterResource(R.drawable.ic_ms_restart_alt), null)
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.duel_play_again),
                style = MaterialTheme.typography.titleMedium
            )
        }
        OutlinedButton(onClick = actions.onBackToSetup, modifier = Modifier.fillMaxWidth()) {
            Icon(painterResource(R.drawable.ic_ms_group), null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.duel_change_setup))
        }
    }
}

// --- Helpers ---

data class RankedTeam(val team: Team, val rank: Int)

/** Sorts by score; tied teams share a rank (1, 1, 3, …). */
fun rankTeams(teams: List<Team>): List<RankedTeam> =
    teams.sortedByDescending { it.score }.map { team ->
        RankedTeam(team, rank = 1 + teams.count { it.score > team.score })
    }

private fun medalFor(rank: Int) = when (rank) {
    1 -> "🥇"
    2 -> "🥈"
    3 -> "🥉"
    else -> rank.toString()
}

@Composable
private fun teamDisplayName(team: Team, number: Int): String =
    team.name.trim().ifEmpty { stringResource(R.string.duel_team_placeholder, number) }

// --- Previews ---

private val previewTeams = listOf(Team(1, "Rävarna", 7), Team(2, "", 4), Team(3, "Ugglorna", 7))
private val previewTrack = TrackInfo("1", "Dancing Queen", "spotify:track:1", listOf("ABBA"))

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun SetupPreview() {
    MusikQuizTheme {
        DuelScreen(
            state = DuelUiState(
                playlist = PlaylistState(name = "Svenska hits", trackCount = 120),
                teams = previewTeams
            ),
            snackbarHostState = remember { SnackbarHostState() },
            actions = DuelActions()
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun PlayingPreview() {
    MusikQuizTheme {
        DuelScreen(
            state =
            DuelUiState(
                phase = DuelPhase.Playing,
                playlist = PlaylistState(trackCount = 120),
                teams = previewTeams,
                songsPlayed = 6,
                currentTrack = previewTrack
            ),
            snackbarHostState = remember { SnackbarHostState() },
            actions = DuelActions()
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun ResultsPreview() {
    MusikQuizTheme {
        DuelScreen(
            state = DuelUiState(
                phase = DuelPhase.Results,
                playlist = PlaylistState(trackCount = 120),
                teams = previewTeams
            ),
            snackbarHostState = remember { SnackbarHostState() },
            actions = DuelActions()
        )
    }
}
