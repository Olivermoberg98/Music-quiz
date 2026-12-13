package com.example.musikquiz.ui.categories

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.musikquiz.Category
import com.example.musikquiz.R
import com.example.musikquiz.data.CategoryRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

const val REQUIRED_CATEGORY_COUNT = 6

data class CategoryTile(
    val category: Category,
    /** Position among the enabled categories; picks the tile color. */
    val colorIndex: Int,
    val playedCount: Int,
    /** Number of songs in the category, or null while its song file is still loading. */
    val totalCount: Int?
)

data class NowPlaying(val categoryName: String, val colorIndex: Int, val answer: String)

data class CategoriesUiState(
    val isLoading: Boolean = true,
    val allCategories: List<Category> = emptyList(),
    val enabledNames: Set<String> = emptySet(),
    val tiles: List<CategoryTile> = emptyList(),
    val nowPlaying: NowPlaying? = null,
    val isPaused: Boolean = true,
    val isSpotifyConnected: Boolean = false
)

/** One-off things the screen should do (play a track, show a snackbar). */
sealed interface CategoriesEffect {
    data class PlayTrack(val uri: String) : CategoriesEffect

    data class ShowMessage(@param:StringRes val message: Int, val args: List<Any> = emptyList()) :
        CategoriesEffect

    /** Played songs were reset; the snackbar offers undo. */
    data object PlayedSongsReset : CategoriesEffect
}

class CategoriesViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CategoryRepository(application)

    private val _uiState = MutableStateFlow(CategoriesUiState())
    val uiState: StateFlow<CategoriesUiState> = _uiState.asStateFlow()

    private val _effects = Channel<CategoriesEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    // Category name -> (song url -> answer)
    private val songs = mutableMapOf<String, Map<String, String>>()
    private var played = mutableMapOf<String, Set<String>>() // category name -> played urls
    private var playedBeforeReset: Map<String, Set<String>>? = null
    private var pending: PendingTrack? = null

    private data class PendingTrack(val category: Category, val url: String, val uri: String)

    init {
        viewModelScope.launch {
            val all = repository.loadCategories()
            played = repository.loadPlayed(all.map { it.name }).toMutableMap()
            val enabled = repository.loadEnabled(all, REQUIRED_CATEGORY_COUNT)
            _uiState.update {
                it.copy(isLoading = false, allCategories = all, enabledNames = enabled)
            }
            refreshTiles()
            if (all.isEmpty()) send(CategoriesEffect.ShowMessage(R.string.categories_none_found))
            preloadEnabledSongs()
        }
    }

    fun onCategoryClicked(category: Category) {
        if (!_uiState.value.isSpotifyConnected) {
            send(CategoriesEffect.ShowMessage(R.string.categories_spotify_not_connected))
            return
        }
        viewModelScope.launch {
            val categorySongs = songsFor(category)
            if (categorySongs.isEmpty()) {
                send(
                    CategoriesEffect.ShowMessage(
                        R.string.categories_no_songs,
                        listOf(category.name)
                    )
                )
                return@launch
            }
            var available = categorySongs.keys - played[category.name].orEmpty()
            if (available.isEmpty()) {
                // Every song has been played: start the category over
                played[category.name] = emptySet()
                repository.savePlayed(played)
                refreshTiles()
                available = categorySongs.keys
                send(
                    CategoriesEffect.ShowMessage(
                        R.string.categories_all_played,
                        listOf(category.name)
                    )
                )
            }
            val url = available.random()
            val uri = toSpotifyTrackUri(url)
            if (uri == null) {
                send(CategoriesEffect.ShowMessage(R.string.categories_invalid_link, listOf(url)))
                return@launch
            }
            pending = PendingTrack(category, url, uri)
            send(CategoriesEffect.PlayTrack(uri))
        }
    }

    /** Called for every Spotify player state update. */
    fun onPlayerState(trackUri: String?, isPaused: Boolean) {
        _uiState.update { it.copy(isPaused = isPaused) }
        val track = pending ?: return
        if (trackUri != track.uri) return
        // The requested track has started: show its answer and mark it as played
        pending = null
        played[track.category.name] = played[track.category.name].orEmpty() + track.url
        repository.savePlayed(played)
        val colorIndex =
            _uiState.value.tiles.firstOrNull { it.category == track.category }?.colorIndex ?: 0
        _uiState.update {
            it.copy(
                nowPlaying =
                NowPlaying(
                    categoryName = track.category.name,
                    colorIndex = colorIndex,
                    answer = songs[track.category.name]?.get(track.url).orEmpty()
                )
            )
        }
        refreshTiles()
    }

    fun onSpotifyConnectionChanged(connected: Boolean) {
        _uiState.update { it.copy(isSpotifyConnected = connected) }
    }

    fun saveEnabledCategories(enabled: Set<String>) {
        if (enabled.size != REQUIRED_CATEGORY_COUNT) return
        repository.saveEnabled(enabled)
        _uiState.update { it.copy(enabledNames = enabled) }
        refreshTiles()
        viewModelScope.launch { preloadEnabledSongs() }
    }

    fun resetPlayedSongs() {
        playedBeforeReset = played.toMap()
        played = played.mapValues { emptySet<String>() }.toMutableMap()
        repository.savePlayed(played)
        refreshTiles()
        send(CategoriesEffect.PlayedSongsReset)
    }

    fun undoResetPlayedSongs() {
        val previous = playedBeforeReset ?: return
        playedBeforeReset = null
        played = previous.toMutableMap()
        repository.savePlayed(played)
        refreshTiles()
    }

    private suspend fun songsFor(category: Category): Map<String, String> =
        songs[category.name] ?: repository.loadSongs(category).also { songs[category.name] = it }

    /** Loads the enabled categories' song files in the background so the tiles can show totals. */
    private suspend fun preloadEnabledSongs() {
        for (tile in _uiState.value.tiles) {
            if (tile.category.name !in songs) {
                songsFor(tile.category)
                refreshTiles()
            }
        }
    }

    private fun refreshTiles() {
        _uiState.update { state ->
            val enabled = state.allCategories.filter { it.name in state.enabledNames }
            state.copy(
                tiles =
                enabled.mapIndexed { index, category ->
                    val categorySongs = songs[category.name]
                    val playedUrls = played[category.name].orEmpty()
                    CategoryTile(
                        category = category,
                        colorIndex = index,
                        // Only count songs still in the file (it may have changed since)
                        playedCount =
                        categorySongs?.keys?.count { it in playedUrls } ?: playedUrls.size,
                        totalCount = categorySongs?.size
                    )
                }
            )
        }
    }

    private fun send(effect: CategoriesEffect) {
        _effects.trySend(effect)
    }
}

/** Converts an open.spotify.com track link (or a spotify:track: URI) to a spotify:track: URI. */
internal fun toSpotifyTrackUri(link: String): String? = when {
    link.startsWith("spotify:track:") -> link
    // Also handles localized links like open.spotify.com/intl-sv/track/<id>
    link.contains("open.spotify.com/") && link.contains("/track/") ->
        link
            .substringAfter("/track/")
            .substringBefore("?")
            .takeIf { it.isNotBlank() }
            ?.let { "spotify:track:$it" }
    else -> null
}
