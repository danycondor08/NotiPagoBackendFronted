package com.tuempresa.avisapago

import android.app.Application
import com.tuempresa.avisapago.data.local.LocalPaymentStore
import com.tuempresa.avisapago.data.local.SessionStore
import com.tuempresa.avisapago.data.remote.NetworkClient
import com.tuempresa.avisapago.data.repository.AvisaRepository
import com.tuempresa.avisapago.ui.common.AlertSoundPlayer
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Contenedor de dependencias de toda la app (compartido por UI, Listener y WorkManager).
 */
class AvisaPagoApp : Application() {

    lateinit var sessionStore: SessionStore
        private set
    lateinit var localStore: LocalPaymentStore
        private set
    lateinit var repository: AvisaRepository
        private set
    lateinit var alertSoundPlayer: AlertSoundPlayer
        private set

    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    override fun onCreate() {
        super.onCreate()
        instance = this
        sessionStore = SessionStore(this)
        localStore = LocalPaymentStore(this)
        alertSoundPlayer = AlertSoundPlayer(this)
        val networkClient = NetworkClient(sessionStore) {
            _sessionExpired.tryEmit(Unit)
        }
        repository = AvisaRepository(sessionStore, localStore, networkClient)
    }

    companion object {
        lateinit var instance: AvisaPagoApp
            private set
    }
}
