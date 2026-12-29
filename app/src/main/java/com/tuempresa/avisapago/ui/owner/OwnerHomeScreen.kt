package com.tuempresa.avisapago.ui.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuempresa.avisapago.ui.theme.*

data class OwnerPaymentItemUi(
    val id: String,
    val seq: Long,
    val payerName: String,
    val amountFormatted: String,
    val timeText: String,
    val source: String = "Yape",
    val isDelivered: Boolean
)

@Composable
fun OwnerHomeScreen(
    state: OwnerDashboardUiState,
    offlineQueueCount: Int,
    unrecognizedCount: Int,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPendingReview: () -> Unit,
    onOpenTeamDevices: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AvisaBackground,
        topBar = {
            Surface(color = AvisaPrimary) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(AvisaPrimaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.NotificationsActive, null, tint = AvisaOnPrimary, modifier = Modifier.size(22.dp))
                        }
                        Column {
                            Text(
                                text = state.businessName.ifBlank { "AvisaPago" },
                                color = AvisaOnPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("Dueño · Panel principal", color = AvisaOnPrimaryContainer, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(AvisaPrimaryContainer)
                        ) {
                            Icon(Icons.Default.Refresh, "Actualizar", tint = AvisaOnPrimary)
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(AvisaPrimaryContainer)
                        ) {
                            Icon(Icons.Default.Settings, "Ajustes", tint = AvisaOnPrimary)
                        }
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (state.errorBanner != null) {
                item {
                    Surface(
                        color = AvisaErrorContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AvisaError.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = state.errorBanner,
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
                    color = AvisaConfirmedContainer,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, AvisaConfirmed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(AvisaConfirmed),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Wifi, null, tint = AvisaOnPrimary, modifier = Modifier.size(22.dp))
                            }
                            Column {
                                Text("Activo, capturando pagos", color = AvisaOnConfirmedContainer, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                                Text(
                                    text = if (offlineQueueCount > 0) {
                                        "$offlineQueueCount pago(s) en cola esperando internet"
                                    } else {
                                        "Los avisos de Yape se envían al mostrador."
                                    },
                                    color = AvisaOnConfirmedContainer,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        HorizontalDivider(color = AvisaConfirmed.copy(alpha = 0.2f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Móviles de cajero aprobados", color = AvisaOnConfirmedContainer, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Surface(
                                color = AvisaSurfaceLowest,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, AvisaConfirmed.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "${state.approvedCashiersDevices} activos",
                                    color = AvisaConfirmed,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    onClick = onOpenTeamDevices,
                    color = if (state.pendingDevicesCount > 0) AvisaDelayedContainer else AvisaSurfaceLowest,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (state.pendingDevicesCount > 0) AvisaDelayed else AvisaOutlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.Group,
                                null,
                                tint = if (state.pendingDevicesCount > 0) AvisaDelayed else AvisaPrimary
                            )
                            Column {
                                Text(
                                    text = if (state.pendingDevicesCount > 0) {
                                        "${state.pendingDevicesCount} móvil(es) esperando aprobación"
                                    } else {
                                        "Cajeros y Móviles"
                                    },
                                    color = if (state.pendingDevicesCount > 0) AvisaDelayed else AvisaOnSurface,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Crea credenciales de cajero y aprueba o revoca celulares",
                                    color = AvisaOnSurfaceVariant,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Text(
                            text = "Gestionar →",
                            color = if (state.pendingDevicesCount > 0) AvisaDelayed else AvisaPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = AvisaSurfaceLowest,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AvisaOutlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Total capturado hoy", color = AvisaOnSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text(state.totalTodayFormatted, color = AvisaOnSurface, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    Surface(
                        color = AvisaSurfaceLowest,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AvisaOutlineVariant),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Cantidad de pagos", color = AvisaOnSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text("${state.paymentCount} pagos", color = AvisaOnSurface, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            if (unrecognizedCount > 0) {
                item {
                    Surface(
                        onClick = onOpenPendingReview,
                        color = AvisaDelayedContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AvisaDelayed.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("$unrecognizedCount avisos por revisar", color = AvisaDelayed, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Toca para revisar los que no se pudieron leer", color = AvisaOnSurface, fontSize = 12.sp)
                            }
                            Text("Ver →", color = AvisaDelayed, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Últimos pagos", color = AvisaOnSurface, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Hoy", color = AvisaOnSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (state.recentPayments.isEmpty()) {
                item {
                    Surface(
                        color = AvisaSurfaceLowest,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AvisaOutlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Todavía no llegan pagos hoy. Cuando recibas un Yape aparecerá aquí al instante.",
                            color = AvisaOnSurfaceVariant,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(state.recentPayments, key = { it.id }) { payment ->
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
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = payment.payerName,
                                    color = AvisaOnSurface,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text("${payment.timeText} · ${payment.source}", color = AvisaOnSurfaceVariant, fontSize = 12.sp)
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(payment.amountFormatted, color = AvisaOnSurface, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(
                                            if (payment.isDelivered) AvisaConfirmedContainer
                                            else AvisaDelayedContainer
                                        )
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (payment.isDelivered) Icons.Default.CheckCircle else Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = if (payment.isDelivered) AvisaOnConfirmedContainer else AvisaDelayed,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = if (payment.isDelivered) "Entregado al cajero" else "Pendiente",
                                        color = if (payment.isDelivered) AvisaOnConfirmedContainer else AvisaDelayed,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
