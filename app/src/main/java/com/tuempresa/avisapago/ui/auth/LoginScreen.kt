package com.tuempresa.avisapago.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuempresa.avisapago.AvisaPagoApp
import com.tuempresa.avisapago.data.local.StoredSession
import com.tuempresa.avisapago.data.repository.ApiResult
import com.tuempresa.avisapago.ui.theme.*
import kotlinx.coroutines.launch

enum class UserRole {
    CASHIER,
    OWNER
}

@Composable
fun LoginScreen(
    modifier: Modifier = Modifier,
    onLoginSuccess: (StoredSession) -> Unit,
    onOpenRegisterOwner: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedRole by remember { mutableStateOf(UserRole.OWNER) }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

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
                            selected = selectedRole == UserRole.CASHIER,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                selectedRole = UserRole.CASHIER
                                errorMessage = null
                            }
                        )
                        RoleTabButton(
                            label = "Administrador",
                            icon = Icons.Default.AdminPanelSettings,
                            selected = selectedRole == UserRole.OWNER,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                selectedRole = UserRole.OWNER
                                errorMessage = null
                            }
                        )
                    }
                }

                if (errorMessage != null) {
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
                                text = errorMessage.orEmpty(),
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
                        value = username,
                        onValueChange = {
                            username = it
                            errorMessage = null
                        },
                        placeholder = {
                            Text(
                                text = if (selectedRole == UserRole.CASHIER) "cajero" else "dueno"
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        isError = errorMessage != null,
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
                        value = password,
                        onValueChange = {
                            password = it
                            errorMessage = null
                        },
                        placeholder = { Text("••••••••") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña"
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        isError = errorMessage != null,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    enabled = !loading,
                    onClick = {
                        if (username.isBlank() || password.isBlank()) {
                            errorMessage = "Ingresa tu usuario y contraseña"
                            return@Button
                        }
                        scope.launch {
                            loading = true
                            errorMessage = null
                            val repo = AvisaPagoApp.instance.repository
                            when (val res = repo.login(username, password)) {
                                is ApiResult.Ok -> {
                                    val expectedRole = if (selectedRole == UserRole.OWNER) "OWNER" else "CASHIER"
                                    if (res.data.role != expectedRole) {
                                        repo.logout()
                                        errorMessage = if (res.data.role == "OWNER") {
                                            "Esta cuenta es de Administrador. Cambia a la pestaña Administrador."
                                        } else {
                                            "Esta cuenta es de Cajero. Cambia a la pestaña Cajero."
                                        }
                                    } else {
                                        onLoginSuccess(res.data)
                                    }
                                }
                                is ApiResult.Err -> errorMessage = res.message
                            }
                            loading = false
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AvisaPrimary,
                        contentColor = AvisaOnPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (loading) {
                        CircularProgressIndicator(
                            color = AvisaOnPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = if (selectedRole == UserRole.CASHIER) {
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
        if (selectedRole == UserRole.OWNER) {
            TextButton(onClick = onOpenRegisterOwner, enabled = !loading) {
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
                text = "Solicita tus credenciales al dueño del negocio. El dueño deberá aprobar tu celular para recibir alertas.",
                color = AvisaOnSurfaceVariant,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
    }
}

@Composable
private fun RoleTabButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
