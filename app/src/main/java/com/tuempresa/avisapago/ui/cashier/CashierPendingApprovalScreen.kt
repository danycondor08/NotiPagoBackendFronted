package com.tuempresa.avisapago.ui.cashier

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuempresa.avisapago.ui.theme.*

@Composable
fun CashierPendingApprovalScreen(
    state: PendingApprovalUiState,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRevoked = state.status == "REVOKED"

    Surface(modifier = modifier.fillMaxSize(), color = AvisaBackground) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(if (isRevoked) AvisaErrorContainer else AvisaDelayedContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRevoked) Icons.Default.Block else Icons.Default.HourglassTop,
                    contentDescription = null,
                    tint = if (isRevoked) AvisaError else AvisaDelayed,
                    modifier = Modifier.size(38.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = if (isRevoked) "Móvil revocado" else "Esperando aprobación del dueño",
                color = AvisaOnSurface,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (isRevoked) {
                    "El dueño de ${state.businessName} revocó el acceso de este celular."
                } else {
                    "Pídele al dueño de ${state.businessName} que apruebe este móvil (${state.deviceName}) desde su panel de Cajeros y Móviles."
                },
                color = AvisaOnSurfaceVariant,
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )

            if (!isRevoked) {
                Spacer(modifier = Modifier.height(24.dp))
                Surface(
                    color = AvisaSurfaceLowest,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AvisaOutlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = AvisaPrimary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Verificando automáticamente cada 3 segundos...",
                            color = AvisaOnSurface,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            if (state.lastError != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(text = state.lastError, color = AvisaError, fontSize = 12.sp)
            }

            Spacer(modifier = Modifier.height(32.dp))

            OutlinedButton(
                onClick = onLogout,
                shape = CircleShape,
                border = BorderStroke(1.dp, AvisaError.copy(alpha = 0.4f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = AvisaErrorContainer,
                    contentColor = AvisaError
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Cerrar sesión", fontWeight = FontWeight.Bold)
            }
        }
    }
}
