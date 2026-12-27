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

    // Palabras típicas de promociones, campañas o alertas que NO son abonos recibidos
    private val promoBlacklist = listOf(
        "%", "descuento", "promo", "promoción", "promocion", "sorteo", "gana",
        "préstamo", "prestamo", "crédito", "credito", "entradas", "recarga",
        "cuota", "yape tienda", "aprovecha", "cashback", "cupón", "cupon",
        "oferta", "gratis", "participa", "premio", "cine", "concert"
    )

    // Patrones comunes de notificaciones de pago recibido en Yape
    // Ejemplo: "Juan Pérez te envió un pago por S/ 25.00" o "Yape! Maria te envió S/ 10.50"
    private val patterns = listOf(
        Regex(
            """^(.+?)\s+te\s+envi[oó]\s+(?:un\s+pago\s+por\s+)?S/\s*([\d,]+(?:\.\d{1,2})?)""",
            RegexOption.IGNORE_CASE
        ),
        Regex(
            """Yape!\s+(.+?)\s+te\s+envi[oó]\s+S/\s*([\d,]+(?:\.\d{1,2})?)""",
            RegexOption.IGNORE_CASE
        )
    )

    fun isPromotional(title: String, text: String): Boolean {
        val fullText = "$title $text".lowercase()
        return promoBlacklist.any { keyword -> fullText.contains(keyword) }
    }

    fun parse(
        notificationKey: String,
        title: String,
        text: String,
        postTimeMillis: Long
    ): ParsedYapePayment? {
        val fullText = "$title $text".trim()
        if (fullText.isBlank()) return null

        // 1. Primero verificamos si cumple el formato estricto de PAGO RECIBIDO
        for (regex in patterns) {
            val match = regex.find(text) ?: regex.find(fullText)
            if (match != null) {
                // Solo descartamos si el *título* es promocional, no por lo que escriba el cliente en el comentario
                if (isPromotional(title, "")) return null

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

        // 2. Si no coincide con ningún patrón de pago, no se registra ni altera montos
        return null
    }

    private fun toCents(amountStr: String): Long? {
        return try {
            val value = amountStr.toBigDecimalOrNull() ?: return null
            value.multiply(100.toBigDecimal()).longValueExact()
        } catch (e: ArithmeticException) {
            null
        }
    }

    private fun generateClientId(key: String, postTime: Long, rawText: String): String {
        val input = "$key|$postTime|$rawText"
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }.take(32)
    }
}