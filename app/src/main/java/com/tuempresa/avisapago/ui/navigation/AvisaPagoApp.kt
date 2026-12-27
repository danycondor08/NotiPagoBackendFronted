package com.tuempresa.avisapago.ui.navigation

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tuempresa.avisapago.ui.AppScreen
import com.tuempresa.avisapago.ui.MainViewModel
import com.tuempresa.avisapago.ui.auth.LoginScreen
import com.tuempresa.avisapago.ui.auth.UserRole
import com.tuempresa.avisapago.ui.cashier.CashierLiveScreen
import com.tuempresa.avisapago.ui.cashier.CashierNewPaymentScreen
import com.tuempresa.avisapago.ui.owner.OwnerHomeScreen
import com.tuempresa.avisapago.ui.owner.OwnerPermissionsScreen
import com.tuempresa.avisapago.ui.owner.OwnerReviewScreen
import com.tuempresa.avisapago.ui.settings.SettingsScreen
import com.tuempresa.avisapago.util.VoiceAlertHelper

@Composable
fun AvisaPagoApp(
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()

    val voiceAlert = remember { VoiceAlertHelper(context) }
    DisposableEffect(Unit) {
        onDispose {
            voiceAlert.release()
        }
    }

    // Botón y gesto "Atrás" del sistema (solo en pantallas secundarias)
    BackHandler(
        enabled = state.currentScreen in listOf(
            AppScreen.OWNER_PERMISSIONS,
            AppScreen.OWNER_REVIEW,
            AppScreen.CASHIER_NEW_PAYMENT,
            AppScreen.SETTINGS
        )
    ) {
        viewModel.navigateBack()
    }

    when (state.currentScreen) {
        AppScreen.LOGIN -> LoginScreen(
            modifier = Modifier.fillMaxSize(),
            onLoginSuccess = { role -> viewModel.onLoginSuccess(role) }
        )

        AppScreen.OWNER_PERMISSIONS -> OwnerPermissionsScreen(
            modifier = Modifier.fillMaxSize(),
            onContinue = { viewModel.navigateTo(AppScreen.OWNER_HOME) }
        )

        AppScreen.OWNER_HOME -> OwnerHomeScreen(
            modifier = Modifier.fillMaxSize(),
            onOpenSettings = { viewModel.openSettings(AppScreen.OWNER_HOME) },
            onOpenPendingReview = { viewModel.navigateTo(AppScreen.OWNER_REVIEW) }
        )

        AppScreen.OWNER_REVIEW -> OwnerReviewScreen(
            modifier = Modifier.fillMaxSize(),
            onBack = { viewModel.navigateTo(AppScreen.OWNER_HOME) }
        )

        AppScreen.CASHIER_LIVE -> CashierLiveScreen(
            modifier = Modifier.fillMaxSize(),
            isOwnerOnline = state.isOwnerOnline,
            soundEnabled = state.soundEnabled,
            totalTodayFormatted = state.totalTodayFormatted,
            latestPayment = state.latestPayment,
            previousPayments = state.previousPayments,
            onToggleSound = { viewModel.toggleSound() },
            onTestSound = {
                if (state.soundEnabled) {
                    voiceAlert.speak(
                        "Pago recibido de ${state.latestPayment.payerName} por ${state.latestPayment.amountFormatted}"
                    )
                }
                if (state.vibrationEnabled) {
                    vibrateOnce(context)
                }
                viewModel.navigateTo(AppScreen.CASHIER_NEW_PAYMENT)
            },
            onOpenSettings = { viewModel.openSettings(AppScreen.CASHIER_LIVE) }
        )

        AppScreen.CASHIER_NEW_PAYMENT -> CashierNewPaymentScreen(
            modifier = Modifier.fillMaxSize(),
            onDismiss = { viewModel.navigateTo(AppScreen.CASHIER_LIVE) }
        )

        AppScreen.SETTINGS -> SettingsScreen(
            modifier = Modifier.fillMaxSize(),
            username = if (state.activeRole == UserRole.OWNER) "admin_dueno" else "cajero_mostrador",
            roleLabel = if (state.activeRole == UserRole.OWNER) "Administrador" else "Cajero",
            subtitle = if (state.activeRole == UserRole.OWNER) "Dueño del negocio" else "Mostrador principal",
            soundEnabled = state.soundEnabled,
            onSoundToggle = { viewModel.setSoundEnabled(it) },
            vibrationEnabled = state.vibrationEnabled,
            onVibrationToggle = { viewModel.setVibrationEnabled(it) },
            onTestSound = {
                if (state.soundEnabled) {
                    voiceAlert.speak("Prueba de sonido de AvisaPago")
                }
                if (state.vibrationEnabled) {
                    vibrateOnce(context)
                }
            },
            onBack = { viewModel.navigateBack() },
            onLogout = { viewModel.logout() }
        )
    }
}

private fun vibrateOnce(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        manager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createOneShot(180L, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(180L)
    }
}