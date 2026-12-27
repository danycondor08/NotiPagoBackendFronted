package com.tuempresa.avisapago.util

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class VoiceAlertHelper(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isReady = false

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale("es", "PE"))
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale("es", "ES"))
            }
            tts?.setSpeechRate(1.0f)
            isReady = true
            Log.d("AvisaPago", "TTS listo para hablar")
        } else {
            Log.e("AvisaPago", "Error al iniciar TTS: $status")
        }
    }

    fun speak(message: String) {
        if (isReady) {
            tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "yape_alert")
        } else {
            Log.w("AvisaPago", "TTS aún no estaba listo")
        }
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}