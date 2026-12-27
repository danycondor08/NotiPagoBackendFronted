package com.tuempresa.avisapago.ui

import androidx.lifecycle.ViewModel
import com.tuempresa.avisapago.ui.auth.UserRole
import com.tuempresa.avisapago.ui.cashier.CashierPaymentUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale

enum class AppScreen {
    LOGIN,
    OWNER_PERMISSIONS,
    OWNER_HOME,
    OWNER_REVIEW,
    CASHIER_LIVE,
    CASHIER_NEW_PAYMENT,
    SETTINGS
}

data class MainUiState(
    val currentScreen: AppScreen = AppScreen.LOGIN,
    val previousScreen: AppScreen = AppScreen.OWNER_HOME,
    val activeRole: UserRole = UserRole.OWNER,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val isOwnerOnline: Boolean = true,
    val latestPayment: CashierPaymentUi = CashierPaymentUi(
        id = "latest",
        payerName = "María Elena Quispe",
        amountFormatted = "S/ 48.50",
        timeText = "10:42 a. m.",
        isDelayed = false
    ),
    val previousPayments: List<CashierPaymentUi> = listOf(
        CashierPaymentUi("1", "Carlos Mendoza", "S/ 15.00", "10:35 a. m."),
        CashierPaymentUi("2", "Lucía Paredes", "S/ 32.00", "10:21 a. m."),
        CashierPaymentUi("3", "Jorge Chávez", "S/ 8.50", "10:08 a. m."),
        CashierPaymentUi("4", "Rosa Huamán", "S/ 64.00", "09:54 a. m.")
    )
) {
    // Calcula el total real automáticamente (S/ 168.00 con los datos actuales)
    val totalTodayFormatted: String
        get() {
            val all = listOf(latestPayment) + previousPayments
            val total = all.sumOf {
                it.amountFormatted
                    .replace("S/", "")
                    .trim()
                    .toDoubleOrNull() ?: 0.0
            }
            return String.format(Locale("es", "PE"), "S/ %.2f", total)
        }
}

class MainViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    fun onLoginSuccess(role: UserRole) {
        _uiState.update {
            it.copy(
                activeRole = role,
                currentScreen = when (role) {
                    UserRole.OWNER -> AppScreen.OWNER_PERMISSIONS
                    UserRole.CASHIER -> AppScreen.CASHIER_LIVE
                }
            )
        }
    }

    fun navigateTo(screen: AppScreen) {
        _uiState.update { it.copy(currentScreen = screen) }
    }

    fun openSettings(from: AppScreen) {
        _uiState.update {
            it.copy(
                previousScreen = from,
                currentScreen = AppScreen.SETTINGS
            )
        }
    }

    fun navigateBack() {
        _uiState.update { state ->
            val target = when (state.currentScreen) {
                AppScreen.OWNER_PERMISSIONS -> AppScreen.LOGIN
                AppScreen.OWNER_REVIEW -> AppScreen.OWNER_HOME
                AppScreen.CASHIER_NEW_PAYMENT -> AppScreen.CASHIER_LIVE
                AppScreen.SETTINGS -> state.previousScreen
                else -> state.currentScreen
            }
            state.copy(currentScreen = target)
        }
    }

    fun toggleSound() {
        _uiState.update { it.copy(soundEnabled = !it.soundEnabled) }
    }

    fun setSoundEnabled(enabled: Boolean) {
        _uiState.update { it.copy(soundEnabled = enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        _uiState.update { it.copy(vibrationEnabled = enabled) }
    }

    fun logout() {
        _uiState.update { it.copy(currentScreen = AppScreen.LOGIN) }
    }
}