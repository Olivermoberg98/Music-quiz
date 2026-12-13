package com.example.musikquiz

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.musikquiz.ui.duel.DuelRoute
import com.example.musikquiz.ui.duel.DuelViewModel
import com.example.musikquiz.ui.theme.MusikQuizTheme
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.SpotifyAppRemote
import com.spotify.protocol.client.Subscription
import com.spotify.protocol.types.PlayerState

/**
 * Hosts the Compose duel screen and owns the Spotify App Remote connection. The access token
 * (Intent extra "ACCESS_TOKEN") reaches [DuelViewModel] through its SavedStateHandle.
 */
class DuelActivity : ComponentActivity() {
    private val viewModel: DuelViewModel by viewModels()
    private var spotifyAppRemote: SpotifyAppRemote? = null
    private var playerStateSubscription: Subscription<PlayerState>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MusikQuizTheme {
                DuelRoute(
                    viewModel = viewModel,
                    onExit = ::finish,
                    onPlayTrack = ::playTrack,
                    onPause = ::pause,
                    onTogglePlayPause = ::togglePlayPause
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        connectToSpotifyAppRemote()
    }

    override fun onStop() {
        super.onStop()
        playerStateSubscription?.cancel()
        playerStateSubscription = null
        spotifyAppRemote?.let { SpotifyAppRemote.disconnect(it) }
        spotifyAppRemote = null
        viewModel.onSpotifyConnectionChanged(false)
    }

    private fun connectToSpotifyAppRemote() {
        val connectionParams =
            ConnectionParams
                .Builder(CLIENT_ID)
                .setRedirectUri(REDIRECT_URI)
                .showAuthView(true)
                .build()

        SpotifyAppRemote.connect(
            this,
            connectionParams,
            object : Connector.ConnectionListener {
                override fun onConnected(appRemote: SpotifyAppRemote) {
                    spotifyAppRemote = appRemote
                    Log.d(TAG, "Connected to Spotify App Remote!")
                    viewModel.onSpotifyConnectionChanged(true)
                    val subscription = appRemote.playerApi.subscribeToPlayerState()
                    playerStateSubscription =
                        subscription.setEventCallback { state ->
                            viewModel.onPlayerState(state.isPaused)
                        }
                }

                override fun onFailure(throwable: Throwable) {
                    Log.e(TAG, "Failed to connect to Spotify App Remote", throwable)
                    viewModel.onSpotifyConnectionChanged(false)
                }
            }
        )
    }

    private fun playTrack(uri: String) {
        spotifyAppRemote?.playerApi?.play(uri)
    }

    private fun pause() {
        spotifyAppRemote?.playerApi?.pause()
    }

    private fun togglePlayPause() {
        val player = spotifyAppRemote?.playerApi ?: return
        player.playerState.setResultCallback { state ->
            if (state.isPaused) player.resume() else player.pause()
        }
    }

    companion object {
        private const val TAG = "DuelActivity"
        private const val CLIENT_ID = "fa6a760e4e794ecb8c642e8d3de00b50"
        private const val REDIRECT_URI = "musikquiz://callback"
    }
}
