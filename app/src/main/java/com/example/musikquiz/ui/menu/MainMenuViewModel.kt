package com.example.musikquiz.ui.menu

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class MainMenuUiState(val accessToken: String? = null, val loginError: String? = null) {
    val isLoggedIn: Boolean get() = accessToken != null
}

/**
 * Holds the login state for the whole app (activity-scoped). The access token is kept in the
 * saved instance state, so it survives Android shutting the app down in the background; it is not
 * written to disk otherwise.
 */
class MainMenuViewModel(private val savedStateHandle: SavedStateHandle) : ViewModel() {
    private val _uiState =
        MutableStateFlow(MainMenuUiState(accessToken = savedStateHandle[KEY_TOKEN]))
    val uiState: StateFlow<MainMenuUiState> = _uiState.asStateFlow()

    fun onLoggedIn(accessToken: String) {
        savedStateHandle[KEY_TOKEN] = accessToken
        _uiState.update { it.copy(accessToken = accessToken, loginError = null) }
    }

    fun onLoginFailed(error: String?) {
        _uiState.update { it.copy(loginError = error ?: "okänt fel") }
    }

    fun onLoginErrorShown() {
        _uiState.update { it.copy(loginError = null) }
    }

    private companion object {
        const val KEY_TOKEN = "access_token"
    }
}
