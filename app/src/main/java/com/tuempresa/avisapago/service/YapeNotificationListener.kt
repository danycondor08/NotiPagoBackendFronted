package com.tuempresa.avisapago.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.tuempresa.avisapago.domain.parser.YapeParser
import com.tuempresa.avisapago.util.VoiceAlertHelper

class YapeNotificationListener : NotificationListenerService() {

    private lateinit var voiceAlert: VoiceAlertHelper

    override fun onCreate() {
        super.onCreate()
        voiceAlert = VoiceAlertHelper(this)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        // 1. Filtrar estrictamente por el paquete oficial de Yape
        if (sbn.packageName != YapeParser.YAPE_PACKAGE_NAME) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val channelId = sbn.notification.channelId.orEmpty()

        // Log con channelId incluido para identificar canales de pago vs promociones
        Log.d(
            "AvisaPago",
            "Notificación Yape recibida -> channelId: $channelId | title: $title | text: $text"
        )

        // 2. Parsear el pago (YapeParser ya valida si es pago real con/sin comentario vs promoción)
        val payment = YapeParser.parse(
            notificationKey = sbn.key,
            title = title,
            text = text,
            postTimeMillis = sbn.postTime
        )

        if (payment != null) {
            val amountSoles = payment.amountCents / 100.0
            Log.d(
                "AvisaPago",
                "PAGO DETECTADO: ${payment.payerName} | S/ $amountSoles | id=${payment.clientId}"
            )

            // 3. Anunciar el pago por voz con pronunciación natural para Perú
            val soles = payment.amountCents / 100L
            val cents = payment.amountCents % 100L

            val spokenAmount = when {
                soles == 1L && cents == 0L -> "1 sol"
                soles == 1L && cents > 0L -> "1 sol con $cents céntimos"
                soles == 0L && cents > 0L -> "$cents céntimos"
                cents == 0L -> "$soles soles"
                else -> "$soles soles con $cents céntimos"
            }

            voiceAlert.speak("Yape de ${payment.payerName} por $spokenAmount")

            // TODO: Guardar en Room y enviar a tu backend (POST /payments)
        } else {
            Log.w("AvisaPago", "Descartada o no parseada: $title - $text")
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        voiceAlert.release()
    }
}