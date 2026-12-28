package com.tuempresa.avisapago

import com.tuempresa.avisapago.domain.parser.YapeParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class YapeParserTest {

    @Test
    fun parseaNotificacionClasicaYape() {
        val parsed = YapeParser.parse(
            notificationKey = "0|com.bcp.innovacxion.yapeapp|1|null|100",
            title = "Yape!",
            text = "Juan Pérez te envió un pago por S/ 25.50",
            postTimeMillis = 1798344960000L
        )
        assertNotNull(parsed)
        assertEquals("Juan Pérez", parsed!!.payerName)
        assertEquals(2550L, parsed.amountCents)
        assertEquals(32, parsed.clientId.length)
    }

    @Test
    fun dosPagosIgualesConDistintaHoraGeneranDistintoClientId() {
        val p1 = YapeParser.parse("k1", "Yape!", "María te envió S/ 10.00", 1000L)!!
        val p2 = YapeParser.parse("k2", "Yape!", "María te envió S/ 10.00", 2000L)!!
        assertNotEquals(p1.clientId, p2.clientId)
    }

    @Test
    fun ignoraNotificacionPromocional() {
        val parsed = YapeParser.parse("k3", "Yape!", "Aprovecha 20% de descuento hoy", 3000L)
        assertNull(parsed)
    }
}
