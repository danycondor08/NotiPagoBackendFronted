package com.tuempresa.avisapago.data.local

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.tuempresa.avisapago.BuildConfig
import java.util.UUID

data class StoredSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val username: String,
    val displayName: String,
    val role: String, // OWNER | CASHIER
    val businessId: String,
    val businessName: String,
    val deviceStatus: String // PENDING | APPROVED | REVOKED
)

/**
 * Almacena tokens y estado de sesión cifrados con Android Keystore.
 * `installationId` se genera una única vez por instalación y sobrevive a logouts.
 */
class SessionStore(context: Context) {

    private val prefs: SharedPreferences = createSecurePrefs(context.applicationContext)

    private fun createSecurePrefs(appContext: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appContext,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (_: Exception) {
            appContext.getSharedPreferences("${PREFS_NAME}_fallback", Context.MODE_PRIVATE)
        }
    }

    fun getOrCreateInstallationId(): String {
        val existing = prefs.getString(KEY_INSTALLATION_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = "and-${UUID.randomUUID()}"
        prefs.edit().putString(KEY_INSTALLATION_ID, created).apply()
        return created
    }

    fun deviceDisplayName(): String {
        val brand = Build.MANUFACTURER.orEmpty().trim().replaceFirstChar { it.uppercase() }
        val model = Build.MODEL.orEmpty().trim()
        return if (model.startsWith(brand, ignoreCase = true)) model else "$brand $model".trim()
    }

    fun saveSession(session: StoredSession) {
        prefs.edit()
            .putString(KEY_ACCESS_TOKEN, session.accessToken)
            .putString(KEY_REFRESH_TOKEN, session.refreshToken)
            .putString(KEY_USER_ID, session.userId)
            .putString(KEY_USERNAME, session.username)
            .putString(KEY_DISPLAY_NAME, session.displayName)
            .putString(KEY_ROLE, session.role)
            .putString(KEY_BUSINESS_ID, session.businessId)
            .putString(KEY_BUSINESS_NAME, session.businessName)
            .putString(KEY_DEVICE_STATUS, session.deviceStatus)
            .apply()
    }

    fun updateDeviceStatus(status: String) {
        prefs.edit().putString(KEY_DEVICE_STATUS, status).apply()
    }

    fun getSession(): StoredSession? {
        val access = prefs.getString(KEY_ACCESS_TOKEN, null) ?: return null
        val refresh = prefs.getString(KEY_REFRESH_TOKEN, null) ?: return null
        val userId = prefs.getString(KEY_USER_ID, null) ?: return null
        val username = prefs.getString(KEY_USERNAME, null) ?: return null
        val role = prefs.getString(KEY_ROLE, null) ?: return null
        val businessId = prefs.getString(KEY_BUSINESS_ID, null) ?: return null
        val businessName = prefs.getString(KEY_BUSINESS_NAME, null) ?: ""
        val displayName = prefs.getString(KEY_DISPLAY_NAME, null) ?: username
        val deviceStatus = prefs.getString(KEY_DEVICE_STATUS, null) ?: "PENDING"
        return StoredSession(
            accessToken = access,
            refreshToken = refresh,
            userId = userId,
            username = username,
            displayName = displayName,
            role = role,
            businessId = businessId,
            businessName = businessName,
            deviceStatus = deviceStatus
        )
    }

    fun getAccessToken(): String? = prefs.getString(KEY_ACCESS_TOKEN, null)
    fun getRefreshToken(): String? = prefs.getString(KEY_REFRESH_TOKEN, null)

    fun getLastSeq(): Long = prefs.getLong(KEY_LAST_SEQ, 0L)
    fun saveLastSeq(seq: Long) {
        if (seq > getLastSeq()) {
            prefs.edit().putLong(KEY_LAST_SEQ, seq).apply()
        }
    }

    /** En debug permite cambiar la URL (ej. IP LAN para celular físico). */
    fun getEffectiveBaseUrl(): String {
        if (BuildConfig.DEBUG) {
            val custom = prefs.getString(KEY_CUSTOM_URL, null)?.trim()
            if (!custom.isNullOrBlank()) {
                return if (custom.endsWith("/")) custom else "$custom/"
            }
        }
        return BuildConfig.API_BASE_URL
    }

    fun saveCustomBaseUrl(url: String) {
        if (!BuildConfig.DEBUG) return
        val clean = url.trim()
        prefs.edit().putString(KEY_CUSTOM_URL, clean.ifBlank { null }).apply()
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_USER_ID)
            .remove(KEY_USERNAME)
            .remove(KEY_DISPLAY_NAME)
            .remove(KEY_ROLE)
            .remove(KEY_BUSINESS_ID)
            .remove(KEY_BUSINESS_NAME)
            .remove(KEY_DEVICE_STATUS)
            .remove(KEY_LAST_SEQ)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "avisapago_secure_prefs"
        private const val KEY_INSTALLATION_ID = "installation_id"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USERNAME = "username"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_ROLE = "role"
        private const val KEY_BUSINESS_ID = "business_id"
        private const val KEY_BUSINESS_NAME = "business_name"
        private const val KEY_DEVICE_STATUS = "device_status"
        private const val KEY_LAST_SEQ = "last_seq"
        private const val KEY_CUSTOM_URL = "custom_base_url"
    }
}
