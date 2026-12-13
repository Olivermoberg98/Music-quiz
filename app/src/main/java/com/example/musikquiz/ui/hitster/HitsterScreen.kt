@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.musikquiz.ui.hitster

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.musikquiz.R
import com.example.musikquiz.ui.scanner.QrScanner
import com.example.musikquiz.ui.theme.BottomDock
import com.example.musikquiz.ui.theme.MusikQuizTheme
import kotlinx.coroutines.launch

/** Connects [HitsterScreen] to the ViewModel: state, snackbars and playback effects. */
@Composable
fun HitsterRoute(
    viewModel: HitsterViewModel,
    onBack: () -> Unit,
    onPlayTrack: (uri: String) -> Unit,
    onLoadCover: (trackUri: String, imageUri: String) -> Unit,
    onTogglePlayPause: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(viewModel) {
        val scope = this
        viewModel.effects.collect { effect ->
            when (effect) {
                is HitsterEffect.PlayTrack -> onPlayTrack(effect.uri)
                is HitsterEffect.LoadCover -> onLoadCover(effect.trackUri, effect.imageUri)
                is HitsterEffect.ShowMessage -> scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(context.getString(effect.message))
                }
            }
        }
    }

    HitsterScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onScanned = viewModel::onScanned,
        onCancelCountdown = viewModel::cancelCountdown,
        onToggleReveal = viewModel::toggleReveal,
        onTogglePlayPause = onTogglePlayPause
    )
}

@Composable
fun HitsterScreen(
    state: HitsterUiState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onScanned: (String) -> Boolean,
    onCancelCountdown: () -> Unit,
    onToggleReveal: () -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    var scanning by rememberSaveable { mutableStateOf(false) }

    Box(modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            // Transparent to show the stage backdrop, so the text color must be set explicitly
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.hitster_title)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                painterResource(R.drawable.ic_ms_arrow_back),
                                stringResource(R.string.back)
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    )
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                BottomDock {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.card != null) {
                            FilledTonalIconButton(
                                onClick = onTogglePlayPause,
                                modifier = Modifier.size(56.dp)
                            ) {
                                if (state.isPaused) {
                                    Icon(
                                        painterResource(R.drawable.ic_ms_play_arrow),
                                        stringResource(R.string.play)
                                    )
                                } else {
                                    Icon(
                                        painterResource(R.drawable.ic_ms_pause),
                                        stringResource(R.string.pause)
                                    )
                                }
                            }
                        }
                        Button(onClick = {
                            scanning = true
                        }, modifier = Modifier.weight(1f).height(56.dp)) {
                            Icon(painterResource(R.drawable.ic_ms_qr_code_scanner), null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(
                                    if (state.card ==
                                        null
                                    ) {
                                        R.string.hitster_scan
                                    } else {
                                        R.string.hitster_scan_next
                                    }
                                ),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) {
                val card = state.card
                if (card == null) {
                    EmptyState()
                } else {
                    CardContent(
                        card = card,
                        isRevealed = state.isRevealed,
                        isPlaying = !state.isPaused,
                        onToggleReveal = onToggleReveal
                    )
                }
            }
        }

        // Full-screen overlays, drawn over the Scaffold
        AnimatedVisibility(visible = state.countdown != null, enter = fadeIn(), exit = fadeOut()) {
            Countdown(seconds = state.countdown ?: 1, onCancel = onCancelCountdown)
        }
        if (scanning) {
            BackHandler { scanning = false }
            QrScanner(
                onCode = { code ->
                    onScanned(code).also { accepted -> if (accepted) scanning = false }
                },
                onClose = { scanning = false },
                rejectedMessage = stringResource(R.string.hitster_not_a_track)
            )
        }
    }
}

@Composable
private fun EmptyState() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(32.dp)
    ) {
        Icon(
            painterResource(R.drawable.ic_ms_qr_code_scanner),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(96.dp)
        )
        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(R.string.hitster_empty_title),
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.hitster_empty_text),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CardContent(
    card: HitsterCard,
    isRevealed: Boolean,
    isPlaying: Boolean,
    onToggleReveal: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        // The cover gives the album away, so a spinning record stands in until the answer is shown
        Box(
            contentAlignment = Alignment.Center,
            modifier =
            Modifier
                .widthIn(max = 280.dp)
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            val cover = card.cover
            if (isRevealed && cover != null) {
                Image(
                    bitmap = cover,
                    contentDescription = stringResource(R.string.hitster_cover),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(MaterialTheme.shapes.extraLarge)
                )
            } else {
                VinylRecord(spinning = isPlaying, modifier = Modifier.fillMaxSize())
            }
        }

        Spacer(Modifier.height(24.dp))
        AnimatedContent(
            targetState = isRevealed,
            transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.9f)) togetherWith fadeOut() },
            label = "answer"
        ) { revealed ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (revealed) Answer(card) else HiddenAnswer()
            }
        }

        Spacer(Modifier.height(24.dp))
        OutlinedButton(onClick = onToggleReveal) {
            Icon(
                painterResource(
                    if (isRevealed) R.drawable.ic_ms_visibility_off else R.drawable.ic_ms_visibility
                ),
                null
            )
            Spacer(Modifier.width(8.dp))
            Text(stringResource(if (isRevealed) R.string.hitster_hide else R.string.hitster_reveal))
        }
    }
}

@Composable
private fun HiddenAnswer() {
    Text(
        stringResource(R.string.hitster_hidden_year),
        style = YearStyle(),
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    )
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.hitster_hidden_song),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun Answer(card: HitsterCard) {
    when (card.yearStatus) {
        YearStatus.Loading -> CircularProgressIndicator(Modifier.padding(12.dp))
        YearStatus.Loaded ->
            Text(
                card.year.orEmpty(),
                style = YearStyle(),
                color = MaterialTheme.colorScheme.primary
            )
        YearStatus.Unavailable ->
            Text(
                stringResource(R.string.hitster_year_unknown),
                style = MaterialTheme.typography.headlineMedium
            )
        YearStatus.NotLoggedIn ->
            Text(
                stringResource(R.string.hitster_year_login),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
    }
    Spacer(Modifier.height(8.dp))
    Text(
        card.name ?: stringResource(R.string.hitster_loading),
        style = MaterialTheme.typography.headlineSmall,
        textAlign = TextAlign.Center
    )
    card.artists?.let {
        Spacer(Modifier.height(4.dp))
        Text(
            it,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun Countdown(seconds: Int, onCancel: () -> Unit) {
    BackHandler(onBack = onCancel)
    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.95f),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                stringResource(R.string.hitster_get_ready),
                style = MaterialTheme.typography.headlineMedium
            )
            AnimatedContent(
                targetState = seconds,
                transitionSpec = {
                    (fadeIn() + scaleIn(initialScale = 1.6f)) togetherWith fadeOut()
                },
                label = "countdown"
            ) { value ->
                Text(
                    value.toString(),
                    style =
                    MaterialTheme.typography.displayLarge.copy(
                        fontSize = 180.sp,
                        lineHeight = 190.sp
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            TextButton(onClick = onCancel) { Text(stringResource(R.string.cancel)) }
        }
    }
}

/** The year is the answer everyone waits for: make it huge. */
@Composable
private fun YearStyle() =
    MaterialTheme.typography.displayLarge.copy(fontSize = 96.sp, lineHeight = 100.sp)

/**
 * A vinyl record drawn in code: grooves, a sheen and a lavender label. It turns while
 * the song plays and stops where it is when paused.
 */
@Composable
private fun VinylRecord(spinning: Boolean, modifier: Modifier = Modifier) {
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(spinning) {
        while (spinning) {
            rotation.animateTo(
                rotation.value + 360f,
                tween(durationMillis = 3000, easing = LinearEasing)
            )
            rotation.snapTo(rotation.value % 360f)
        }
    }
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2
            drawCircle(Color(0xFF09070D), radius)
            // Grooves
            var r = radius * 0.94f
            while (r > radius * 0.4f) {
                drawCircle(Color.White.copy(alpha = 0.045f), r, style = Stroke(width = 1.dp.toPx()))
                r -= radius * 0.045f
            }
            // Light catching the grooves, fixed in place like a real lamp above the record
            drawCircle(
                Brush.sweepGradient(
                    listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.10f),
                        Color.Transparent,
                        Color.Transparent,
                        Color.White.copy(alpha = 0.07f),
                        Color.Transparent
                    )
                ),
                radius
            )
            drawCircle(
                Color.White.copy(alpha = 0.08f),
                radius,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
        // The label turns with the record
        Box(
            contentAlignment = Alignment.Center,
            modifier =
            Modifier
                .fillMaxSize(0.36f)
                .graphicsLayer { rotationZ = rotation.value }
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        ) {
            Icon(
                painterResource(R.drawable.ic_ms_music_note),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.fillMaxSize(0.5f)
            )
            Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF09070D)))
        }
    }
}

// --- Previews ---

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun EmptyPreview() {
    MusikQuizTheme {
        HitsterScreen(HitsterUiState(), remember { SnackbarHostState() }, {}, { true }, {}, {}, {})
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun RevealedPreview() {
    MusikQuizTheme {
        HitsterScreen(
            state =
            HitsterUiState(
                card =
                HitsterCard(
                    uri = "spotify:track:1",
                    name = "Dancing Queen",
                    artists = "ABBA",
                    year = "1976",
                    yearStatus = YearStatus.Loaded
                ),
                isRevealed = true,
                isPaused = false
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onScanned = { true },
            onCancelCountdown = {},
            onToggleReveal = {},
            onTogglePlayPause = {}
        )
    }
}

@Preview(showBackground = true, heightDp = 800)
@Composable
private fun CountdownPreview() {
    MusikQuizTheme {
        HitsterScreen(
            HitsterUiState(countdown = 2),
            remember {
                SnackbarHostState()
            },
            {},
            { true },
            {},
            {},
            {}
        )
    }
}
