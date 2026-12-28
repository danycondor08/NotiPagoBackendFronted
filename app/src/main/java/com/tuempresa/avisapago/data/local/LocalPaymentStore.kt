package com.tuempresa.avisapago.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.tuempresa.avisapago.domain.parser.ParsedYapePayment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PendingPaymentRecord(
    val clientId: String,
    val payerName: String,
    val amountCents: Long,
    val rawText: String,
    val capturedAtMillis: Long,
    val attempts: Int
)

data class UnrecognizedNoticeRecord(
    val id: Long,
    val rawText: String,
    val capturedAtMillis: Long
)

/**
 * Cola persistente en SQLite (sobrevive a reinicios y falta de internet - RF5):
 *  - `pending_payments`: pagos capturados esperando envío exitoso al backend.
 *  - `unrecognized_notices`: notificaciones de Yape que el parser no reconoció ("Por revisar").
 */
class LocalPaymentStore(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    private val _pendingCount = MutableStateFlow(0)
    val pendingCount: StateFlow<Int> = _pendingCount.asStateFlow()

    private val _unrecognized = MutableStateFlow<List<UnrecognizedNoticeRecord>>(emptyList())
    val unrecognized: StateFlow<List<UnrecognizedNoticeRecord>> = _unrecognized.asStateFlow()

    init {
        refreshFlows()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE pending_payments (
                client_id TEXT PRIMARY KEY,
                payer_name TEXT NOT NULL,
                amount_cents INTEGER NOT NULL,
                raw_text TEXT NOT NULL,
                captured_at_ms INTEGER NOT NULL,
                attempts INTEGER NOT NULL DEFAULT 0,
                synced INTEGER NOT NULL DEFAULT 0,
                created_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE unrecognized_notices (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                raw_text TEXT NOT NULL,
                captured_at_ms INTEGER NOT NULL,
                reviewed INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun enqueuePayment(payment: ParsedYapePayment) {
        val values = ContentValues().apply {
            put("client_id", payment.clientId)
            put("payer_name", payment.payerName)
            put("amount_cents", payment.amountCents)
            put("raw_text", payment.rawText)
            put("captured_at_ms", payment.capturedAtMillis)
            put("attempts", 0)
            put("synced", 0)
            put("created_at_ms", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict(
            "pending_payments",
            null,
            values,
            SQLiteDatabase.CONFLICT_IGNORE
        )
        refreshFlows()
    }

    fun getPendingPayments(): List<PendingPaymentRecord> {
        val list = mutableListOf<PendingPaymentRecord>()
        readableDatabase.rawQuery(
            "SELECT client_id, payer_name, amount_cents, raw_text, captured_at_ms, attempts " +
                "FROM pending_payments WHERE synced = 0 ORDER BY captured_at_ms ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    PendingPaymentRecord(
                        clientId = c.getString(0),
                        payerName = c.getString(1),
                        amountCents = c.getLong(2),
                        rawText = c.getString(3),
                        capturedAtMillis = c.getLong(4),
                        attempts = c.getInt(5)
                    )
                )
            }
        }
        return list
    }

    fun markPaymentSynced(clientId: String) {
        val values = ContentValues().apply { put("synced", 1) }
        writableDatabase.update("pending_payments", values, "client_id = ?", arrayOf(clientId))
        refreshFlows()
    }

    fun incrementPaymentAttempt(clientId: String) {
        writableDatabase.execSQL(
            "UPDATE pending_payments SET attempts = attempts + 1 WHERE client_id = ?",
            arrayOf(clientId)
        )
    }

    fun addUnrecognizedNotice(rawText: String, capturedAtMillis: Long) {
        val values = ContentValues().apply {
            put("raw_text", rawText.take(500))
            put("captured_at_ms", capturedAtMillis)
            put("reviewed", 0)
        }
        writableDatabase.insert("unrecognized_notices", null, values)
        refreshFlows()
    }

    fun markNoticeReviewed(id: Long) {
        val values = ContentValues().apply { put("reviewed", 1) }
        writableDatabase.update("unrecognized_notices", values, "id = ?", arrayOf(id.toString()))
        refreshFlows()
    }

    fun refreshFlows() {
        var count = 0
        readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM pending_payments WHERE synced = 0",
            null
        ).use { c ->
            if (c.moveToFirst()) count = c.getInt(0)
        }
        _pendingCount.value = count

        val notices = mutableListOf<UnrecognizedNoticeRecord>()
        readableDatabase.rawQuery(
            "SELECT id, raw_text, captured_at_ms FROM unrecognized_notices " +
                "WHERE reviewed = 0 ORDER BY captured_at_ms DESC LIMIT 50",
            null
        ).use { c ->
            while (c.moveToNext()) {
                notices.add(
                    UnrecognizedNoticeRecord(
                        id = c.getLong(0),
                        rawText = c.getString(1),
                        capturedAtMillis = c.getLong(2)
                    )
                )
            }
        }
        _unrecognized.value = notices
    }

    companion object {
        private const val DB_NAME = "avisapago_local.db"
        private const val DB_VERSION = 1
    }
}
