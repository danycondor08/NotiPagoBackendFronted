package com.tuempresa.avisapago.ui.owner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tuempresa.avisapago.data.local.LocalPaymentStore
import com.tuempresa.avisapago.data.local.UnrecognizedNoticeRecord
import com.tuempresa.avisapago.data.remote.CashierDto
import com.tuempresa.avisapago.data.remote.DeviceDto
import com.tuempresa.avisapago.data.repository.ApiResult
import com.tuempresa.avisapago.data.repository.AvisaRepository
import com.tuempresa.avisapago.ui.common.TimeFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class OwnerDashboardUiState(
    val businessName: String = "",
    val totalTodayFormatted: String = "S/ 0.00",
    val paymentCount: Int = 0,
    val pendingDevicesCount: Int = 0,
    val approvedCashiersDevices: Int = 0,
    val recentPayments: List<OwnerPaymentItemUi> = emptyList(),
    val isRefreshing: Boolean = false,
    val errorBanner: String? = null
)

data class OwnerPermissionsUiState(
    val isTestingConnection: Boolean = false,
    val isConnectionTested: Boolean = false,
    val connectionError: String? = null
)

data class OwnerTeamUiState(
    val myInstallationId: String = "",
    val devices: List<DeviceDto> = emptyList(),
    val cashiers: List<CashierDto> = emptyList(),
    val loading: Boolean = false,
    val feedback: String? = null
)

class OwnerViewModel(
    private val repository: AvisaRepository,
    private val localStore: LocalPaymentStore
) : ViewModel() {

    private val _dashboard = MutableStateFlow(
        OwnerDashboardUiState(
            businessName = repository.sessionStore.getSession()?.businessName.orEmpty()
        )
    )
    val dashboard: StateFlow<OwnerDashboardUiState> = _dashboard.asStateFlow()

    private val _permissions = MutableStateFlow(OwnerPermissionsUiState())
    val permissions: StateFlow<OwnerPermissionsUiState> = _permissions.asStateFlow()

    private val _team = MutableStateFlow(
        OwnerTeamUiState(myInstallationId = repository.sessionStore.getOrCreateInstallationId())
    )
    val team: StateFlow<OwnerTeamUiState> = _team.asStateFlow()

    val unrecognizedNotices: StateFlow<List<UnrecognizedNoticeRecord>> = localStore.unrecognized
    val offlineQueueCount: StateFlow<Int> = localStore.pendingCount

    // Sincronización incremental contra PostgreSQL (sin tope de 100 pagos/día)
    private val paymentsById = LinkedHashMap<String, OwnerPaymentItemUi>()
    private var maxSeq: Long = 0L
    private var currentLimaDay: String? = null
    private var pollingJob: Job? = null

    fun startDashboardSync(listenerEnabledProvider: () -> Boolean) {
        if (pollingJob?.isActive == true) return
        _dashboard.update {
            it.copy(businessName = repository.sessionStore.getSession()?.businessName.orEmpty())
        }
        pollingJob = viewModelScope.launch {
            // Heartbeat solo al abrir el panel (el periódico cada 15 min lo hace HeartbeatWorker)
            repository.sendHeartbeat(listenerEnabledProvider())
            while (isActive) {
                refreshDashboardInternal(forceFull = false)
                delay(8000)
            }
        }
    }

    fun stopDashboardSync() {
        pollingJob?.cancel()
        pollingJob = null
    }

    fun resetOnLogout() {
        stopDashboardSync()
        paymentsById.clear()
        maxSeq = 0L
        currentLimaDay = null
        _dashboard.value = OwnerDashboardUiState()
        _permissions.value = OwnerPermissionsUiState()
        _team.value = OwnerTeamUiState(myInstallationId = repository.sessionStore.getOrCreateInstallationId())
    }

    fun refreshDashboardNow() {
        viewModelScope.launch { refreshDashboardInternal(forceFull = true) }
    }

    private suspend fun refreshDashboardInternal(forceFull: Boolean) {
        _dashboard.update { it.copy(isRefreshing = true) }
        if (localStore.pendingCount.value > 0) {
            repository.flushPendingPayments()
        }

        // Si hay pagos aún sin entregar al cajero, re-consultamos solo desde el más antiguo pendiente
        // para actualizar su check "Entregado al cajero" sin re-descargar todo el día.
        val minPendingSeq = paymentsById.values
            .filter { !it.isDelivered }
            .minOfOrNull { it.seq }
        val fetchAfter = when {
            forceFull || maxSeq == 0L -> 0L
            minPendingSeq != null -> (minPendingSeq - 1L).coerceAtLeast(0L)
            else -> maxSeq
        }

        when (val payRes = repository.fetchTodayPaymentsSince(after = fetchAfter)) {
            is ApiResult.Ok -> {
                val body = payRes.data
                val summaryDay = body.summary?.day
                // Cambio de día en Lima (medianoche): reiniciamos caché local del día
                if (summaryDay != null && currentLimaDay != null && summaryDay != currentLimaDay) {
                    paymentsById.clear()
                    maxSeq = 0L
                    currentLimaDay = summaryDay
                    refreshDashboardInternal(forceFull = true)
                    return
                }
                if (summaryDay != null) currentLimaDay = summaryDay
                if (forceFull) paymentsById.clear()

                for (p in body.items) {
                    paymentsById[p.id] = OwnerPaymentItemUi(
                        id = p.id,
                        seq = p.seq,
                        payerName = p.payerName,
                        amountFormatted = p.amountText,
                        timeText = TimeFormatter.formatIsoTime(p.capturedAt),
                        source = p.source,
                        isDelivered = p.deliveredAt != null
                    )
                    if (p.seq > maxSeq) maxSeq = p.seq
                }

                val sorted = paymentsById.values.sortedByDescending { it.seq }
                _dashboard.update {
                    it.copy(
                        totalTodayFormatted = body.summary?.totalText ?: it.totalTodayFormatted,
                        paymentCount = body.summary?.count ?: sorted.size,
                        recentPayments = sorted,
                        errorBanner = null,
                        isRefreshing = false
                    )
                }
            }
            is ApiResult.Err -> {
                _dashboard.update { it.copy(errorBanner = payRes.message, isRefreshing = false) }
            }
        }

        when (val devRes = repository.listDevices()) {
            is ApiResult.Ok -> {
                _dashboard.update {
                    it.copy(
                        pendingDevicesCount = devRes.data.count { d -> d.status == "PENDING" },
                        approvedCashiersDevices = devRes.data.count { d ->
                            d.status == "APPROVED" && d.user.role == "CASHIER"
                        }
                    )
                }
            }
            is ApiResult.Err -> Unit
        }
    }

    // --- Permisos: paso 3 (conexión real contra backend/PostgreSQL) ---
    fun testConnection(hasNotificationAccess: Boolean) {
        if (_permissions.value.isTestingConnection) return
        viewModelScope.launch {
            _permissions.update { it.copy(isTestingConnection = true, connectionError = null) }
            when (val res = repository.checkHealth()) {
                is ApiResult.Ok -> {
                    repository.sendHeartbeat(hasNotificationAccess)
                    _permissions.update {
                        it.copy(isTestingConnection = false, isConnectionTested = true)
                    }
                }
                is ApiResult.Err -> {
                    _permissions.update {
                        it.copy(
                            isTestingConnection = false,
                            isConnectionTested = false,
                            connectionError = res.message
                        )
                    }
                }
            }
        }
    }

    // --- Avisos por revisar (ejecuta SQLite en Dispatchers.IO) ---
    fun markNoticeReviewed(id: Long) {
        viewModelScope.launch { localStore.markNoticeReviewed(id) }
    }

    // --- Gestión de Cajeros y Móviles ---
    fun loadTeamAndDevices() {
        viewModelScope.launch {
            _team.update { it.copy(loading = true) }
            val devRes = repository.listDevices()
            val cashRes = repository.listCashiers()
            _team.update { current ->
                current.copy(
                    devices = (devRes as? ApiResult.Ok)?.data ?: current.devices,
                    cashiers = (cashRes as? ApiResult.Ok)?.data ?: current.cashiers,
                    loading = false,
                    feedback = (devRes as? ApiResult.Err)?.message
                        ?: (cashRes as? ApiResult.Err)?.message
                        ?: current.feedback
                )
            }
        }
    }

    fun updateDeviceName(
        deviceId: String,
        newName: String,
        onResult: (error: String?) -> Unit
    ) {
        viewModelScope.launch {
            when (val r = repository.updateDeviceName(deviceId, newName)) {
                is ApiResult.Ok -> {
                    _team.update { it.copy(feedback = "Móvil renombrado a \"${r.data.deviceName}\"") }
                    loadTeamAndDevices()
                    onResult(null)
                }
                is ApiResult.Err -> onResult(r.message)
            }
        }
    }

    fun approveDevice(deviceId: String) {
        viewModelScope.launch {
            when (val r = repository.approveDevice(deviceId)) {
                is ApiResult.Ok -> {
                    _team.update { it.copy(feedback = "Móvil aprobado") }
                    loadTeamAndDevices()
                }
                is ApiResult.Err -> _team.update { it.copy(feedback = r.message) }
            }
        }
    }

    fun revokeDevice(deviceId: String) {
        viewModelScope.launch {
            when (val r = repository.revokeDevice(deviceId)) {
                is ApiResult.Ok -> {
                    _team.update { it.copy(feedback = "Móvil revocado") }
                    loadTeamAndDevices()
                }
                is ApiResult.Err -> _team.update { it.copy(feedback = r.message) }
            }
        }
    }

    fun createCashier(
        username: String,
        password: String,
        displayName: String,
        isActive: Boolean,
        onResult: (error: String?) -> Unit
    ) {
        viewModelScope.launch {
            when (val r = repository.createCashier(username, password, displayName, isActive)) {
                is ApiResult.Ok -> {
                    val statusMsg = if (r.data.isActive) "habilitado" else "creado (deshabilitado)"
                    _team.update { it.copy(feedback = "Cajero @${r.data.username} $statusMsg") }
                    loadTeamAndDevices()
                    onResult(null)
                }
                is ApiResult.Err -> onResult(r.message)
            }
        }
    }

    fun updateCashier(
        cashierId: String,
        username: String,
        displayName: String,
        newPassword: String?,
        isActive: Boolean,
        onResult: (error: String?) -> Unit
    ) {
        viewModelScope.launch {
            when (
                val r = repository.updateCashier(
                    id = cashierId,
                    username = username,
                    displayName = displayName,
                    password = newPassword?.takeIf { it.isNotEmpty() },
                    isActive = isActive
                )
            ) {
                is ApiResult.Ok -> {
                    _team.update { it.copy(feedback = "Cajero @${r.data.username} actualizado") }
                    loadTeamAndDevices()
                    onResult(null)
                }
                is ApiResult.Err -> onResult(r.message)
            }
        }
    }

    fun setCashierActive(cashierId: String, active: Boolean) {
        viewModelScope.launch {
            when (val r = repository.setCashierActive(cashierId, active)) {
                is ApiResult.Ok -> {
                    _team.update {
                        it.copy(feedback = if (active) "Cajero activado" else "Cajero desactivado")
                    }
                    loadTeamAndDevices()
                }
                is ApiResult.Err -> _team.update { it.copy(feedback = r.message) }
            }
        }
    }

    fun deleteCashier(cashierId: String) {
        viewModelScope.launch {
            when (val r = repository.deleteCashier(cashierId)) {
                is ApiResult.Ok -> {
                    _team.update { it.copy(feedback = "Cajero eliminado") }
                    loadTeamAndDevices()
                }
                is ApiResult.Err -> _team.update { it.copy(feedback = r.message) }
            }
        }
    }

    override fun onCleared() {
        stopDashboardSync()
        super.onCleared()
    }
}
