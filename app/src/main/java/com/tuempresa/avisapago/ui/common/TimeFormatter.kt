package com.tuempresa.avisapago.ui.common

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object TimeFormatter {
    private val isoParsers = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'"
    )

    fun formatIsoTime(iso: String?): String {
        if (iso.isNullOrBlank()) return "--:--"
        val date = parseIso(iso) ?: return iso
        return formatMillis(date.time)
    }

    fun formatMillis(millis: Long): String {
        val out = SimpleDateFormat("hh:mm a", Locale("es", "PE"))
        out.timeZone = TimeZone.getDefault()
        return out.format(Date(millis))
    }

    private fun parseIso(iso: String): Date? {
        for (pattern in isoParsers) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                return sdf.parse(iso)
            } catch (_: Exception) {
                // prueba siguiente formato
            }
        }
        return null
    }
}
