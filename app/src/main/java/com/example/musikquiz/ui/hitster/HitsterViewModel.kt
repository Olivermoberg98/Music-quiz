package com.example.musikquiz.ui.hitster

import android.app.Application
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.musikquiz.R
import com.example.musikquiz.data.HitsterRepository
import com.example.musikquiz.data.SavedCard
import com.example.musikquiz.data.toSpotifyTrackUri
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val COUNTDOWN_SECONDS = 3

enum class YearStatus { Loading, Loaded, NotLoggedIn, Unavailable }

/** The song on the scanned card. Name, artists and cover arrive once Spotify starts playing it. */
data class HitsterCard(
    val uri: String,
    val name: String? = null,
    val artists: String? = null,
    val year: String? = null,
    val yearStatus: YearStatus = YearStatus.Loading,
    /** Spotify image URI of the cover; kept so the cover can be loaded again later. */
    val imageUri: String? = null,
    val cover: ImageBitmap? = null
)

data class HitsterUiState(
    /** Seconds left before the song starts; null when no countdown is running. */
    val countdown: Int? = null,
    val card: HitsterCard? = null,
    val isRevealed: Boolean = false,
    val isPaused: Boolean = true,
    val isSpotifyConnected: Boolean = false
)

sealed interface HitsterEffect {
    data class PlayTrack(val uri: String) : HitsterEffect

    data class LoadCover(val trackUri: String, val imageUri: String) : HitsterEffect

    data class ShowMessage(@param:StringRes val message: Int) : HitsterEffect
}

class HitsterViewModel(application: Application, savedStateHandle: SavedStateHandle) :
    AndroidViewModel(application) {
    private val repository = HitsterRepository(application)

    /** Passed from the main menu as an Intent extra; null if the user didn't log in. */
    private val accessToken: String? = savedStateHandle["ACCESS_TOKEN"]

    private val _uiState = MutableStateFlow(HitsterUiState())
    val uiState: StateFlow<HitsterUiState> = _uiState.asStateFlow()

    private val _effects = Channel<HitsterEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private var playJob: Job? = null

    /** The track a cover has been requested for, so each card asks for its cover only once. */
    private var coverRequestedFor: String? = null

    init {
        restoreCard()
        // Save the card whenever it changes, so it is still there after leaving the screen or
        // the app (also if Android shuts the app down in the background)
        viewModelScope.launch {
            _uiState
                .map { state -> state.card?.toSaved(state.isRevealed) }
                .distinctUntilChanged()
                .drop(1) // the restored (or empty) state is already saved
                .collect { repository.saveCard(it) }
        }
    }

    /**
     * Handles a scanned QR code. Returns false if it isn't a Spotify track, so the scanner can
     * keep scanning and say so.
     */
    fun onScanned(text: String): Boolean {
        val uri = toSpotifyTrackUri(text) ?: return false
        if (!_uiState.value.isSpotifyConnected) {
            _effects.trySend(HitsterEffect.ShowMessage(R.string.hitster_spotify_not_connected))
            return true
        }
        playJob?.cancel()
        playJob =
            viewModelScope.launch {
                // Count down so the phone can be put away before the song starts
                for (seconds in COUNTDOWN_SECONDS downTo 1) {
                    _uiState.update { it.copy(countdown = seconds) }
                    delay(1000)
                }
                val card = HitsterCard(uri = uri, yearStatus = initialYearStatus())
                coverRequestedFor = null
                _uiState.update { it.copy(countdown = null, card = card, isRevealed = false) }
                _effects.trySend(HitsterEffect.PlayTrack(uri))
                fetchDetails(uri)
            }
        return true
    }

    fun cancelCountdown() {
        playJob?.cancel()
        _uiState.update { it.copy(countdown = null) }
    }

    fun toggleReveal() {
        _uiState.update { it.copy(isRevealed = !it.isRevealed) }
    }

    /**
     * Player state from Spotify. For the scanned song it fills in what is still missing: name and
     * artists (if the Web API didn't give them, e.g. without login) and the cover's image URI.
     * Spotify may report a relinked URI that differs from the scanned one; then the card keeps
     * the Web API details and just goes without a cover.
     */
    fun onPlayerState(
        trackUri: String?,
        name: String?,
        artists: String?,
        imageUri: String?,
        isPaused: Boolean
    ) {
        _uiState.update { it.copy(isPaused = isPaused) }
        if (trackUri == null) return
        updateCard(trackUri) {
            it.copy(
                name = it.name ?: name,
                artists = it.artists ?: artists,
                imageUri =
                it.imageUri ?: imageUri
            )
        }
        requestCoverIfNeeded()
    }

    fun onCoverLoaded(trackUri: String, cover: ImageBitmap) {
        updateCard(trackUri) { it.copy(cover = cover) }
    }

    fun onSpotifyConnectionChanged(connected: Boolean) {
        _uiState.update { it.copy(isSpotifyConnected = connected) }
        if (connected) {
            requestCoverIfNeeded()
        } else if (_uiState.value.card?.cover == null) {
            coverRequestedFor = null // try again on the next connection
        }
    }

    private fun restoreCard() {
        val saved = repository.loadCard() ?: return
        val card =
            HitsterCard(
                uri = saved.uri,
                name = saved.name,
                artists = saved.artists,
                year = saved.year,
                yearStatus = if (saved.year != null) YearStatus.Loaded else initialYearStatus(),
                imageUri = saved.imageUri
            )
        _uiState.update { it.copy(card = card, isRevealed = saved.isRevealed) }
        if (card.yearStatus == YearStatus.Loading) viewModelScope.launch { fetchDetails(card.uri) }
    }

    private fun initialYearStatus() =
        if (accessToken.isNullOrEmpty()) YearStatus.NotLoggedIn else YearStatus.Loading

    /** Fetches name, artists and year from the Web API (only possible when logged in). */
    private suspend fun fetchDetails(uri: String) {
        val token = accessToken
        if (token.isNullOrEmpty()) return
        val details = repository.fetchTrack(uri, token)
        updateCard(uri) {
            it.copy(
                name = details?.name ?: it.name,
                artists = details?.artists ?: it.artists,
                year = details?.year,
                yearStatus = if (details?.year !=
                    null
                ) {
                    YearStatus.Loaded
                } else {
                    YearStatus.Unavailable
                }
            )
        }
    }

    private fun requestCoverIfNeeded() {
        val state = _uiState.value
        val card = state.card ?: return
        val imageUri = card.imageUri ?: return
        if (card.cover != null || !state.isSpotifyConnected || coverRequestedFor == card.uri) return
        coverRequestedFor = card.uri
        _effects.trySend(HitsterEffect.LoadCover(card.uri, imageUri))
    }

    /** Applies [change] to the current card, but only if it is still the card for [uri]. */
    private fun updateCard(uri: String, change: (HitsterCard) -> HitsterCard) {
        _uiState.update { state ->
            val card = state.card
            if (card != null && card.uri == uri) state.copy(card = change(card)) else state
        }
    }

    private fun HitsterCard.toSaved(isRevealed: Boolean) =
        SavedCard(uri, name, artists, year, imageUri, isRevealed)
}
