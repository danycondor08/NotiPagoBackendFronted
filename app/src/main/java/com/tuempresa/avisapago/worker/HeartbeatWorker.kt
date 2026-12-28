package com.tuempresa.avisapago.worker

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.text.TextUtils
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.tuempresa.avisapago.AvisaPagoApp
import com.tuempresa.avisapago.data.repository.ApiResult
import java.util.concurrent.TimeUnit

/**
 * Señal periódica de vida del celular del dueño cada 15 min (RF6).
 */
class HeartbeatWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = AvisaPagoApp.instance.repository
        val session = repo.sessionStore.getSession() ?: return Result.success()
        if (session.role != "OWNER") return Result.success()

        val enabled = isNotificationListenerEnabled(applicationContext)
        return when (repo.sendHeartbeat(enabled)) {
            is ApiResult.Ok -> Result.success()
            is ApiResult.Err -> Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "owner_heartbeat_periodic"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = PeriodicWorkRequestBuilder<HeartbeatWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context.applicationContext)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK_NAME)
        }

        fun isNotificationListenerEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            )
            if (TextUtils.isEmpty(flat)) return false
            return flat.split(":").any {
                ComponentName.unflattenFromString(it)?.packageName == context.packageName
            }
        }
    }
}
