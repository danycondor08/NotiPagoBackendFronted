package com.tuempresa.avisapago.data.remote

data class ApiErrorEnvelope(
    val error: ApiErrorBody? = null
)

data class ApiErrorDetail(
    val field: String? = null,
    val message: String? = null
)

data class ApiErrorBody(
    val code: String? = null,
    val message: String? = null,
    val details: List<ApiErrorDetail>? = null
)

data class HealthResponse(
    val status: String,
    val db: String,
    val uptimeSec: Long,
    val time: String
)

data class RegisterOwnerRequest(
    val businessName: String,
    val username: String,
    val password: String,
    val displayName: String? = null,
    val installationId: String,
    val deviceName: String? = null,
    val appVersion: String? = null
)

data class LoginRequest(
    val username: String,
    val password: String,
    val installationId: String,
    val deviceName: String? = null,
    val appVersion: String? = null
)

data class RefreshRequest(
    val refreshToken: String
)

data class LogoutRequest(
    val refreshToken: String,
    val installationId: String
)

data class SessionUserDto(
    val id: String,
    val username: String,
    val displayName: String?,
    val role: String
)

data class BusinessDto(
    val id: String,
    val name: String
)

data class SessionResponse(
    val accessToken: String,
    val accessTokenExpiresIn: Int,
    val refreshToken: String,
    val deviceStatus: String?,
    val user: SessionUserDto,
    val business: BusinessDto
)

data class CreateCashierRequest(
    val username: String,
    val password: String,
    val displayName: String? = null,
    val isActive: Boolean = true
)

data class UpdateCashierRequest(
    val username: String? = null,
    val displayName: String? = null,
    val password: String? = null,
    val isActive: Boolean? = null
)

data class CashierDeviceSummaryDto(
    val id: String,
    val installationId: String,
    val deviceName: String?,
    val status: String,
    val lastSeenAt: String?
)

data class CashierDto(
    val id: String,
    val username: String,
    val displayName: String?,
    val isActive: Boolean,
    val createdAt: String,
    val devices: List<CashierDeviceSummaryDto> = emptyList()
)

data class CashiersListResponse(
    val items: List<CashierDto>
)

data class DeviceUserRefDto(
    val id: String,
    val username: String,
    val displayName: String?,
    val role: String
)

data class DeviceDto(
    val id: String,
    val installationId: String,
    val deviceName: String?,
    val status: String, // PENDING | APPROVED | REVOKED
    val appVersion: String?,
    val approvedAt: String?,
    val revokedAt: String?,
    val lastSeenAt: String?,
    val user: DeviceUserRefDto
)

data class UpdateDeviceRequest(
    val deviceName: String
)

data class DevicesListResponse(
    val items: List<DeviceDto>
)

data class DeviceMeResponse(
    val id: String?,
    val installationId: String?,
    val deviceName: String?,
    val status: String,
    val approvedAt: String?,
    val revokedAt: String?
)

data class RegisterFcmTokenRequest(
    val installationId: String,
    val fcmToken: String,
    val appVersion: String? = null,
    val deviceName: String? = null
)

data class RegisterFcmTokenResponse(
    val id: String,
    val installationId: String,
    val status: String,
    val appVersion: String?,
    val lastSeenAt: String?
)

data class CreatePaymentRequest(
    val clientId: String,
    val payerName: String,
    val amountCents: Long,
    val rawText: String? = null,
    val source: String = "YAPE",
    val capturedAt: Long,
    val sentAt: Long,
    val queued: Boolean = false,
    val installationId: String
)

data class PaymentDto(
    val id: String,
    val seq: Long,
    val clientId: String,
    val payerName: String,
    val amountCents: Long,
    val amountText: String,
    val source: String,
    val capturedAt: String,
    val receivedAt: String,
    val deliveredAt: String?,
    val isLate: Boolean,
    val rawText: String? = null
)

data class CreatePaymentResponse(
    val created: Boolean,
    val payment: PaymentDto
)

data class PaymentsSummaryDto(
    val day: String,
    val count: Int,
    val totalCents: Long,
    val totalText: String
)

data class PaymentsListResponse(
    val items: List<PaymentDto>,
    val nextCursor: Long,
    val hasMore: Boolean,
    val summary: PaymentsSummaryDto?
)

data class HeartbeatRequest(
    val installationId: String,
    val deviceTime: Long,
    val listenerEnabled: Boolean,
    val pendingQueue: Int,
    val appVersion: String? = null
)

data class HeartbeatResponse(
    val serverTime: String,
    val clockOffsetMs: Long,
    val offlineThresholdSec: Int
)

data class StatusResponse(
    val ownerOnline: Boolean,
    val lastSeenAt: String?,
    val secondsSinceLastSeen: Long?,
    val offlineThresholdSec: Int,
    val listenerEnabled: Boolean?,
    val pendingQueue: Int?,
    val serverTime: String
)
