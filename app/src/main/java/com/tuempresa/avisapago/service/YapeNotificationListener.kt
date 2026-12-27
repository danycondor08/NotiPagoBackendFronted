package com.tuempresa.avisapago.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.tuempresa.avisapago.domain.parser.YapeParser

class YapeNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        // 1. Filtrar estrictamente por el paquete oficial de Yape
        if (sbn.packageName != YapeParser.YAPE_PACKAGE_NAME) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()

        Log.d("AvisaPago", "Notificación Yape recibida -> title: $title | text: $text")

        // 2. Parsear el pago (nombre, monto en céntimos y client_id único)
        val payment = YapeParser.parse(
            notificationKey = sbn.key,
            title = title,
            text = text,
            postTimeMillis = sbn.postTime
        )

        if (payment != null) {
            Log.d(
                "AvisaPago",
                "PAGO DETECTADO: ${payment.payerName} | S/ ${payment.amountCents / 100.0} | id=${payment.clientId}"
            )
            // TODO: Guardar en Room y enviar a tu backend (POST /payments)
        } else {
            Log.w("AvisaPago", "No se pudo parsear (mandar a 'Por revisar'): $title - $text")
        }
    }
}