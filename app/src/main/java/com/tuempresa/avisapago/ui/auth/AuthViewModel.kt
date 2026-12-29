package com.tuempresa.avisapago.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tuempresa.avisapago.data.local.StoredSession
import com.tuempresa.avisapago.data.repository.ApiResult
import com.tuempresa.avisapago.data.repository.AvisaRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val selectedRole: UserRole = UserRole.OWNER,
    val username: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val loading: Boolean = false,
    val errorMessage: String? = null,
    val debugServerUrl: String = "",
    val debugUrlStatus: String? = null,
    val debugUrlIsError: Boolean = false,
    val debugChecking: Boolean = false
)

data class RegisterOwnerUiState(
    val businessName: String = "",
    val displayName: String = "",
    val username: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val loading: Boolean = false,
    val errorMessage: String? = null
)

sealed interface AuthEvent {
    data class Authenticated(val session: StoredSession) : AuthEvent
}

class AuthViewModel(
    private val repository: AvisaRepository
) : ViewModel() {

    private val _loginState = MutableStateFlow(
        LoginUiState(debugServerUrl = repository.sessionStore.getEffectiveBaseUrl())
    )
    val loginState: StateFlow<LoginUiState> = _loginState.asStateFlow()

    private val _registerState = MutableStateFlow(RegisterOwnerUiState())
    val registerState: StateFlow<RegisterOwnerUiState> = _registerState.asStateFlow()

    private val _events = MutableSharedFlow<AuthEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<AuthEvent> = _events.asSharedFlow()

    // --- Login ---
    fun onRoleSelected(role: UserRole) {
        _loginState.update { it.copy(selectedRole = role, errorMessage = null) }
    }

    fun onLoginUsernameChange(value: String) {
        // Quita espacios accidentales que a veces agrega el teclado Android
        _loginState.update { it.copy(username = value.replace(" ", ""), errorMessage = null) }
    }

    fun resetOnLogout() {
        _loginState.update {
            LoginUiState(debugServerUrl = repository.sessionStore.getEffectiveBaseUrl())
        }
    }

    fun onLoginPasswordChange(value: String) {
        _loginState.update { it.copy(password = value, errorMessage = null) }
    }

    fun onToggleLoginPasswordVisible() {
        _loginState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun onDebugServerUrlChange(url: String) {
        _loginState.update { it.copy(debugServerUrl = url, debugUrlStatus = null, debugUrlIsError = false) }
    }

    fun saveAndTestDebugServerUrl() {
        val raw = _loginState.value.debugServerUrl
        val validationError = repository.updateCustomBaseUrl(raw)
        if (validationError != null) {
            _loginState.update { it.copy(debugUrlStatus = validationError, debugUrlIsError = true) }
            return
        }
        val effective = repository.sessionStore.getEffectiveBaseUrl()
        _loginState.update {
            it.copy(
                debugServerUrl = effective,
                debugChecking = true,
                debugUrlStatus = null,
                debugUrlIsError = false
            )
        }
        viewModelScope.launch {
            when (val res = repository.checkHealth()) {
                is ApiResult.Ok -> {
                    _loginState.update {
                        it.copy(
                            debugChecking = false,
                            debugUrlStatus = "Conectado (API: ${res.data.status}, BD: ${res.data.db})",
                            debugUrlIsError = false
                        )
                    }
                }
                is ApiResult.Err -> {
                    _loginState.update {
                        it.copy(
                            debugChecking = false,
                            debugUrlStatus = "URL guardada, pero sin respuesta: ${res.message}",
                            debugUrlIsError = true
                        )
                    }
                }
            }
        }
    }

    fun submitLogin() {
        val state = _loginState.value
        if (state.loading) return
        if (state.username.isBlank() || state.password.isBlank()) {
            _loginState.update { it.copy(errorMessage = "Ingresa tu usuario y contraseña") }
            return
        }

        viewModelScope.launch {
            _loginState.update { it.copy(loading = true, errorMessage = null) }
            when (val res = repository.login(state.username, state.password)) {
                is ApiResult.Ok -> {
                    val expectedRole = if (state.selectedRole == UserRole.OWNER) "OWNER" else "CASHIER"
                    if (res.data.role != expectedRole) {
                        repository.logout()
                        val msg = if (res.data.role == "OWNER") {
                            "Esta cuenta es de Administrador. Cambia a la pestaña Administrador."
                        } else {
                            "Esta cuenta es de Cajero. Cambia a la pestaña Cajero."
                        }
                        _loginState.update { it.copy(loading = false, errorMessage = msg) }
                    } else {
                        _loginState.update { it.copy(loading = false, password = "") }
                        _events.emit(AuthEvent.Authenticated(res.data))
                    }
                }
                is ApiResult.Err -> {
                    _loginState.update { it.copy(loading = false, errorMessage = res.message) }
                }
            }
        }
    }

    // --- Registro exclusivo de dueño ---
    fun onBusinessNameChange(value: String) {
        _registerState.update { it.copy(businessName = value, errorMessage = null) }
    }

    fun onDisplayNameChange(value: String) {
        _registerState.update { it.copy(displayName = value, errorMessage = null) }
    }

    fun onRegisterUsernameChange(value: String) {
        _registerState.update { it.copy(username = value.replace(" ", ""), errorMessage = null) }
    }

    fun onRegisterPasswordChange(value: String) {
        _registerState.update { it.copy(password = value, errorMessage = null) }
    }

    fun onToggleRegisterPasswordVisible() {
        _registerState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun submitRegisterOwner() {
        val state = _registerState.value
        if (state.loading) return
        if (state.businessName.trim().length < 2) {
            _registerState.update { it.copy(errorMessage = "Ingresa el nombre de tu negocio") }
            return
        }
        if (state.username.trim().length < 3 || state.password.length < 8) {
            _registerState.update {
                it.copy(errorMessage = "Usuario (mín. 3) y contraseña (mín. 8) requeridos")
            }
            return
        }

        viewModelScope.launch {
            _registerState.update { it.copy(loading = true, errorMessage = null) }
            when (val res = repository.registerOwner(
                businessName = state.businessName,
                displayName = state.displayName,
                username = state.username,
                password = state.password
            )) {
                is ApiResult.Ok -> {
                    _registerState.update { RegisterOwnerUiState() }
                    _events.emit(AuthEvent.Authenticated(res.data))
                }
                is ApiResult.Err -> {
                    _registerState.update { it.copy(loading = false, errorMessage = res.message) }
                }
            }
        }
    }
}
