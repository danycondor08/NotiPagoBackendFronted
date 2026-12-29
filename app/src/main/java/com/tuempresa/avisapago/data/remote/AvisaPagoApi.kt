package com.tuempresa.avisapago.data.remote

import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface AvisaPagoApi {

    @GET("health")
    suspend fun health(): Response<HealthResponse>

    // --- Auth ---
    @POST("auth/register")
    suspend fun registerOwner(@Body body: RegisterOwnerRequest): Response<SessionResponse>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<SessionResponse>

    @POST("auth/refresh")
    fun refreshSync(@Body body: RefreshRequest): Call<SessionResponse>

    @POST("auth/logout")
    suspend fun logout(@Body body: LogoutRequest): Response<Unit>

    // --- Cashiers (solo OWNER) ---
    @POST("cashiers")
    suspend fun createCashier(@Body body: CreateCashierRequest): Response<CashierDto>

    @GET("cashiers")
    suspend fun listCashiers(): Response<CashiersListResponse>

    @PATCH("cashiers/{id}")
    suspend fun updateCashier(
        @Path("id") id: String,
        @Body body: UpdateCashierRequest
    ): Response<CashierDto>

    @DELETE("cashiers/{id}")
    suspend fun deleteCashier(@Path("id") id: String): Response<Unit>

    // --- Devices ---
    @GET("devices/me")
    suspend fun getMyDevice(): Response<DeviceMeResponse>

    @PUT("devices/fcm-token")
    suspend fun registerFcmToken(@Body body: RegisterFcmTokenRequest): Response<RegisterFcmTokenResponse>

    @GET("devices")
    suspend fun listDevices(): Response<DevicesListResponse>

    @PATCH("devices/{id}")
    suspend fun updateDevice(
        @Path("id") id: String,
        @Body body: UpdateDeviceRequest
    ): Response<DeviceDto>

    @POST("devices/{id}/approve")
    suspend fun approveDevice(@Path("id") id: String): Response<DeviceDto>

    @POST("devices/{id}/revoke")
    suspend fun revokeDevice(@Path("id") id: String): Response<DeviceDto>

    // --- Payments ---
    @POST("payments")
    suspend fun createPayment(@Body body: CreatePaymentRequest): Response<CreatePaymentResponse>

    @GET("payments")
    suspend fun listPayments(
        @Query("after") after: Long = 0,
        @Query("limit") limit: Int = 100,
        @Query("day") day: String? = "today"
    ): Response<PaymentsListResponse>

    @POST("payments/{id}/delivered")
    suspend fun markDelivered(@Path("id") id: String): Response<PaymentDto>

    // --- Heartbeat & Status ---
    @POST("heartbeat")
    suspend fun heartbeat(@Body body: HeartbeatRequest): Response<HeartbeatResponse>

    @GET("status")
    suspend fun getStatus(): Response<StatusResponse>
}
