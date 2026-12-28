package com.tuempresa.avisapago.data.repository

import com.google.gson.Gson
import com.tuempresa.avisapago.BuildConfig
import com.tuempresa.avisapago.data.local.LocalPaymentStore
import com.tuempresa.avisapago.data.local.SessionStore
import com.tuempresa.avisapago.data.local.StoredSession
import com.tuempresa.avisapago.data.remote.*
import retrofit2.Response
import java.io.IOException

sealed class ApiResult<out T> {
    data class Ok<T>(val data: T) : ApiResult<T>()
    data class Err(val message: String, val code: String? = null, val httpStatus: Int? = null) :
        ApiResult<Nothing>()
}

class AvisaRepository(
    val sessionStore: SessionStore,
    val localStore: LocalPaymentStore,
    private val networkClient: NetworkClient
) {
    private val gson = Gson()
    private val api: AvisaPagoApi get() = networkClient.api()

    fun updateCustomBaseUrl(url: String) {
        sessionStore.saveCustomBaseUrl(url)
        networkClient.invalidateClient()
    }

    suspend fun checkHealth(): ApiResult<HealthResponse> = safeCall { api.health() }

    suspend fun registerOwner(
        businessName: String,
        displayName: String,
        username: String,
        password: String
    ): ApiResult<StoredSession> {
        val res = safeCall {
            api.registerOwner(
                RegisterOwnerRequest(
                    businessName = businessName.trim(),
                    displayName = displayName.trim().ifBlank { null },
                    username = username.trim().lowercase(),
                    password = password,
                    installationId = sessionStore.getOrCreateInstallationId(),
                    deviceName = sessionStore.deviceDisplayName(),
                    appVersion = BuildConfig.VERSION_NAME
                )
            )
        }
        return when (res) {
            is ApiResult.Ok -> {
                val stored = res.data.toStored()
                sessionStore.saveSession(stored)
                ApiResult.Ok(stored)
            }
            is ApiResult.Err -> res
        }
    }

    suspend fun login(username: String, password: String): ApiResult<StoredSession> {
        val res = safeCall {
            api.login(
                LoginRequest(
                    username = username.trim().lowercase(),
                    password = password,
                    installationId = sessionStore.getOrCreateInstallationId(),
                    deviceName = sessionStore.deviceDisplayName(),
                    appVersion = BuildConfig.VERSION_NAME
                )
            )
        }
        return when (res) {
            is ApiResult.Ok -> {
                val stored = res.data.toStored()
                sessionStore.saveSession(stored)
                ApiResult.Ok(stored)
            }
            is ApiResult.Err -> res
        }
    }

    suspend fun logout() {
        val refresh = sessionStore.getRefreshToken()
        if (!refresh.isNullOrBlank()) {
            runCatching {
                api.logout(LogoutRequest(refresh, sessionStore.getOrCreateInstallationId()))
            }
        }
        sessionStore.clearSession()
    }

    suspend fun getMyDeviceStatus(): ApiResult<DeviceMeResponse> {
        val res = safeCall { api.getMyDevice() }
        if (res is ApiResult.Ok) {
            sessionStore.updateDeviceStatus(res.data.status)
        }
        return res
    }

    suspend fun listDevices(): ApiResult<List<DeviceDto>> =
        when (val r = safeCall { api.listDevices() }) {
            is ApiResult.Ok -> ApiResult.Ok(r.data.items)
            is ApiResult.Err -> r
        }

    suspend fun approveDevice(id: String): ApiResult<DeviceDto> =
        safeCall { api.approveDevice(id) }

    suspend fun revokeDevice(id: String): ApiResult<DeviceDto> =
        safeCall { api.revokeDevice(id) }

    suspend fun listCashiers(): ApiResult<List<CashierDto>> =
        when (val r = safeCall { api.listCashiers() }) {
            is ApiResult.Ok -> ApiResult.Ok(r.data.items)
            is ApiResult.Err -> r
        }

    suspend fun createCashier(
        username: String,
        password: String,
        displayName: String
    ): ApiResult<CashierDto> = safeCall {
        api.createCashier(
            CreateCashierRequest(
                username = username.trim().lowercase(),
                password = password,
                displayName = displayName.trim().ifBlank { null }
            )
        )
    }

    suspend fun setCashierActive(id: String, isActive: Boolean): ApiResult<CashierDto> =
        safeCall { api.updateCashier(id, UpdateCashierRequest(isActive = isActive)) }

    suspend fun deleteCashier(id: String): ApiResult<Unit> =
        safeCall { api.deleteCashier(id) }

    suspend fun listTodayPayments(after: Long = 0): ApiResult<PaymentsListResponse> {
        val res = safeCall { api.listPayments(after = after, limit = 100, day = "today") }
        if (res is ApiResult.Ok) {
            sessionStore.saveLastSeq(res.data.nextCursor)
        }
        return res
    }

    suspend fun markDelivered(paymentId: String): ApiResult<PaymentDto> =
        safeCall { api.markDelivered(paymentId) }

    suspend fun sendHeartbeat(listenerEnabled: Boolean): ApiResult<HeartbeatResponse> =
        safeCall {
            api.heartbeat(
                HeartbeatRequest(
                    installationId = sessionStore.getOrCreateInstallationId(),
                    deviceTime = System.currentTimeMillis(),
                    listenerEnabled = listenerEnabled,
                    pendingQueue = localStore.pendingCount.value,
                    appVersion = BuildConfig.VERSION_NAME
                )
            )
        }

    suspend fun getStatus(): ApiResult<StatusResponse> = safeCall { api.getStatus() }

    /**
     * Drena la cola offline en SQLite hacia POST /payments.
     * Devuelve true si todos los pendientes fueron sincronizados (o no había ninguno).
     */
    suspend fun flushPendingPayments(): Boolean {
        val session = sessionStore.getSession() ?: return false
        if (session.role != "OWNER") return true

        val pending = localStore.getPendingPayments()
        if (pending.isEmpty()) return true

        var allOk = true
        for (item in pending) {
            val res = safeCall {
                api.createPayment(
                    CreatePaymentRequest(
                        clientId = item.clientId,
                        payerName = item.payerName,
                        amountCents = item.amountCents,
                        rawText = item.rawText,
                        capturedAt = item.capturedAtMillis,
                        sentAt = System.currentTimeMillis(),
                        queued = item.attempts > 0,
                        installationId = sessionStore.getOrCreateInstallationId()
                    )
                )
            }
            when (res) {
                is ApiResult.Ok -> localStore.markPaymentSynced(item.clientId)
                is ApiResult.Err -> {
                    // 409 o 422 no se arreglan reintentando: los marcamos para no bloquear la cola
                    if (res.httpStatus == 409 || res.httpStatus == 422) {
                        localStore.markPaymentSynced(item.clientId)
                    } else {
                        localStore.incrementPaymentAttempt(item.clientId)
                        allOk = false
                    }
                }
            }
        }
        return allOk
    }

    private suspend fun <T> safeCall(block: suspend () -> Response<T>): ApiResult<T> {
        return try {
            val response = block()
            if (response.isSuccessful) {
                @Suppress("UNCHECKED_CAST")
                ApiResult.Ok((response.body() ?: Unit) as T)
            } else {
                val raw = response.errorBody()?.string()
                val parsed = runCatching { gson.fromJson(raw, ApiErrorEnvelope::class.java) }.getOrNull()
                val msg = parsed?.error?.message ?: "Error del servidor (${response.code()})"
                ApiResult.Err(msg, parsed?.error?.code, response.code())
            }
        } catch (_: IOException) {
            ApiResult.Err("No se pudo conectar al servidor. Revisa tu conexión o la URL.", "NETWORK_ERROR")
        } catch (e: Exception) {
            ApiResult.Err(e.message ?: "Error inesperado")
        }
    }

    private fun SessionResponse.toStored() = StoredSession(
        accessToken = accessToken,
        refreshToken = refreshToken,
        userId = user.id,
        username = user.username,
        displayName = user.displayName ?: user.username,
        role = user.role,
        businessId = business.id,
        businessName = business.name,
        deviceStatus = deviceStatus ?: if (user.role == "OWNER") "APPROVED" else "PENDING"
    )
}
