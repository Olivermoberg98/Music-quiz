package com.example.musikquiz.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.SpotifyAppRemote
import com.spotify.protocol.client.Subscription
import com.spotify.protocol.types.Image
import com.spotify.protocol.types.ImageUri
import com.spotify.protocol.types.PlayerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** The app's Spotify registration. The client ID is public (not a secret). */
object SpotifyConfig {
    const val CLIENT_ID = "fa6a760e4e794ecb8c642e8d3de00b50"
    const val REDIRECT_URI = "musikquiz://callback"
}

/** What Spotify is playing, as last reported by App Remote. */
data class PlayerSnapshot(
    val isConnected: Boolean = false,
    val trackUri: String? = null,
    val trackName: String? = null,
    val artists: String? = null,
    /** Spotify image URI of the track's cover, for [SpotifyPlayer.loadImage]. */
    val imageUri: String? = null,
    val isPaused: Boolean = true
)

/**
 * The app's one Spotify App Remote connection, shared by all screens. It is opened the first time
 * a screen needs it ([ensureConnected]) and then kept while the app is visible: the activity calls
 * [onStart]/[onStop], which reconnect and disconnect it.
 */
class SpotifyPlayer(private val context: Context) {
    private val _state = MutableStateFlow(PlayerSnapshot())
    val state: StateFlow<PlayerSnapshot> = _state.asStateFlow()

    private var remote: SpotifyAppRemote? = null
    private var subscription: Subscription<PlayerState>? = null
    private var isConnecting = false
    private var isWanted = false
    private var isStarted = false

    /** Connects now if the app is visible, and again every time it becomes visible. */
    fun ensureConnected() {
        isWanted = true
        if (isStarted) connect()
    }

    fun onStart() {
        isStarted = true
        if (isWanted) connect()
    }

    fun onStop() {
        isStarted = false
        subscription?.cancel()
        subscription = null
        remote?.let { SpotifyAppRemote.disconnect(it) }
        remote = null
        _state.update { it.copy(isConnected = false) }
    }

    fun play(uri: String) {
        remote?.playerApi?.play(uri)
    }

    fun pause() {
        remote?.playerApi?.pause()
    }

    fun togglePlayPause() {
        val player = remote?.playerApi ?: return
        player.playerState.setResultCallback { state ->
            if (state.isPaused) player.resume() else player.pause()
        }
    }

    /** Loads an image (e.g. a cover) by its Spotify image URI; does nothing if not connected. */
    fun loadImage(imageUri: String, onLoaded: (Bitmap) -> Unit) {
        remote?.imagesApi?.getImage(ImageUri(imageUri), Image.Dimension.LARGE)?.setResultCallback {
            onLoaded(it)
        }
    }

    private fun connect() {
        if (remote != null || isConnecting) return
        isConnecting = true
        val params =
            ConnectionParams
                .Builder(SpotifyConfig.CLIENT_ID)
                .setRedirectUri(SpotifyConfig.REDIRECT_URI)
                .showAuthView(true)
                .build()
        SpotifyAppRemote.connect(
            context,
            params,
            object : Connector.ConnectionListener {
                override fun onConnected(appRemote: SpotifyAppRemote) {
                    isConnecting = false
                    if (!isStarted) {
                        // The app was hidden while connecting
                        SpotifyAppRemote.disconnect(appRemote)
                        return
                    }
                    Log.d(TAG, "Connected to Spotify App Remote")
                    remote = appRemote
                    _state.update { it.copy(isConnected = true) }
                    subscription =
                        appRemote.playerApi.subscribeToPlayerState().setEventCallback(
                            ::onPlayerState
                        )
                }

                override fun onFailure(throwable: Throwable) {
                    isConnecting = false
                    Log.e(TAG, "Failed to connect to Spotify App Remote", throwable)
                    _state.update { it.copy(isConnected = false) }
                }
            }
        )
    }

    private fun onPlayerState(playerState: PlayerState) {
        val track = playerState.track
        _state.update {
            it.copy(
                trackUri = track?.uri,
                trackName = track?.name,
                artists = track?.artists?.joinToString(", ") { artist -> artist.name },
                imageUri = track?.imageUri?.raw,
                isPaused = playerState.isPaused
            )
        }
    }

    private companion object {
        const val TAG = "SpotifyPlayer"
    }
}
