package com.tuempresa.avisapago.ui.cashier

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuempresa.avisapago.AvisaPagoApp
import com.tuempresa.avisapago.data.repository.ApiResult
import com.tuempresa.avisapago.ui.common.TimeFormatter
import com.tuempresa.avisapago.ui.theme.*
import kotlinx.coroutines.delay

data class CashierPaymentUi(
    val id: String,
    val seq: Long,
    val payerName: String,
    val amountFormatted: String,
    val timeText: String,
    val source: String = "Yape",
    val isDelayed: Boolean = false
)

@Composable
fun CashierLiveScreen(
    modifier: Modifier = Modifier,
    businessName: String = "Mostrador",
    onNewPaymentAlert: (CashierPaymentUi) -> Unit = {},
    onDeviceRevoked: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    val repo = AvisaPagoApp.instance.repository
    var alertsMuted by remember { mutableStateOf(false) }

    var isOwnerOnline by remember { mutableStateOf(true) }
    var lastSignalText by remember { mutableStateOf("--:--") }
    var totalTodayFormatted by remember { mutableStateOf("S/ 0.00") }
    var totalCount by remember { mutableIntStateOf(0) }
    var payments by remember { mutableStateOf<List<CashierPaymentUi>>(emptyList()) }
    var highestSeenSeq by remember { mutableLongStateOf(-1L) }
    var errorBanner by remember { mutableStateOf<String?>(null) }

    fun playBeep() {
        if (alertsMuted) return
        runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 100)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
        }
    }

    // Sincronización en tiempo real cada 4 s (respaldo local mientras se conecta FCM)
    LaunchedEffect(Unit) {
        while (true) {
            when (val statusRes = repo.getStatus()) {
                is ApiResult.Ok -> {
                    isOwnerOnline = statusRes.data.ownerOnline
                    lastSignalText = TimeFormatter.formatIsoTime(statusRes.data.lastSeenAt)
                }
                is ApiResult.Err -> {
                    if (statusRes.code == "DEVICE_REVOKED" || statusRes.code == "DEVICE_NOT_AUTHORIZED") {
                        onDeviceRevoked()
                        break
                    }
                }
            }

            when (val payRes = repo.listTodayPayments(after = 0)) {
                is ApiResult.Ok -> {
                    errorBanner = null
                    val body = payRes.data
                    totalTodayFormatted = body.summary?.totalText ?: "S/ 0.00"
                    totalCount = body.summary?.count ?: body.items.size
                    val mapped = body.items.reversed().map { p ->
                        CashierPaymentUi(
                            id = p.id,
                            seq = p.seq,
                            payerName = p.payerName,
                            amountFormatted = p.amountText,
                            timeText = TimeFormatter.formatIsoTime(p.capturedAt),
                            source = p.source,
                            isDelayed = p.isLate
                        )
                    }
                    // Confirmar recepción de cualquier pago nuevo que no tenga deliveredAt
                    body.items.filter { it.deliveredAt == null }.forEach { p ->
                        repo.markDelivered(p.id)
                    }

                    val newest = mapped.firstOrNull()
                    if (newest != null) {
                        if (highestSeenSeq >= 0 && newest.seq > highestSeenSeq) {
                            playBeep()
                            onNewPaymentAlert(newest)
                        }
                        highestSeenSeq = maxOf(highestSeenSeq, newest.seq)
                    } else if (highestSeenSeq < 0) {
                        highestSeenSeq = 0L
                    }
                    payments = mapped
                }
                is ApiResult.Err -> {
                    if (payRes.code == "DEVICE_REVOKED" || payRes.code == "DEVICE_NOT_AUTHORIZED") {
                        onDeviceRevoked()
                        break
                    }
                    errorBanner = payRes.message
                }
            }
            delay(4000)
        }
    }

    val latestPayment = payments.firstOrNull()
    val previousPayments = if (payments.size > 1) payments.drop(1) else emptyList()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AvisaBackground,
        topBar = {
            Surface(color = AvisaPrimary) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = businessName.ifBlank { "AvisaPago" },
                                color = AvisaOnPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Cajero · Mostrador",
                                color = AvisaOnPrimaryContainer,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(
                                onClick = { alertsMuted = !alertsMuted },
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(AvisaPrimaryContainer)
                            ) {
                                Icon(
                                    imageVector = if (alertsMuted) Icons.Default.NotificationsOff else Icons.Default.VolumeUp,
                                    contentDescription = "Sonido",
                                    tint = AvisaOnPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(AvisaPrimaryContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Ajustes",
                                    tint = AvisaOnPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    if (isOwnerOnline) {
                        Surface(color = AvisaConfirmed, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Wifi, null, tint = AvisaOnPrimary, modifier = Modifier.size(16.dp))
                                    Text("Conectado con el dueño", color = AvisaOnPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Text("En vivo", color = AvisaOnPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Surface(color = AvisaError, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.WifiOff, null, tint = AvisaOnPrimary, modifier = Modifier.size(20.dp))
                                Column {
                                    Text(
                                        text = "El celular del dueño está sin conexión.",
                                        color = AvisaOnPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Verifica los pagos por otro medio. Última señal: $lastSignalText",
                                        color = AvisaOnPrimary.copy(alpha = 0.9f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = AvisaSurfaceLowest,
                border = BorderStroke(1.dp, AvisaOutlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            playBeep()
                            onNewPaymentAlert(
                                latestPayment ?: CashierPaymentUi(
                                    id = "demo",
                                    seq = 0,
                                    payerName = "Cliente de prueba",
                                    amountFormatted = "S/ 25.00",
                                    timeText = "Ahora"
                                )
                            )
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = AvisaPrimary, contentColor = AvisaOnPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.VolumeUp, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Probar sonido de alerta", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { alertsMuted = !alertsMuted },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, AvisaOutlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Icon(Icons.Default.NotificationsOff, null, tint = AvisaOnSurface, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (alertsMuted) "Activar alertas" else "Silenciar alertas",
                            color = AvisaOnSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (errorBanner != null) {
                item {
                    Surface(
                        color = AvisaErrorContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AvisaError.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorBanner.orEmpty(),
                            color = AvisaError,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            item {
                Surface(
                    color = AvisaSurfaceLowest,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AvisaOutlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Total del día", color = AvisaOnSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("$totalCount pagos recibidos", color = AvisaOnSurfaceVariant, fontSize = 12.sp)
                        }
                        Text(totalTodayFormatted, color = AvisaOnSurface, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            if (latestPayment == null) {
                item {
                    Surface(
                        color = AvisaSurfaceLowest,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, AvisaOutlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Esperando pagos de hoy... Aparecerán aquí automáticamente apenas lleguen al celular del dueño.",
                            color = AvisaOnSurfaceVariant,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                item {
                    val cardBg = if (latestPayment.isDelayed) AvisaDelayedContainer else AvisaConfirmedContainer
                    val cardBorder = if (latestPayment.isDelayed) AvisaDelayed else AvisaConfirmed
                    val cardText = if (latestPayment.isDelayed) AvisaDelayed else AvisaOnConfirmedContainer

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Último pago recibido", color = AvisaOnSurface, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("Alerta automática", color = AvisaOnSurfaceVariant, fontSize = 12.sp)
                        }

                        Surface(
                            color = cardBg,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.5.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (latestPayment.isDelayed) Icons.Default.Schedule else Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = cardText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = if (latestPayment.isDelayed) "PAGO ATRASADO" else "PAGO CONFIRMADO",
                                        color = cardText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Text(latestPayment.amountFormatted, color = AvisaOnSurface, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)
                                Text(latestPayment.payerName, color = AvisaOnSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(latestPayment.source, color = AvisaOnSurfaceVariant, fontSize = 12.sp)
                                    Text(latestPayment.timeText, color = AvisaOnSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            if (previousPayments.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pagos anteriores de hoy", color = AvisaOnSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(AvisaPrimary)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("${previousPayments.size}", color = AvisaOnPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                items(previousPayments, key = { it.id }) { payment ->
                    Surface(
                        color = AvisaSurfaceLowest,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AvisaOutlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (payment.isDelayed) AvisaDelayedContainer else AvisaConfirmedContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (payment.isDelayed) Icons.Default.Schedule else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (payment.isDelayed) AvisaDelayed else AvisaConfirmed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = payment.payerName,
                                    color = AvisaOnSurface,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${payment.timeText} · ${payment.source}" + if (payment.isDelayed) " · Atrasado" else "",
                                    color = AvisaOnSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            }
                            Text(payment.amountFormatted, color = AvisaOnSurface, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }
    }
}
