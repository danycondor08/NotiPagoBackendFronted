package com.tuempresa.avisapago.domain.parser

import java.security.MessageDigest

data class ParsedYapePayment(
    val clientId: String,
    val payerName: String,
    val amountCents: Long,
    val rawText: String,
    val capturedAtMillis: Long
)

object YapeParser {

    // Paquete oficial de Yape en Android
    const val YAPE_PACKAGE_NAME = "com.bcp.innovacxion.yapeapp"

    // Patrones comunes de notificaciones de pago recibido en Yape
    // Ejemplo: "Juan Pérez te envió un pago por S/ 25.00" o "Yape! Maria te envió S/ 10.50"
    private val patterns = listOf(
        Regex("""^(.+?)\s+te\s+envi[oó]\s+(?:un\s+pago\s+por\s+)?S/\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
        Regex("""Yape!\s+(.+?)\s+te\s+envi[oó]\s+S/\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)
    )

    fun parse(
        notificationKey: String,
        title: String,
        text: String,
        postTimeMillis: Long
    ): ParsedYapePayment? {
        val fullText = "$title $text".trim()
        if (fullText.isBlank()) return null

        for (regex in patterns) {
            val match = regex.find(text) ?: regex.find(fullText)
            if (match != null) {
                val payerName = match.groupValues[1].trim()
                val amountStr = match.groupValues[2].replace(",", "")
                val amountCents = toCents(amountStr) ?: return null

                return ParsedYapePayment(
                    clientId = generateClientId(notificationKey, postTimeMillis, fullText),
                    payerName = payerName,
                    amountCents = amountCents,
                    rawText = fullText,
                    capturedAtMillis = postTimeMillis
                )
            }
        }
        return null
    }

    private fun toCents(amountStr: String): Long? {
        val value = amountStr.toBigDecimalOrNull() ?: return null
        return value.multiply(100.toBigDecimal()).longValueExact()
    }

    private fun generateClientId(key: String, postTime: Long, rawText: String): String {
        val input = "$key|$postTime|$rawText"
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }.take(32)
    }
}