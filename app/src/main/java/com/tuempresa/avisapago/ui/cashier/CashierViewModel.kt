package com.tuempresa.avisapago.ui.cashier

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tuempresa.avisapago.data.repository.ApiResult
import com.tuempresa.avisapago.data.repository.AvisaRepository
import com.tuempresa.avisapago.ui.common.AlertSoundPlayer
import com.tuempresa.avisapago.ui.common.TimeFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class CashierLiveUiState(
    val businessName: String = "",
    val alertsMuted: Boolean = false,
    val isOwnerOnline: Boolean = true,
    val lastSignalText: String = "--:--",
    val totalTodayFormatted: String = "S/ 0.00",
    val totalCount: Int = 0,
    val payments: List<CashierPaymentUi> = emptyList(),
    val activeAlertPayment: CashierPaymentUi? = null,
    val deviceRevoked: Boolean = false,
    val errorBanner: String? = null
)

data class PendingApprovalUiState(
    val businessName: String = "",
    val deviceName: String = "",
    val status: String = "PENDING",
    val lastError: String? = null
)

class CashierViewModel(
    private val repository: AvisaRepository,
    private val soundPlayer: AlertSoundPlayer
) : ViewModel() {

    private val _liveState = MutableStateFlow(
        CashierLiveUiState(
            businessName = repository.sessionStore.getSession()?.businessName.orEmpty()
        )
    )
    val liveState: StateFlow<CashierLiveUiState> = _liveState.asStateFlow()

    private val _pendingState = MutableStateFlow(
        PendingApprovalUiState(
            businessName = repository.sessionStore.getSession()?.businessName.orEmpty()
                .ifBlank { "tu negocio" },
            deviceName = repository.sessionStore.deviceDisplayName()
        )
    )
    val pendingState: StateFlow<PendingApprovalUiState> = _pendingState.asStateFlow()

    // Sincronización incremental contra PostgreSQL usando el cursor `seq`
    private val paymentsById = LinkedHashMap<String, CashierPaymentUi>()
    private var cursorSeq: Long = 0L
    private var initialized: Boolean = false
    private var currentLimaDay: String? = null

    private var livePollingJob: Job? = null
    private var approvalPollingJob: Job? = null

    fun startPendingApprovalPolling(onApproved: () -> Unit) {
        if (approvalPollingJob?.isActive == true) return
        _pendingState.update {
            it.copy(
                businessName = repository.sessionStore.getSession()?.businessName.orEmpty()
                    .ifBlank { "tu negocio" },
                deviceName = repository.sessionStore.deviceDisplayName(),
                status = "PENDING",
                lastError = null
            )
        }
        approvalPollingJob = viewModelScope.launch {
            while (isActive) {
                when (val res = repository.getMyDeviceStatus()) {
                    is ApiResult.Ok -> {
                        _pendingState.update { it.copy(status = res.data.status, lastError = null) }
                        if (res.data.status == "APPROVED") {
                            _liveState.update { it.copy(deviceRevoked = false) }
                            onApproved()
                            break
                        }
                        if (res.data.status == "REVOKED") break
                    }
                    is ApiResult.Err -> {
                        _pendingState.update { it.copy(lastError = res.message) }
                    }
                }
                delay(3000)
            }
        }
    }

    fun stopPendingApprovalPolling() {
        approvalPollingJob?.cancel()
        approvalPollingJob = null
    }

    fun startLiveSync() {
        if (livePollingJob?.isActive == true) return
        _liveState.update {
            it.copy(
                businessName = repository.sessionStore.getSession()?.businessName.orEmpty(),
                deviceRevoked = false
            )
        }
        livePollingJob = viewModelScope.launch {
            while (isActive) {
                if (!syncOnce()) break
                delay(4000)
            }
        }
    }

    /** Devuelve false si el móvil fue revocado y debe detener el ciclo. */
    private suspend fun syncOnce(): Boolean {
        when (val statusRes = repository.getStatus()) {
            is ApiResult.Ok -> {
                _liveState.update {
                    it.copy(
                        isOwnerOnline = statusRes.data.ownerOnline,
                        lastSignalText = TimeFormatter.formatIsoTime(statusRes.data.lastSeenAt)
                    )
                }
            }
            is ApiResult.Err -> {
                if (isDeviceAuthError(statusRes.code)) {
                    _liveState.update { it.copy(deviceRevoked = true) }
                    return false
                }
            }
        }

        // Solo pedimos el delta posterior a `cursorSeq` (PostgreSQL usa índice (business_id, seq))
        when (val payRes = repository.fetchTodayPaymentsSince(after = cursorSeq)) {
            is ApiResult.Ok -> {
                val body = payRes.data
                val summaryDay = body.summary?.day
                if (summaryDay != null && currentLimaDay != null && summaryDay != currentLimaDay) {
                    // Cambio de día en Lima: limpiar lista y sincronizar el nuevo día desde 0
                    paymentsById.clear()
                    cursorSeq = 0L
                    currentLimaDay = summaryDay
                    return syncOnce()
                }
                if (summaryDay != null) currentLimaDay = summaryDay

                var newestDelta: CashierPaymentUi? = null
                for (p in body.items) {
                    val ui = CashierPaymentUi(
                        id = p.id,
                        seq = p.seq,
                        payerName = p.payerName,
                        amountFormatted = p.amountText,
                        timeText = TimeFormatter.formatIsoTime(p.capturedAt),
                        source = p.source,
                        isDelayed = p.isLate
                    )
                    paymentsById[p.id] = ui
                    if (p.seq > cursorSeq) cursorSeq = p.seq
                    if (p.deliveredAt == null) {
                        repository.markDelivered(p.id)
                    }
                    if (newestDelta == null || ui.seq > newestDelta.seq) {
                        newestDelta = ui
                    }
                }

                // Solo disparamos alerta sonora para pagos llegados DESPUÉS de la carga inicial
                var triggeredAlert: CashierPaymentUi? = null
                if (initialized && newestDelta != null) {
                    playAlertIfAllowed()
                    triggeredAlert = newestDelta
                }
                initialized = true

                val sorted = paymentsById.values.sortedByDescending { it.seq }
                _liveState.update { cur ->
                    cur.copy(
                        totalTodayFormatted = body.summary?.totalText ?: cur.totalTodayFormatted,
                        totalCount = body.summary?.count ?: sorted.size,
                        payments = sorted,
                        activeAlertPayment = triggeredAlert ?: cur.activeAlertPayment,
                        errorBanner = null
                    )
                }
            }
            is ApiResult.Err -> {
                if (isDeviceAuthError(payRes.code)) {
                    _liveState.update { it.copy(deviceRevoked = true) }
                    return false
                }
                _liveState.update { it.copy(errorBanner = payRes.message) }
            }
        }
        return true
    }

    fun stopLiveSync() {
        livePollingJob?.cancel()
        livePollingJob = null
    }

    fun toggleAlertsMuted() {
        _liveState.update { it.copy(alertsMuted = !it.alertsMuted) }
    }

    fun triggerTestAlert() {
        playAlertIfAllowed()
        val demo = _liveState.value.payments.firstOrNull() ?: CashierPaymentUi(
            id = "demo",
            seq = 0,
            payerName = "Cliente de prueba",
            amountFormatted = "S/ 25.00",
            timeText = "Ahora"
        )
        _liveState.update { it.copy(activeAlertPayment = demo) }
    }

    fun dismissActiveAlert() {
        _liveState.update { it.copy(activeAlertPayment = null) }
    }

    fun resetOnLogout() {
        stopLiveSync()
        stopPendingApprovalPolling()
        paymentsById.clear()
        cursorSeq = 0L
        initialized = false
        currentLimaDay = null
        _liveState.value = CashierLiveUiState()
        _pendingState.value = PendingApprovalUiState()
    }

    private fun playAlertIfAllowed() {
        if (_liveState.value.alertsMuted) return
        soundPlayer.playPaymentAlert(
            soundEnabled = repository.sessionStore.isSoundEnabled(),
            vibrationEnabled = repository.sessionStore.isVibrationEnabled()
        )
    }

    private fun isDeviceAuthError(code: String?) =
        code == "DEVICE_REVOKED" || code == "DEVICE_NOT_AUTHORIZED"

    override fun onCleared() {
        stopLiveSync()
        stopPendingApprovalPolling()
        super.onCleared()
    }
}
