package com.tuempresa.avisapago.ui.common

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Reproductor seguro de sonido y vibración para alertas en mostrador.
 * - Usa `RingtoneManager` (sin fugas de AudioTrack nativo) con respaldo de
 *   `ToneGenerator` liberado automáticamente tras reproducir.
 * - Respeta las preferencias persistidas de sonido y vibración.
 */
class AlertSoundPlayer(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    fun playPaymentAlert(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (soundEnabled) playNotificationTone()
        if (vibrationEnabled) triggerVibration()
    }

    private fun playNotificationTone() {
        val playedRingtone = runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val ringtone = uri?.let { RingtoneManager.getRingtone(appContext, it) }
            if (ringtone != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    ringtone.audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                }
                ringtone.play()
                true
            } else {
                false
            }
        }.getOrDefault(false)

        if (!playedRingtone) {
            runCatching {
                val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
                tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
                mainHandler.postDelayed({ runCatching { tg.release() } }, 500)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun triggerVibration() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return
            val pattern = longArrayOf(0, 180, 100, 220)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                vibrator.vibrate(pattern, -1)
            }
        }
    }
}
