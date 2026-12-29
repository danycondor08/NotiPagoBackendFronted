package com.tuempresa.avisapago.ui.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuempresa.avisapago.data.remote.CashierDto
import com.tuempresa.avisapago.data.remote.DeviceDto
import com.tuempresa.avisapago.ui.theme.*

@Composable
fun OwnerTeamDevicesScreen(
    state: OwnerTeamUiState,
    onRefresh: () -> Unit,
    onUpdateDeviceName: (deviceId: String, newName: String, onResult: (String?) -> Unit) -> Unit,
    onApproveDevice: (String) -> Unit,
    onRevokeDevice: (String) -> Unit,
    onCreateCashier: (username: String, password: String, displayName: String, isActive: Boolean, onResult: (String?) -> Unit) -> Unit,
    onUpdateCashier: (cashierId: String, username: String, displayName: String, newPassword: String?, isActive: Boolean, onResult: (String?) -> Unit) -> Unit,
    onSetCashierActive: (String, Boolean) -> Unit,
    onDeleteCashier: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Móviles, 1 = Cajeros
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var editingDevice by remember { mutableStateOf<DeviceDto?>(null) }
    var editingCashier by remember { mutableStateOf<CashierDto?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AvisaBackground,
        topBar = {
            Surface(color = AvisaPrimary) {
                Column(modifier = Modifier.statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver", tint = AvisaOnPrimary)
                            }
                            Column {
                                Text("Cajeros y Móviles", color = AvisaOnPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text("Gestiona accesos y equipos del negocio", color = AvisaOnPrimaryContainer, fontSize = 12.sp)
                            }
                        }
                        IconButton(onClick = onRefresh) {
                            Icon(Icons.Default.Refresh, "Actualizar", tint = AvisaOnPrimary)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val pendingCount = state.devices.count { it.status == "PENDING" }
                        FilterChip(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            label = {
                                Text(
                                    if (pendingCount > 0) "Móviles ($pendingCount pend.)" else "Móviles (${state.devices.size})",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            label = { Text("Cajeros (${state.cashiers.size})", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (selectedTab == 1) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = AvisaPrimary,
                    contentColor = AvisaOnPrimary,
                    icon = { Icon(Icons.Default.Add, null) },
                    text = { Text("Nuevo cajero", fontWeight = FontWeight.Bold) }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (state.feedback != null) {
                Surface(color = AvisaSecondaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = state.feedback,
                        color = AvisaPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            if (state.loading && state.devices.isEmpty() && state.cashiers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AvisaPrimary)
                }
            } else if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.devices.isEmpty()) {
                        item {
                            Text("Aún no hay móviles registrados.", color = AvisaOnSurfaceVariant, fontSize = 14.sp)
                        }
                    }
                    items(state.devices, key = { it.id }) { dev ->
                        val isMe = dev.installationId == state.myInstallationId
                        val badgeBg = when (dev.status) {
                            "APPROVED" -> AvisaConfirmedContainer
                            "PENDING" -> AvisaDelayedContainer
                            else -> AvisaErrorContainer
                        }
                        val badgeFg = when (dev.status) {
                            "APPROVED" -> AvisaOnConfirmedContainer
                            "PENDING" -> AvisaDelayed
                            else -> AvisaError
                        }
                        val badgeLabel = when (dev.status) {
                            "APPROVED" -> "Activo"
                            "PENDING" -> "Pendiente"
                            else -> "Revocado"
                        }

                        Surface(
                            color = AvisaSurfaceLowest,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                if (dev.status == "PENDING") AvisaDelayed else AvisaOutlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.Smartphone, null, tint = AvisaPrimary)
                                        Column {
                                            Text(
                                                text = (dev.deviceName ?: "Celular Android") + if (isMe) " (Este)" else "",
                                                color = AvisaOnSurface,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${dev.user.displayName ?: dev.user.username} (@${dev.user.username} · ${dev.user.role})",
                                                color = AvisaOnSurfaceVariant,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        IconButton(
                                            onClick = { editingDevice = dev },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Edit,
                                                contentDescription = "Editar nombre del móvil",
                                                tint = AvisaPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(badgeBg)
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(badgeLabel, color = badgeFg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                if (!isMe) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (dev.status != "APPROVED") {
                                            Button(
                                                onClick = { onApproveDevice(dev.id) },
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(containerColor = AvisaConfirmed),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Habilitar móvil", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        if (dev.status != "REVOKED") {
                                            OutlinedButton(
                                                onClick = { onRevokeDevice(dev.id) },
                                                shape = CircleShape,
                                                border = BorderStroke(1.dp, AvisaError.copy(alpha = 0.5f)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AvisaError),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Block, null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Revocar", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.cashiers.isEmpty()) {
                        item {
                            Text(
                                "Aún no creas cajeros. Toca 'Nuevo cajero' para generar credenciales; al estar habilitado entra directo a recibir pagos.",
                                color = AvisaOnSurfaceVariant,
                                fontSize = 14.sp
                            )
                        }
                    }
                    items(state.cashiers, key = { it.id }) { cashier ->
                        Surface(
                            color = AvisaSurfaceLowest,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                1.dp,
                                if (cashier.isActive) AvisaOutlineVariant else AvisaError.copy(alpha = 0.35f)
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
                                    Icon(Icons.Default.Person, null, tint = AvisaPrimary)
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = cashier.displayName ?: cashier.username,
                                            color = AvisaOnSurface,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "@${cashier.username}",
                                            color = AvisaOnSurfaceVariant,
                                            fontSize = 12.sp
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(
                                                    if (cashier.isActive) AvisaConfirmedContainer
                                                    else AvisaErrorContainer
                                                )
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (cashier.isActive) "Habilitado (entra directo)" else "Deshabilitado",
                                                color = if (cashier.isActive) AvisaOnConfirmedContainer else AvisaError,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { editingCashier = cashier },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Editar cajero",
                                            tint = AvisaPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Switch(
                                        checked = cashier.isActive,
                                        onCheckedChange = { onSetCashierActive(cashier.id, it) }
                                    )
                                    IconButton(
                                        onClick = { onDeleteCashier(cashier.id) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Eliminar",
                                            tint = AvisaError,
                                            modifier = Modifier.size(18.dp)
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

    val devToEdit = editingDevice
    if (devToEdit != null) {
        EditDeviceDialog(
            initialName = devToEdit.deviceName.orEmpty(),
            onDismiss = { editingDevice = null },
            onSave = { newName, onError ->
                onUpdateDeviceName(devToEdit.id, newName) { err ->
                    if (err == null) editingDevice = null else onError(err)
                }
            }
        )
    }

    val cashierToEdit = editingCashier
    if (cashierToEdit != null) {
        CashierFormDialog(
            title = "Editar cajero",
            subtitle = "Puedes actualizar nombre, usuario o asignar una nueva contraseña (déjala vacía para mantener la actual).",
            confirmLabel = "Guardar cambios",
            passwordRequired = false,
            initialDisplayName = cashierToEdit.displayName.orEmpty(),
            initialUsername = cashierToEdit.username,
            initialActive = cashierToEdit.isActive,
            onDismiss = { editingCashier = null },
            onSubmit = { username, password, displayName, isActive, onError ->
                onUpdateCashier(
                    cashierToEdit.id,
                    username,
                    displayName,
                    password.ifEmpty { null },
                    isActive
                ) { err ->
                    if (err == null) editingCashier = null else onError(err)
                }
            }
        )
    }

    if (showCreateDialog) {
        CashierFormDialog(
            title = "Crear credenciales de cajero",
            subtitle = "Entrégale este usuario y contraseña a tu cajero. Si lo dejas habilitado, entrará directo a recibir pagos.",
            confirmLabel = "Crear cajero",
            passwordRequired = true,
            initialDisplayName = "",
            initialUsername = "",
            initialActive = true,
            onDismiss = { showCreateDialog = false },
            onSubmit = { username, password, displayName, isActive, onError ->
                onCreateCashier(username, password, displayName, isActive) { err ->
                    if (err == null) showCreateDialog = false else onError(err)
                }
            }
        )
    }
}

@Composable
private fun EditDeviceDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onSave: (newName: String, onError: (String) -> Unit) -> Unit
) {
    var name by rememberSaveable(initialName) { mutableStateOf(initialName) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Editar móvil", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Ponle un nombre fácil de reconocer (ej. Caja Principal, Mostrador 2).",
                    fontSize = 12.sp,
                    color = AvisaOnSurfaceVariant
                )
                if (error != null) {
                    Text(error.orEmpty(), color = AvisaError, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Nombre del móvil") },
                    singleLine = true,
                    isError = error != null,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !saving,
                onClick = {
                    if (name.trim().isEmpty()) {
                        error = "Ingresa un nombre para el móvil"
                        return@Button
                    }
                    saving = true
                    onSave(name.trim()) { err ->
                        saving = false
                        error = err
                    }
                }
            ) {
                Text(if (saving) "Guardando..." else "Guardar")
            }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

/**
 * Diálogo reutilizable para CREAR y EDITAR cajeros:
 * - Desactiva autocorrección y auto-mayúsculas del teclado en usuario y contraseña.
 * - Incluye botón de ver/ocultar contraseña y campo de confirmación obligatorio.
 */
@Composable
private fun CashierFormDialog(
    title: String,
    subtitle: String,
    confirmLabel: String,
    passwordRequired: Boolean,
    initialDisplayName: String,
    initialUsername: String,
    initialActive: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (username: String, password: String, displayName: String, isActive: Boolean, onError: (String) -> Unit) -> Unit
) {
    var displayName by rememberSaveable(initialDisplayName) { mutableStateOf(initialDisplayName) }
    var username by rememberSaveable(initialUsername) { mutableStateOf(initialUsername) }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmVisible by rememberSaveable { mutableStateOf(false) }
    var isActive by rememberSaveable(initialActive) { mutableStateOf(initialActive) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    val passwordsMismatch =
        (password.isNotEmpty() || confirmPassword.isNotEmpty()) &&
            confirmPassword.isNotEmpty() &&
            password != confirmPassword

    val noAutoCorrectAscii = KeyboardOptions(
        capitalization = KeyboardCapitalization.None,
        autoCorrectEnabled = false,
        keyboardType = KeyboardType.Ascii
    )
    val passwordKeyboard = KeyboardOptions(
        capitalization = KeyboardCapitalization.None,
        autoCorrectEnabled = false,
        keyboardType = KeyboardType.Password
    )

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(subtitle, fontSize = 12.sp, color = AvisaOnSurfaceVariant)

                if (error != null) {
                    Text(error.orEmpty(), color = AvisaError, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it; error = null },
                    label = { Text("Nombre (ej. Lucía Mostrador)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it.replace(" ", "").lowercase(); error = null },
                    label = { Text("Usuario (minúsculas)") },
                    singleLine = true,
                    keyboardOptions = noAutoCorrectAscii,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    label = {
                        Text(if (passwordRequired) "Contraseña (mín. 8)" else "Nueva contraseña (opcional)")
                    },
                    singleLine = true,
                    keyboardOptions = passwordKeyboard,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (passwordVisible) "Ocultar contraseña" else "Ver contraseña"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; error = null },
                    label = {
                        Text(if (passwordRequired) "Confirmar contraseña" else "Confirmar nueva contraseña")
                    },
                    singleLine = true,
                    isError = passwordsMismatch,
                    supportingText = if (passwordsMismatch) {
                        { Text("Las contraseñas no coinciden", color = AvisaError) }
                    } else {
                        null
                    },
                    keyboardOptions = passwordKeyboard,
                    visualTransformation = if (confirmVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { confirmVisible = !confirmVisible }) {
                            Icon(
                                imageVector = if (confirmVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (confirmVisible) "Ocultar contraseña" else "Ver contraseña"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (passwordRequired) "Habilitar al crear" else "Cajero habilitado",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AvisaOnSurface
                        )
                        Text(
                            text = if (isActive) "Puede ingresar y recibir pagos ya" else "Queda pausado hasta habilitarlo",
                            fontSize = 11.sp,
                            color = AvisaOnSurfaceVariant
                        )
                    }
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !saving,
                onClick = {
                    val cleanUser = username.trim().lowercase()
                    if (cleanUser.length < 3) {
                        error = "El usuario debe tener al menos 3 caracteres"
                        return@Button
                    }
                    val settingPassword = passwordRequired || password.isNotEmpty() || confirmPassword.isNotEmpty()
                    if (settingPassword) {
                        if (password.length < 8) {
                            error = "La contraseña debe tener al menos 8 caracteres"
                            return@Button
                        }
                        if (password != confirmPassword) {
                            error = "Las contraseñas no coinciden"
                            return@Button
                        }
                    }
                    saving = true
                    onSubmit(cleanUser, password, displayName.trim(), isActive) { err ->
                        saving = false
                        error = err
                    }
                }
            ) {
                Text(if (saving) "Guardando..." else confirmLabel)
            }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
