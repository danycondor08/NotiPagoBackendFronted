package com.tuempresa.avisapago.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuempresa.avisapago.BuildConfig
import com.tuempresa.avisapago.ui.theme.*

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onSoundToggle: (Boolean) -> Unit,
    onVibrationToggle: (Boolean) -> Unit,
    onServerUrlChange: (String) -> Unit,
    onSaveServerUrl: () -> Unit,
    onTestSound: () -> Unit,
    onBack: () -> Unit,
    onLogout: () -> Unit,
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
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = AvisaOnPrimary)
                    }
                    Column {
                        Text("Ajustes", color = AvisaOnPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("AvisaPago", color = AvisaOnPrimaryContainer, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = AvisaSurfaceLowest,
                border = BorderStroke(1.dp, AvisaOutlineVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    OutlinedButton(
                        enabled = !state.loggingOut,
                        onClick = onLogout,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, AvisaError.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AvisaErrorContainer,
                            contentColor = AvisaError
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.loggingOut) "Cerrando sesión..." else "Cerrar sesión",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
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
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(AvisaPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, null, tint = AvisaOnPrimary, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.username, color = AvisaOnSurface, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(state.subtitle, color = AvisaOnSurfaceVariant, fontSize = 12.sp)
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(AvisaSecondaryContainer)
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(state.roleLabel, color = AvisaPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Text("Alertas en mostrador", color = AvisaOnSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)

            Surface(
                color = AvisaSurfaceLowest,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AvisaOutlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.NotificationsActive, null, tint = AvisaPrimary)
                            Column {
                                Text("Sonido de alerta", color = AvisaOnSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text("Timbre alto al recibir un pago", color = AvisaOnSurfaceVariant, fontSize = 12.sp)
                            }
                        }
                        Switch(checked = state.soundEnabled, onCheckedChange = onSoundToggle)
                    }

                    HorizontalDivider(color = AvisaOutlineVariant)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Vibration, null, tint = AvisaPrimary)
                            Column {
                                Text("Vibración", color = AvisaOnSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                Text("Vibrar en cada aviso nuevo", color = AvisaOnSurfaceVariant, fontSize = 12.sp)
                            }
                        }
                        Switch(checked = state.vibrationEnabled, onCheckedChange = onVibrationToggle)
                    }

                    OutlinedButton(
                        onClick = onTestSound,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, AvisaOutlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, null, tint = AvisaPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Probar sonido", color = AvisaPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (BuildConfig.DEBUG) {
                Text("Servidor local (solo debug)", color = AvisaOnSurface, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Surface(
                    color = AvisaSurfaceLowest,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AvisaOutlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = state.serverUrl,
                            onValueChange = onServerUrlChange,
                            label = { Text("API Base URL") },
                            supportingText = { Text("Emulador: http://10.0.2.2:3000/api/v1/ · Celular físico: http://TU_IP_LAN:3000/api/v1/") },
                            singleLine = true,
                            isError = state.urlError != null,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = onSaveServerUrl,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Guardar URL de pruebas", fontWeight = FontWeight.Bold)
                        }
                        if (state.urlError != null) {
                            Text(state.urlError, color = AvisaError, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        } else if (state.urlSavedMsg != null) {
                            Text(state.urlSavedMsg, color = AvisaConfirmed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
