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

        // 2. Ignorar notificaciones persistentes o resúmenes de grupo ("2 notificaciones nuevas")
        if (sbn.isOngoing) return
        if ((sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val app = AvisaPagoApp.instance
        val session = app.sessionStore.getSession()
        if (session == null || session.role != "OWNER") return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        // EXTRA_BIG_TEXT evita que Android recorte textos largos con "..."
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val text = if (!bigText.isNullOrBlank()) {
            bigText
        } else {
            extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        }
        val fullText = "$title $text".trim()
        if (fullText.isBlank()) return

        // 3. Parsear el pago (nombre, monto en céntimos y client_id único)
        val payment = YapeParser.parse(
            notificationKey = sbn.key,
            title = title,
            text = text,
            postTimeMillis = sbn.postTime
        )

        serviceScope.launch {
            if (payment != null) {
                Log.d("AvisaPago", "PAGO DETECTADO: id=${payment.clientId} cents=${payment.amountCents}")
                // 4. Guardar en cola SQLite en IO (cero pérdidas si no hay internet - RF5)
                app.localStore.enqueuePayment(payment)
                // 5. Envío inmediato (con Mutex) + WorkManager como respaldo si falla
                val flushed = app.repository.flushPendingPayments()
                if (!flushed) {
                    SyncPaymentsWorker.enqueue(applicationContext)
                }
            } else {
                Log.w("AvisaPago", "Notificación Yape no reconocida -> enviada a 'Por revisar'")
                app.localStore.addUnrecognizedNotice(fullText, sbn.postTime)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
