package com.example.musikquiz

import android.graphics.Color
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.example.musikquiz.data.SpotifyConfig
import com.example.musikquiz.data.SpotifyPlayer
import com.example.musikquiz.ui.MusikQuizApp
import com.example.musikquiz.ui.menu.MainMenuViewModel
import com.example.musikquiz.ui.theme.MusikQuizTheme
import com.spotify.sdk.android.auth.AuthorizationClient
import com.spotify.sdk.android.auth.AuthorizationRequest
import com.spotify.sdk.android.auth.AuthorizationResponse

/** The app's only activity: hosts all screens, the Spotify login and the Spotify connection. */
class MainActivity : ComponentActivity() {
    private val menuViewModel: MainMenuViewModel by viewModels()
    private lateinit var player: SpotifyPlayer

    private val spotifyLogin =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val response = AuthorizationClient.getResponse(result.resultCode, result.data)
            when (response.type) {
                AuthorizationResponse.Type.TOKEN -> {
                    menuViewModel.onLoggedIn(response.accessToken)
                    player.ensureConnected()
                }
                AuthorizationResponse.Type.ERROR -> {
                    Log.e(TAG, "Auth error: ${response.error}")
                    menuViewModel.onLoginFailed(response.error)
                }
                else -> Unit // Cancelled by the user
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app is always dark: light status/navigation bar icons, also when the phone is in light mode
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        player = SpotifyPlayer(this)
        // As before: the menu connects to Spotify only after login; game screens connect themselves
        if (menuViewModel.uiState.value.isLoggedIn) player.ensureConnected()
        setContent {
            MusikQuizTheme {
                MusikQuizApp(
                    menuViewModel = menuViewModel,
                    player = player,
                    onLoginClick = ::startSpotifyLogin
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        player.onStart()
    }

    override fun onStop() {
        super.onStop()
        player.onStop()
    }

    private fun startSpotifyLogin() {
        val request =
            AuthorizationRequest
                .Builder(
                    SpotifyConfig.CLIENT_ID,
                    AuthorizationResponse.Type.TOKEN,
                    SpotifyConfig.REDIRECT_URI
                )
                .setScopes(arrayOf("streaming"))
                .build()
        spotifyLogin.launch(AuthorizationClient.createLoginActivityIntent(this, request))
    }

    private companion object {
        const val TAG = "MainActivity"
    }
}
