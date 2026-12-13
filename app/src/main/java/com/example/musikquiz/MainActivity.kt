package com.example.musikquiz

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.musikquiz.ui.menu.GameMode
import com.example.musikquiz.ui.menu.MainMenuScreen
import com.example.musikquiz.ui.menu.MainMenuViewModel
import com.example.musikquiz.ui.theme.MusikQuizTheme
import com.spotify.android.appremote.api.ConnectionParams
import com.spotify.android.appremote.api.Connector
import com.spotify.android.appremote.api.SpotifyAppRemote
import com.spotify.sdk.android.auth.AuthorizationClient
import com.spotify.sdk.android.auth.AuthorizationRequest
import com.spotify.sdk.android.auth.AuthorizationResponse

class MainActivity : ComponentActivity() {
    private val viewModel: MainMenuViewModel by viewModels()
    private var spotifyAppRemote: SpotifyAppRemote? = null

    private val spotifyLogin =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val response = AuthorizationClient.getResponse(result.resultCode, result.data)
            when (response.type) {
                AuthorizationResponse.Type.TOKEN -> {
                    viewModel.onLoggedIn(response.accessToken)
                    connectToSpotifyAppRemote()
                }
                AuthorizationResponse.Type.ERROR -> {
                    Log.e(TAG, "Auth error: ${response.error}")
                    viewModel.onLoginFailed(response.error)
                }
                else -> Unit // Cancelled by the user
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MusikQuizTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                MainMenuScreen(
                    state = state,
                    onModeSelected = ::openGameMode,
                    onLoginClick = ::startSpotifyLogin,
                    onLoginErrorShown = viewModel::onLoginErrorShown
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (viewModel.uiState.value.isLoggedIn) {
            connectToSpotifyAppRemote()
        }
    }

    override fun onStop() {
        super.onStop()
        spotifyAppRemote?.let { SpotifyAppRemote.disconnect(it) }
        spotifyAppRemote = null
    }

    private fun openGameMode(mode: GameMode) {
        val activity =
            when (mode) {
                GameMode.Hitster -> HitsterActivity::class.java
                GameMode.Categories -> CategoriesActivity::class.java
                GameMode.Duel -> DuelActivity::class.java
            }
        val intent = Intent(this, activity)
        intent.putExtra("ACCESS_TOKEN", viewModel.uiState.value.accessToken)
        startActivity(intent)
    }

    private fun startSpotifyLogin() {
        val request =
            AuthorizationRequest
                .Builder(CLIENT_ID, AuthorizationResponse.Type.TOKEN, REDIRECT_URI)
                .setScopes(arrayOf("streaming"))
                .build()
        spotifyLogin.launch(AuthorizationClient.createLoginActivityIntent(this, request))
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
                }

                override fun onFailure(throwable: Throwable) {
                    Log.e(TAG, "Failed to connect to Spotify App Remote", throwable)
                }
            }
        )
    }

    companion object {
        private const val TAG = "MainActivity"
        private const val REDIRECT_URI = "musikquiz://callback"
        private const val CLIENT_ID = "fa6a760e4e794ecb8c642e8d3de00b50"
    }
}
