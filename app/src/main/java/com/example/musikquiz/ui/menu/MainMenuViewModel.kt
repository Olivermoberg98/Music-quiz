package com.example.musikquiz.ui.menu

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class MainMenuUiState(val accessToken: String? = null, val loginError: String? = null) {
    val isLoggedIn: Boolean get() = accessToken != null
}

/** Holds the main menu state so it survives configuration changes (e.g. rotation). */
class MainMenuViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(MainMenuUiState())
    val uiState: StateFlow<MainMenuUiState> = _uiState.asStateFlow()

    fun onLoggedIn(accessToken: String) {
        _uiState.update { it.copy(accessToken = accessToken, loginError = null) }
    }

    fun onLoginFailed(error: String?) {
        _uiState.update { it.copy(loginError = error ?: "okänt fel") }
    }

    fun onLoginErrorShown() {
        _uiState.update { it.copy(loginError = null) }
    }
}
