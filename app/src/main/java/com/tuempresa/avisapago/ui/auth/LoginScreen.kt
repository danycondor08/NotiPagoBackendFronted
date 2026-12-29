package com.tuempresa.avisapago.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuempresa.avisapago.BuildConfig
import com.tuempresa.avisapago.ui.theme.*

enum class UserRole {
    CASHIER,
    OWNER
}

@Composable
fun LoginScreen(
    state: LoginUiState,
    onRoleSelected: (UserRole) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onTogglePasswordVisible: () -> Unit,
    onSubmit: () -> Unit,
    onOpenRegisterOwner: () -> Unit,
    onDebugServerUrlChange: (String) -> Unit = {},
    onSaveAndTestDebugServerUrl: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showDebugUrlDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AvisaBackground)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(AvisaPrimary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.NotificationsActive,
                contentDescription = null,
                tint = AvisaOnPrimary,
                modifier = Modifier.size(34.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "AvisaPago",
            color = AvisaOnSurface,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Alertas de pago en tiempo real para tu mostrador",
            color = AvisaOnSurfaceVariant,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(28.dp))

        Surface(
            color = AvisaSurfaceLowest,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, AvisaOutlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Iniciar sesión",
                    color = AvisaOnSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    color = AvisaSurfaceLow,
                    shape = CircleShape,
                    border = BorderStroke(1.dp, AvisaOutlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RoleTabButton(
                            label = "Cajero",
                            icon = Icons.Default.Storefront,
                            selected = state.selectedRole == UserRole.CASHIER,
                            modifier = Modifier.weight(1f),
                            onClick = { onRoleSelected(UserRole.CASHIER) }
                        )
                        RoleTabButton(
                            label = "Administrador",
                            icon = Icons.Default.AdminPanelSettings,
                            selected = state.selectedRole == UserRole.OWNER,
                            modifier = Modifier.weight(1f),
                            onClick = { onRoleSelected(UserRole.OWNER) }
                        )
                    }
                }

                if (state.errorMessage != null) {
                    Surface(
                        color = AvisaErrorContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AvisaError.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Error,
                                contentDescription = null,
                                tint = AvisaError,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = state.errorMessage,
                                color = AvisaError,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Usuario",
                        color = AvisaOnSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = state.username,
                        onValueChange = onUsernameChange,
                        placeholder = {
                            Text(if (state.selectedRole == UserRole.CASHIER) "cajero" else "dueno")
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                            keyboardType = KeyboardType.Ascii
                        ),
                        shape = RoundedCornerShape(12.dp),
                        isError = state.errorMessage != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Contraseña",
                        color = AvisaOnSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = state.password,
                        onValueChange = onPasswordChange,
                        placeholder = { Text("••••••••") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            autoCorrectEnabled = false,
                            keyboardType = KeyboardType.Password
                        ),
                        visualTransformation = if (state.passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = onTogglePasswordVisible) {
                                Icon(
                                    imageVector = if (state.passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (state.passwordVisible) "Ocultar contraseña" else "Mostrar contraseña"
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        isError = state.errorMessage != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    enabled = !state.loading,
                    onClick = onSubmit,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AvisaPrimary,
                        contentColor = AvisaOnPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (state.loading) {
                        CircularProgressIndicator(
                            color = AvisaOnPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = if (state.selectedRole == UserRole.CASHIER) {
                                "Ingresar como cajero"
                            } else {
                                "Ingresar como administrador"
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Regla de negocio: SOLO el dueño puede registrar un nuevo negocio
        if (state.selectedRole == UserRole.OWNER) {
            TextButton(onClick = onOpenRegisterOwner, enabled = !state.loading) {
                Text(
                    text = "¿Eres dueño de un negocio? Registrar mi negocio",
                    color = AvisaPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Text(
                text = "Ingresa con el usuario y contraseña que habilitó el dueño de tu negocio.",
                color = AvisaOnSurfaceVariant,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }

        if (BuildConfig.DEBUG) {
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(onClick = { showDebugUrlDialog = true }) {
                Icon(Icons.Default.Dns, null, tint = AvisaOnSurfaceVariant, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Servidor debug: ${state.debugServerUrl}",
                    color = AvisaOnSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        }
    }

    if (BuildConfig.DEBUG && showDebugUrlDialog) {
        AlertDialog(
            onDismissRequest = { if (!state.debugChecking) showDebugUrlDialog = false },
            title = { Text("Servidor local (solo debug)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Emulador: http://10.0.2.2:3000/api/v1/\nCelular físico (Wi-Fi): http://TU_IP_LAN:3000/api/v1/",
                        fontSize = 12.sp,
                        color = AvisaOnSurfaceVariant
                    )
                    OutlinedTextField(
                        value = state.debugServerUrl,
                        onValueChange = onDebugServerUrlChange,
                        label = { Text("API Base URL") },
                        singleLine = true,
                        isError = state.debugUrlIsError,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (state.debugUrlStatus != null) {
                        Text(
                            text = state.debugUrlStatus,
                            color = if (state.debugUrlIsError) AvisaError else AvisaConfirmed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !state.debugChecking,
                    onClick = onSaveAndTestDebugServerUrl
                ) {
                    Text(if (state.debugChecking) "Probando..." else "Guardar y probar")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.debugChecking,
                    onClick = { showDebugUrlDialog = false }
                ) {
                    Text("Cerrar")
                }
            }
        )
    }
}

@Composable
private fun RoleTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bgColor = if (selected) AvisaPrimary else Color.Transparent
    val contentColor = if (selected) AvisaOnPrimary else AvisaOnSurfaceVariant

    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, color = contentColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
