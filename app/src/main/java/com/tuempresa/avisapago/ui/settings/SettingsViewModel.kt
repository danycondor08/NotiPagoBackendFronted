package com.tuempresa.avisapago.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tuempresa.avisapago.data.repository.AvisaRepository
import com.tuempresa.avisapago.ui.common.AlertSoundPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val username: String = "usuario",
    val roleLabel: String = "Cajero",
    val subtitle: String = "AvisaPago",
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val serverUrl: String = "",
    val urlSavedMsg: String? = null,
    val urlError: String? = null,
    val loggingOut: Boolean = false
)

class SettingsViewModel(
    private val repository: AvisaRepository,
    private val soundPlayer: AlertSoundPlayer
) : ViewModel() {

    private val _uiState = MutableStateFlow(loadInitial())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun refreshProfile() {
        val s = repository.sessionStore.getSession()
        _uiState.update {
            it.copy(
                username = s?.username ?: "usuario",
                roleLabel = if (s?.role == "OWNER") "Administrador" else "Cajero",
                subtitle = s?.businessName?.ifBlank { "AvisaPago" } ?: "AvisaPago",
                soundEnabled = repository.sessionStore.isSoundEnabled(),
                vibrationEnabled = repository.sessionStore.isVibrationEnabled(),
                serverUrl = repository.sessionStore.getEffectiveBaseUrl()
            )
        }
    }

    fun onSoundToggle(enabled: Boolean) {
        repository.sessionStore.setSoundEnabled(enabled)
        _uiState.update { it.copy(soundEnabled = enabled) }
    }

    fun onVibrationToggle(enabled: Boolean) {
        repository.sessionStore.setVibrationEnabled(enabled)
        _uiState.update { it.copy(vibrationEnabled = enabled) }
    }

    fun playTestAlert() {
        soundPlayer.playPaymentAlert(
            soundEnabled = repository.sessionStore.isSoundEnabled(),
            vibrationEnabled = repository.sessionStore.isVibrationEnabled()
        )
    }

    fun onServerUrlChange(url: String) {
        _uiState.update { it.copy(serverUrl = url, urlSavedMsg = null, urlError = null) }
    }

    fun saveServerUrl() {
        val err = repository.updateCustomBaseUrl(_uiState.value.serverUrl)
        if (err != null) {
            _uiState.update { it.copy(urlError = err, urlSavedMsg = null) }
        } else {
            _uiState.update {
                it.copy(
                    serverUrl = repository.sessionStore.getEffectiveBaseUrl(),
                    urlError = null,
                    urlSavedMsg = "URL guardada"
                )
            }
        }
    }

    fun logout(onComplete: () -> Unit) {
        if (_uiState.value.loggingOut) return
        viewModelScope.launch {
            _uiState.update { it.copy(loggingOut = true) }
            repository.logout()
            _uiState.update { it.copy(loggingOut = false) }
            onComplete()
        }
    }

    private fun loadInitial(): SettingsUiState {
        val s = repository.sessionStore.getSession()
        return SettingsUiState(
            username = s?.username ?: "usuario",
            roleLabel = if (s?.role == "OWNER") "Administrador" else "Cajero",
            subtitle = s?.businessName?.ifBlank { "AvisaPago" } ?: "AvisaPago",
            soundEnabled = repository.sessionStore.isSoundEnabled(),
            vibrationEnabled = repository.sessionStore.isVibrationEnabled(),
            serverUrl = repository.sessionStore.getEffectiveBaseUrl()
        )
    }
}
