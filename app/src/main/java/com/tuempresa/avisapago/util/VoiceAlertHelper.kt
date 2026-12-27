package com.tuempresa.avisapago.util

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale
import java.util.UUID

class VoiceAlertHelper(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady = false
    private val pendingQueue = ArrayDeque<String>()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("es", "PE"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale("es", "ES"))
            }
            tts?.setSpeechRate(1.0f)
            isReady = true
            Log.d("AvisaPago", "TTS listo para hablar")

            // Si llegaron pagos mientras TTS iniciaba, los anunciamos en orden
            while (pendingQueue.isNotEmpty()) {
                val msg = pendingQueue.removeFirst()
                enqueueSpeech(msg)
            }
        } else {
            Log.e("AvisaPago", "Error al iniciar TTS: $status")
        }
    }

    fun speak(message: String) {
        if (isReady) {
            enqueueSpeech(message)
        } else {
            Log.w("AvisaPago", "TTS aún no estaba listo, encolando: $message")
            pendingQueue.addLast(message)
        }
    }

    private fun enqueueSpeech(message: String) {
        // QUEUE_ADD evita que un pago nuevo corte al anterior
        // UUID único evita conflictos entre alertas consecutivas
        val utteranceId = "yape_alert_${UUID.randomUUID()}"
        tts?.speak(message, TextToSpeech.QUEUE_ADD, null, utteranceId)
    }

    fun release() {
        pendingQueue.clear()
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}