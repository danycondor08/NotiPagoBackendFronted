package com.tuempresa.avisapago.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.tuempresa.avisapago.AvisaPagoApp
import com.tuempresa.avisapago.domain.parser.YapeParser
import com.tuempresa.avisapago.worker.SyncPaymentsWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class YapeNotificationListener : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        // 1. Filtrar estrictamente por el paquete oficial de Yape
        if (sbn.packageName != YapeParser.YAPE_PACKAGE_NAME) return

        val app = AvisaPagoApp.instance
        val session = app.sessionStore.getSession()
        if (session == null || session.role != "OWNER") return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val fullText = "$title $text".trim()
        if (fullText.isBlank()) return

        // 2. Parsear el pago (nombre, monto en céntimos y client_id único)
        val payment = YapeParser.parse(
            notificationKey = sbn.key,
            title = title,
            text = text,
            postTimeMillis = sbn.postTime
        )

        if (payment != null) {
            Log.d("AvisaPago", "PAGO DETECTADO: id=${payment.clientId} cents=${payment.amountCents}")
            // 3. Guardar en cola SQLite (cero pérdidas si no hay internet - RF5)
            app.localStore.enqueuePayment(payment)
            // 4. Intentar envío inmediato y dejar WorkManager como respaldo si falla
            serviceScope.launch {
                val flushed = app.repository.flushPendingPayments()
                if (!flushed) {
                    SyncPaymentsWorker.enqueue(applicationContext)
                }
            }
        } else {
            Log.w("AvisaPago", "Notificación Yape no reconocida -> enviada a 'Por revisar'")
            app.localStore.addUnrecognizedNotice(fullText, sbn.postTime)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
