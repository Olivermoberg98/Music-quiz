package com.example.musikquiz.ui.duel

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.example.musikquiz.R
import com.example.musikquiz.data.DuelRepository
import com.example.musikquiz.data.PlaylistResult
import com.example.musikquiz.data.SavedDuel
import com.example.musikquiz.data.SavedTeam
import com.example.musikquiz.data.SavedTrack
import com.example.musikquiz.data.TrackInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val DEFAULT_PLAYLIST_ID = "3vTOyIODEpC95tQEVt0Q0D"
const val MIN_SONGS = 1
const val MAX_SONGS = 30
const val DEFAULT_SONGS = 15

enum class DuelPhase { Setup, Playing, Results }

/** A team; an empty [name] is shown as "Lag N". [id] keeps scores apart even if names repeat. */
data class Team(val id: Long, val name: String = "", val score: Int = 0)

enum class PlaylistError { NotLoggedIn, LoadFailed, Empty }

data class PlaylistState(
    val id: String = DEFAULT_PLAYLIST_ID,
    val name: String? = null,
    val trackCount: Int = 0,
    val isLoading: Boolean = false,
    val error: PlaylistError? = null
)

data class DuelUiState(
    val phase: DuelPhase = DuelPhase.Setup,
    val playlist: PlaylistState = PlaylistState(),
    val teams: List<Team> = listOf(Team(1), Team(2)),
    val songCount: Int = DEFAULT_SONGS,
    val songsPlayed: Int = 0,
    val currentTrack: TrackInfo? = null,
    val isRevealed: Boolean = false,
    val isPaused: Boolean = true,
    val isSpotifyConnected: Boolean = false
) {
    val canStart: Boolean
        get() = !playlist.isLoading && playlist.trackCount > 0 && teams.isNotEmpty()
    val isLastSong: Boolean get() = songsPlayed >= songCount
}

sealed interface DuelEffect {
    data class PlayTrack(val uri: String) : DuelEffect

    data object Pause : DuelEffect

    data class ShowMessage(@param:StringRes val message: Int, val args: List<Any> = emptyList()) :
        DuelEffect

    /** Played songs were reset; the snackbar offers undo. */
    data object PlayedSongsReset : DuelEffect

    /** A team was removed; the snackbar offers undo. [displayName] is what to show in the message. */
    data class TeamRemoved(val displayName: String) : DuelEffect
}

class DuelViewModel(application: Application, savedStateHandle: SavedStateHandle) :
    AndroidViewModel(application) {
    private val repository = DuelRepository(application)

    /** Passed from the main menu as an Intent extra; null if the user didn't log in. */
    private val accessToken: String? = savedStateHandle["ACCESS_TOKEN"]

    private val _uiState = MutableStateFlow(DuelUiState())
    val uiState: StateFlow<DuelUiState> = _uiState.asStateFlow()

    private val _effects = Channel<DuelEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private var tracks: List<TrackInfo> = emptyList()
    private var played: Set<String> = repository.loadPlayed()
    private var playedBeforeReset: Set<String>? = null
    private var removedTeam: Pair<Int, Team>? = null
    private var nextTeamId = 3L
    private var loadJob: Job? = null

    init {
        loadPlaylist(restoreGame())
        // Save the screen whenever it changes, so a game is still there after leaving the screen
        // or the app (also if Android shuts the app down in the background)
        viewModelScope.launch {
            _uiState
                .map { it.toSaved() }
                .distinctUntilChanged()
                .drop(1) // the restored (or default) state is already saved
                .collect { repository.saveGame(it) }
        }
    }

    // --- Setup ---

    fun changePlaylist(playlistId: String) = loadPlaylist(playlistId)

    fun retryPlaylist() = loadPlaylist(_uiState.value.playlist.id)

    fun addTeam() {
        _uiState.update { it.copy(teams = it.teams + Team(nextTeamId++)) }
    }

    fun renameTeam(id: Long, name: String) {
        _uiState.update { state ->
            state.copy(
                teams = state.teams.map {
                    if (it.id ==
                        id
                    ) {
                        it.copy(name = name)
                    } else {
                        it
                    }
                }
            )
        }
    }

    fun removeTeam(id: Long, displayName: String) {
        val teams = _uiState.value.teams
        val index = teams.indexOfFirst { it.id == id }
        if (index < 0) return
        removedTeam = index to teams[index]
        _uiState.update { it.copy(teams = it.teams.filterNot { team -> team.id == id }) }
        send(DuelEffect.TeamRemoved(displayName))
    }

    fun undoRemoveTeam() {
        val (index, team) = removedTeam ?: return
        removedTeam = null
        _uiState.update { state ->
            state.copy(
                teams = state.teams.toMutableList().apply {
                    add(index.coerceAtMost(size), team)
                }
            )
        }
    }

    fun setSongCount(count: Int) {
        _uiState.update { it.copy(songCount = count.coerceIn(MIN_SONGS, MAX_SONGS)) }
    }

    // --- Game ---

    /** Starts a game from setup, or a new round with the same settings from the results. */
    fun startGame() {
        val state = _uiState.value
        if (state.phase == DuelPhase.Playing || !state.canStart) return
        if (!requireSpotify()) return
        removedTeam = null
        _uiState.update { state ->
            state.copy(
                phase = DuelPhase.Playing,
                songsPlayed = 0,
                teams = state.teams.map { it.copy(score = 0) }
            )
        }
        playNextSong()
    }

    /** Plays the next song, or shows the results after the last one. */
    fun next() {
        val state = _uiState.value
        if (!state.isLastSong && tracks.isEmpty()) {
            // A restored game has to reload its playlist before it can go on
            if (state.playlist.error == PlaylistError.NotLoggedIn) {
                send(DuelEffect.ShowMessage(R.string.duel_playlist_error_login))
            } else {
                send(DuelEffect.ShowMessage(R.string.duel_playlist_not_ready))
                if (!state.playlist.isLoading) retryPlaylist()
            }
            return
        }
        if (state.isLastSong) {
            _uiState.update { it.copy(phase = DuelPhase.Results) }
            send(DuelEffect.Pause)
        } else if (requireSpotify()) {
            playNextSong()
        }
    }

    fun toggleReveal() {
        _uiState.update { it.copy(isRevealed = !it.isRevealed) }
    }

    fun changeScore(teamId: Long, delta: Int) {
        _uiState.update { state ->
            state.copy(
                teams = state.teams.map {
                    if (it.id ==
                        teamId
                    ) {
                        it.copy(score = (it.score + delta).coerceAtLeast(0))
                    } else {
                        it
                    }
                }
            )
        }
    }

    /** Leaves the results (or an aborted game) and goes back to setup with the same teams. */
    fun backToSetup() {
        if (_uiState.value.phase == DuelPhase.Playing) send(DuelEffect.Pause)
        _uiState.update { state ->
            state.copy(
                phase = DuelPhase.Setup,
                songsPlayed = 0,
                currentTrack = null,
                isRevealed = false,
                teams = state.teams.map { it.copy(score = 0) }
            )
        }
    }

    fun resetPlayedSongs() {
        playedBeforeReset = played
        played = emptySet()
        repository.savePlayed(played)
        send(DuelEffect.PlayedSongsReset)
    }

    fun undoResetPlayedSongs() {
        played = playedBeforeReset ?: return
        playedBeforeReset = null
        repository.savePlayed(played)
    }

    // --- Spotify ---

    fun onPlayerState(isPaused: Boolean) {
        _uiState.update { it.copy(isPaused = isPaused) }
    }

    fun onSpotifyConnectionChanged(connected: Boolean) {
        _uiState.update { it.copy(isSpotifyConnected = connected) }
    }

    private fun playNextSong() {
        var available = tracks.filterNot { it.uri in played }
        if (available.isEmpty()) {
            // Every song in the playlist has been played: start over
            played = emptySet()
            available = tracks
            send(DuelEffect.ShowMessage(R.string.duel_all_played))
        }
        val track = available.randomOrNull() ?: return
        played = played + track.uri
        repository.savePlayed(played)
        _uiState.update {
            it.copy(currentTrack = track, isRevealed = false, songsPlayed = it.songsPlayed + 1)
        }
        send(DuelEffect.PlayTrack(track.uri))
    }

    private fun loadPlaylist(playlistId: String) {
        val token = accessToken
        if (token.isNullOrEmpty()) {
            _uiState.update {
                it.copy(
                    playlist = PlaylistState(id = playlistId, error = PlaylistError.NotLoggedIn)
                )
            }
            return
        }
        loadJob?.cancel()
        _uiState.update {
            // Keep showing the known name (e.g. the saved one) while loading
            val name = it.playlist.name.takeIf { _ -> it.playlist.id == playlistId }
            it.copy(playlist = PlaylistState(id = playlistId, name = name, isLoading = true))
        }
        loadJob =
            viewModelScope.launch {
                val playlist =
                    when (val result = repository.loadPlaylist(playlistId, token)) {
                        is PlaylistResult.Success -> {
                            tracks = result.tracks
                            PlaylistState(
                                id = playlistId,
                                name = result.name,
                                trackCount = result.tracks.size,
                                error = if (result.tracks.isEmpty()) PlaylistError.Empty else null
                            )
                        }
                        is PlaylistResult.Failure -> {
                            tracks = emptyList()
                            PlaylistState(id = playlistId, error = PlaylistError.LoadFailed)
                        }
                    }
                _uiState.update { it.copy(playlist = playlist) }
            }
    }

    /** Restores the saved screen. Returns the playlist to load. */
    private fun restoreGame(): String {
        val saved = repository.loadGame() ?: return DEFAULT_PLAYLIST_ID
        val teams =
            saved.teams
                ?.mapNotNull { team ->
                    team.id?.let { Team(it, team.name.orEmpty(), team.score ?: 0) }
                }
                ?.takeIf { it.isNotEmpty() }
                ?: DuelUiState().teams
        val track = saved.currentTrack?.toTrackInfo()
        val phase = DuelPhase.entries.find { it.name == saved.phase } ?: DuelPhase.Setup
        val playlistId = saved.playlistId ?: DEFAULT_PLAYLIST_ID
        nextTeamId = teams.maxOf { it.id } + 1
        _uiState.update {
            it.copy(
                // A game can only go on if its current song was saved
                phase = if (phase == DuelPhase.Playing && track == null) DuelPhase.Setup else phase,
                playlist = PlaylistState(id = playlistId, name = saved.playlistName),
                teams = teams,
                songCount = (saved.songCount ?: DEFAULT_SONGS).coerceIn(MIN_SONGS, MAX_SONGS),
                songsPlayed = saved.songsPlayed ?: 0,
                currentTrack = track,
                isRevealed = saved.isRevealed ?: false
            )
        }
        return playlistId
    }

    private fun DuelUiState.toSaved() = SavedDuel(
        phase = phase.name,
        playlistId = playlist.id,
        playlistName = playlist.name,
        teams = teams.map { SavedTeam(it.id, it.name, it.score) },
        songCount = songCount,
        songsPlayed = songsPlayed,
        currentTrack = currentTrack?.let { SavedTrack(it.id, it.name, it.uri, it.artists) },
        isRevealed = isRevealed
    )

    private fun requireSpotify(): Boolean {
        if (!_uiState.value.isSpotifyConnected) {
            send(
                DuelEffect.ShowMessage(R.string.duel_spotify_not_connected)
            )
        }
        return _uiState.value.isSpotifyConnected
    }

    private fun send(effect: DuelEffect) {
        _effects.trySend(effect)
    }
}
