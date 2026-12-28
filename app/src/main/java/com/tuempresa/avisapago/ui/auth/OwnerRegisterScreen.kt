package com.tuempresa.avisapago.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuempresa.avisapago.AvisaPagoApp
import com.tuempresa.avisapago.data.local.StoredSession
import com.tuempresa.avisapago.data.repository.ApiResult
import com.tuempresa.avisapago.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Pantalla de registro EXCLUSIVA para dueños de negocio.
 * Crea un negocio aislado, el usuario OWNER y aprueba automáticamente este móvil.
 */
@Composable
fun OwnerRegisterScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onRegistered: (StoredSession) -> Unit
) {
    val scope = rememberCoroutineScope()
    var businessName by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AvisaBackground,
        topBar = {
            Surface(color = AvisaPrimary) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, enabled = !loading) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = AvisaOnPrimary
                        )
                    }
                    Column {
                        Text(
                            text = "Registrar negocio",
                            color = AvisaOnPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Cuenta exclusiva para el dueño",
                            color = AvisaOnPrimaryContainer,
                            fontSize = 12.sp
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
                .navigationBarsPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                color = AvisaSurfaceLowest,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, AvisaOutlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(AvisaSecondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Store,
                                contentDescription = null,
                                tint = AvisaPrimary
                            )
                        }
                        Column {
                            Text(
                                text = "Crea tu espacio privado",
                                color = AvisaOnSurface,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Luego podrás crear cajeros y aprobar sus celulares.",
                                color = AvisaOnSurfaceVariant,
                                fontSize = 12.sp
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
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Error, null, tint = AvisaError, modifier = Modifier.size(18.dp))
                                Text(errorMessage.orEmpty(), color = AvisaError, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    OutlinedTextField(
                        value = businessName,
                        onValueChange = { businessName = it; errorMessage = null },
                        label = { Text("Nombre del negocio") },
                        placeholder = { Text("Ej. Bodega San Martín") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it; errorMessage = null },
                        label = { Text("Tu nombre (opcional)") },
                        placeholder = { Text("Ej. Carlos Ruiz") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it; errorMessage = null },
                        label = { Text("Usuario del dueño") },
                        placeholder = { Text("ej. dueno_sanmartin") },
                        supportingText = { Text("Minúsculas, números, punto o guion bajo (mín. 3)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it; errorMessage = null },
                        label = { Text("Contraseña (mín. 8 caracteres)") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = null
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        enabled = !loading,
                        onClick = {
                            if (businessName.trim().length < 2) {
                                errorMessage = "Ingresa el nombre de tu negocio"
                                return@Button
                            }
                            if (username.trim().length < 3 || password.length < 8) {
                                errorMessage = "Usuario (mín. 3) y contraseña (mín. 8) requeridos"
                                return@Button
                            }
                            scope.launch {
                                loading = true
                                errorMessage = null
                                when (val res = AvisaPagoApp.instance.repository.registerOwner(
                                    businessName = businessName,
                                    displayName = displayName,
                                    username = username,
                                    password = password
                                )) {
                                    is ApiResult.Ok -> onRegistered(res.data)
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
                            Text("Crear cuenta de dueño", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
