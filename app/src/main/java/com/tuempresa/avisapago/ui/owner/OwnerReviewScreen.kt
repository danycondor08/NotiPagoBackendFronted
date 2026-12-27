package com.tuempresa.avisapago.ui.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuempresa.avisapago.ui.theme.*

data class UnrecognizedNoticeUi(
    val id: String,
    val timeText: String,
    val originalText: String
)

@Composable
fun OwnerReviewScreen(
    modifier: Modifier = Modifier,
    initialNotices: List<UnrecognizedNoticeUi> = listOf(
        UnrecognizedNoticeUi(
            id = "1",
            timeText = "10:39 a. m.",
            originalText = "\"Recibiste una transferencia de ***452 por S/ 25.00. Operación 009182.\""
        ),
        UnrecognizedNoticeUi(
            id = "2",
            timeText = "09:47 a. m.",
            originalText = "\"Nuevo movimiento en tu billetera digital. Abre la app para ver el detalle.\""
        )
    ),
    onBack: () -> Unit = {}
) {
    var pendingNotices by remember { mutableStateOf(initialNotices) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AvisaBackground,
        topBar = {
            Surface(color = AvisaPrimary) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver",
                                tint = AvisaOnPrimary
                            )
                        }
                        Column {
                            Text(
                                text = "Por revisar",
                                color = AvisaOnPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Dueño · Avisos no reconocidos",
                                color = AvisaOnPrimaryContainer,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(AvisaPrimaryContainer)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${pendingNotices.size} pendientes",
                            color = AvisaOnPrimary,
                            fontSize = 12.sp,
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
            // Banner informativo ámbar
            item {
                Surface(
                    color = AvisaDelayedContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AvisaDelayed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.HelpOutline,
                            contentDescription = null,
                            tint = AvisaDelayed,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Estos avisos llegaron a tu teléfono, pero la app no pudo interpretar el monto o el cliente. Revísalos manualmente.",
                            color = AvisaOnSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (pendingNotices.isEmpty()) {
                item {
                    Surface(
                        color = AvisaConfirmedContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AvisaConfirmed),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = AvisaConfirmed,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "¡Todo revisado!",
                                color = AvisaOnConfirmedContainer,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "No quedan avisos pendientes por revisar.",
                                color = AvisaOnConfirmedContainer,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
                items(pendingNotices, key = { it.id }) { notice ->
                    Surface(
                        color = AvisaSurfaceLowest,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AvisaOutlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(AvisaDelayedContainer)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = AvisaDelayed,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Por revisar",
                                        color = AvisaDelayed,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = notice.timeText,
                                    color = AvisaOnSurfaceVariant,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            Surface(
                                color = AvisaSurfaceLow,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Texto original del aviso",
                                        color = AvisaOnSurfaceVariant,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = notice.originalText,
                                        color = AvisaOnSurface,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    pendingNotices = pendingNotices.filterNot { it.id == notice.id }
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AvisaPrimary,
                                    contentColor = AvisaOnPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Marcar como revisado",
                                    fontSize = 14.sp,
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