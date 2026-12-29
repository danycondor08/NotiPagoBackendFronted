package com.tuempresa.avisapago.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.tuempresa.avisapago.AvisaPagoApp
import com.tuempresa.avisapago.ui.auth.AuthViewModel
import com.tuempresa.avisapago.ui.cashier.CashierViewModel
import com.tuempresa.avisapago.ui.owner.OwnerViewModel
import com.tuempresa.avisapago.ui.settings.SettingsViewModel

/**
 * Fábrica central de ViewModels: inyecta dependencias desde `AvisaPagoApp`
 * para que las pantallas Compose nunca acoplen el singleton directamente.
 */
object AvisaViewModelFactory : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val app = AvisaPagoApp.instance
        return when {
            modelClass.isAssignableFrom(AuthViewModel::class.java) ->
                AuthViewModel(app.repository) as T
            modelClass.isAssignableFrom(OwnerViewModel::class.java) ->
                OwnerViewModel(app.repository, app.localStore) as T
            modelClass.isAssignableFrom(CashierViewModel::class.java) ->
                CashierViewModel(app.repository, app.alertSoundPlayer) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) ->
                SettingsViewModel(app.repository, app.alertSoundPlayer) as T
            else -> throw IllegalArgumentException("ViewModel desconocido: ${modelClass.name}")
        }
    }
}
