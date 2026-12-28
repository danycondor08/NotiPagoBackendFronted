package com.tuempresa.avisapago.data.remote

import com.tuempresa.avisapago.BuildConfig
import com.tuempresa.avisapago.data.local.SessionStore
import com.tuempresa.avisapago.data.local.StoredSession
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Construye Retrofit con:
 *  - `AuthInterceptor`: adjunta `Authorization: Bearer <token>` automáticamente.
 *  - `TokenAuthenticator`: si llega 401, rota el refresh token bajo un lock
 *    `synchronized` para que peticiones simultáneas no disparen `REFRESH_TOKEN_REUSED`.
 */
class NetworkClient(
    private val sessionStore: SessionStore,
    private val onSessionInvalidated: () -> Unit
) {
    private val refreshLock = Any()

    @Volatile
    private var cachedUrl: String? = null

    @Volatile
    private var cachedApi: AvisaPagoApi? = null

    fun api(): AvisaPagoApi {
        val targetUrl = sessionStore.getEffectiveBaseUrl()
        val existing = cachedApi
        if (existing != null && cachedUrl == targetUrl) return existing

        synchronized(this) {
            if (cachedApi != null && cachedUrl == targetUrl) return cachedApi!!
            val created = buildApi(targetUrl)
            cachedUrl = targetUrl
            cachedApi = created
            return created
        }
    }

    fun invalidateClient() {
        synchronized(this) {
            cachedApi = null
            cachedUrl = null
        }
    }

    private fun buildApi(baseUrl: String): AvisaPagoApi {
        val logger = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            redactHeader("Authorization")
        }

        // Cliente sin authenticator SOLO para llamar /auth/refresh
        val refreshClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(logger)
            .build()

        val refreshApi = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(refreshClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AvisaPagoApi::class.java)

        val authInterceptor = Interceptor { chain ->
            val req = chain.request()
            val path = req.url.encodedPath
            val isPublic = path.endsWith("/auth/login") ||
                path.endsWith("/auth/register") ||
                path.endsWith("/auth/refresh") ||
                path.endsWith("/health")
            val token = sessionStore.getAccessToken()
            val nextReq = if (!isPublic && !token.isNullOrBlank()) {
                req.newBuilder().header("Authorization", "Bearer $token").build()
            } else {
                req
            }
            chain.proceed(nextReq)
        }

        val authenticator = object : Authenticator {
            override fun authenticate(route: Route?, response: Response): Request? {
                if (responseCount(response) >= 2) return null
                val path = response.request.url.encodedPath
                if (path.endsWith("/auth/login") || path.endsWith("/auth/refresh")) return null

                val attemptedToken = response.request.header("Authorization")
                    ?.removePrefix("Bearer ")
                    ?.trim()

                synchronized(refreshLock) {
                    val currentToken = sessionStore.getAccessToken()
                    // Si otro hilo ya refrescó el token mientras esperábamos, reusamos el nuevo
                    if (!currentToken.isNullOrBlank() && currentToken != attemptedToken) {
                        return response.request.newBuilder()
                            .header("Authorization", "Bearer $currentToken")
                            .build()
                    }

                    val refreshToken = sessionStore.getRefreshToken() ?: run {
                        sessionStore.clearSession()
                        onSessionInvalidated()
                        return null
                    }

                    val refreshRes = try {
                        refreshApi.refreshSync(RefreshRequest(refreshToken)).execute()
                    } catch (_: Exception) {
                        return null
                    }

                    val body = refreshRes.body()
                    if (refreshRes.isSuccessful && body != null) {
                        sessionStore.saveSession(
                            StoredSession(
                                accessToken = body.accessToken,
                                refreshToken = body.refreshToken,
                                userId = body.user.id,
                                username = body.user.username,
                                displayName = body.user.displayName ?: body.user.username,
                                role = body.user.role,
                                businessId = body.business.id,
                                businessName = body.business.name,
                                deviceStatus = body.deviceStatus ?: "APPROVED"
                            )
                        )
                        return response.request.newBuilder()
                            .header("Authorization", "Bearer ${body.accessToken}")
                            .build()
                    }

                    if (refreshRes.code() == 401 || refreshRes.code() == 403) {
                        sessionStore.clearSession()
                        onSessionInvalidated()
                    }
                    return null
                }
            }
        }

        val mainClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(authInterceptor)
            .addInterceptor(logger)
            .authenticator(authenticator)
            .build()

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(mainClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AvisaPagoApi::class.java)
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
