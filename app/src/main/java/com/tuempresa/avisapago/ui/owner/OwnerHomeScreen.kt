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
import androidx.compose.material.icons.filled.NotificationsActive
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
    val payerName: String,
    val amountFormatted: String,
    val timeText: String,
    val source: String = "Billetera digital",
    val isDelivered: Boolean
)

@Composable
fun OwnerHomeScreen(
    modifier: Modifier = Modifier,
    totalTodayFormatted: String = "S/ 486.50",
    paymentCount: Int = 18,
    pendingReviewCount: Int = 2,
    isCashierOnline: Boolean = true,
    recentPayments: List<OwnerPaymentItemUi> = listOf(
        OwnerPaymentItemUi("1", "María Elena Quispe", "S/ 48.50", "10:42 a. m.", isDelivered = false),
        OwnerPaymentItemUi("2", "Carlos Mendoza", "S/ 15.00", "10:35 a. m.", isDelivered = true),
        OwnerPaymentItemUi("3", "Lucía Paredes", "S/ 32.00", "10:21 a. m.", isDelivered = true),
        OwnerPaymentItemUi("4", "Jorge Chávez", "S/ 8.50", "10:08 a. m.", isDelivered = true)
    ),
    onOpenSettings: () -> Unit = {},
    onOpenPendingReview: () -> Unit = {}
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
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(AvisaPrimaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = AvisaOnPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "AvisaPago",
                                color = AvisaOnPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Dueño · Panel principal",
                                color = AvisaOnPrimaryContainer,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(AvisaPrimaryContainer)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Ajustes",
                            tint = AvisaOnPrimary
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Card: Activo, capturando pagos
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
                                Icon(
                                    imageVector = Icons.Default.Wifi,
                                    contentDescription = null,
                                    tint = AvisaOnPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "Activo, capturando pagos",
                                    color = AvisaOnConfirmedContainer,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Los avisos de billetera digital se envían al mostrador.",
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
                            Text(
                                text = "Estado del cajero",
                                color = AvisaOnConfirmedContainer,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                color = AvisaSurfaceLowest,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, AvisaConfirmed.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Wifi,
                                        contentDescription = null,
                                        tint = if (isCashierOnline) AvisaConfirmed else AvisaError,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isCashierOnline) "En línea" else "Sin conexión",
                                        color = if (isCashierOnline) AvisaConfirmed else AvisaError,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // KPIs del día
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
                            Text(
                                text = "Total capturado hoy",
                                color = AvisaOnSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = totalTodayFormatted,
                                color = AvisaOnSurface,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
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
                            Text(
                                text = "Cantidad de pagos",
                                color = AvisaOnSurfaceVariant,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "$paymentCount pagos",
                                color = AvisaOnSurface,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Acceso rápido a "Por revisar" si hay avisos no reconocidos
            if (pendingReviewCount > 0) {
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
                                Text(
                                    text = "$pendingReviewCount avisos por revisar",
                                    color = AvisaDelayed,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Toca para revisar los que no se pudieron leer",
                                    color = AvisaOnSurface,
                                    fontSize = 12.sp
                                )
                            }
                            Text(
                                text = "Ver →",
                                color = AvisaDelayed,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Header Últimos pagos
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Últimos pagos",
                        color = AvisaOnSurface,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Hoy",
                        color = AvisaOnSurfaceVariant,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Lista de últimos pagos
            items(recentPayments, key = { it.id }) { payment ->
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
                            Text(
                                text = "${payment.timeText} · ${payment.source}",
                                color = AvisaOnSurfaceVariant,
                                fontSize = 12.sp
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = payment.amountFormatted,
                                color = AvisaOnSurface,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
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