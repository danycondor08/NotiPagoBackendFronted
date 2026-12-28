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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuempresa.avisapago.AvisaPagoApp
import com.tuempresa.avisapago.data.remote.CashierDto
import com.tuempresa.avisapago.data.remote.DeviceDto
import com.tuempresa.avisapago.data.repository.ApiResult
import com.tuempresa.avisapago.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Panel exclusivo del DUEÑO para:
 *  - Aprobar o revocar móviles de cajeros (solo el dueño autoriza un móvil nuevo).
 *  - Crear, desactivar o eliminar credenciales de cajeros.
 */
@Composable
fun OwnerTeamDevicesScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val repo = AvisaPagoApp.instance.repository
    val myInstallationId = remember { repo.sessionStore.getOrCreateInstallationId() }

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Móviles, 1 = Cajeros
    var devices by remember { mutableStateOf<List<DeviceDto>>(emptyList()) }
    var cashiers by remember { mutableStateOf<List<CashierDto>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    fun reload() {
        scope.launch {
            loading = true
            when (val r = repo.listDevices()) {
                is ApiResult.Ok -> devices = r.data
                is ApiResult.Err -> feedback = r.message
            }
            when (val r = repo.listCashiers()) {
                is ApiResult.Ok -> cashiers = r.data
                is ApiResult.Err -> feedback = r.message
            }
            loading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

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
                                Text("Solo el dueño autoriza accesos", color = AvisaOnPrimaryContainer, fontSize = 12.sp)
                            }
                        }
                        IconButton(onClick = { reload() }) {
                            Icon(Icons.Default.Refresh, "Actualizar", tint = AvisaOnPrimary)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val pendingCount = devices.count { it.status == "PENDING" }
                        FilterChip(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            label = {
                                Text(
                                    if (pendingCount > 0) "Móviles ($pendingCount pend.)" else "Móviles (${devices.size})",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FilterChip(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            label = { Text("Cajeros (${cashiers.size})", fontWeight = FontWeight.Bold) },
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
            if (feedback != null) {
                Surface(
                    color = AvisaSecondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = feedback.orEmpty(),
                        color = AvisaPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            if (loading && devices.isEmpty() && cashiers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AvisaPrimary)
                }
            } else if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (devices.isEmpty()) {
                        item {
                            Text(
                                "Aún no hay móviles registrados.",
                                color = AvisaOnSurfaceVariant,
                                fontSize = 14.sp
                            )
                        }
                    }
                    items(devices, key = { it.id }) { dev ->
                        val isMe = dev.installationId == myInstallationId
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
                            "APPROVED" -> "Aprobado"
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
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(badgeBg)
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(badgeLabel, color = badgeFg, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                if (!isMe) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (dev.status != "APPROVED") {
                                            Button(
                                                onClick = {
                                                    scope.launch {
                                                        when (val r = repo.approveDevice(dev.id)) {
                                                            is ApiResult.Ok -> {
                                                                feedback = "Móvil aprobado"
                                                                reload()
                                                            }
                                                            is ApiResult.Err -> feedback = r.message
                                                        }
                                                    }
                                                },
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(containerColor = AvisaConfirmed),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Aprobar", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        if (dev.status != "REVOKED") {
                                            OutlinedButton(
                                                onClick = {
                                                    scope.launch {
                                                        when (val r = repo.revokeDevice(dev.id)) {
                                                            is ApiResult.Ok -> {
                                                                feedback = "Móvil revocado"
                                                                reload()
                                                            }
                                                            is ApiResult.Err -> feedback = r.message
                                                        }
                                                    }
                                                },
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
                    if (cashiers.isEmpty()) {
                        item {
                            Text(
                                "Aún no creas cajeros. Toca 'Nuevo cajero' para generar credenciales y entregárselas.",
                                color = AvisaOnSurfaceVariant,
                                fontSize = 14.sp
                            )
                        }
                    }
                    items(cashiers, key = { it.id }) { cashier ->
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.Person, null, tint = AvisaPrimary)
                                    Column {
                                        Text(
                                            text = cashier.displayName ?: cashier.username,
                                            color = AvisaOnSurface,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "@${cashier.username} · ${if (cashier.isActive) "Activo" else "Desactivado"}",
                                            color = if (cashier.isActive) AvisaOnSurfaceVariant else AvisaError,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = cashier.isActive,
                                        onCheckedChange = { active ->
                                            scope.launch {
                                                when (val r = repo.setCashierActive(cashier.id, active)) {
                                                    is ApiResult.Ok -> {
                                                        feedback = if (active) "Cajero activado" else "Cajero desactivado"
                                                        reload()
                                                    }
                                                    is ApiResult.Err -> feedback = r.message
                                                }
                                            }
                                        }
                                    )
                                    IconButton(onClick = {
                                        scope.launch {
                                            when (val r = repo.deleteCashier(cashier.id)) {
                                                is ApiResult.Ok -> {
                                                    feedback = "Cajero eliminado"
                                                    reload()
                                                }
                                                is ApiResult.Err -> feedback = r.message
                                            }
                                        }
                                    }) {
                                        Icon(Icons.Default.Delete, "Eliminar", tint = AvisaError)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var newDisplayName by remember { mutableStateOf("") }
        var newUsername by remember { mutableStateOf("") }
        var newPassword by remember { mutableStateOf("") }
        var dialogError by remember { mutableStateOf<String?>(null) }
        var creating by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!creating) showCreateDialog = false },
            title = { Text("Crear credenciales de cajero", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Entrégale este usuario y contraseña a tu cajero. Cuando ingrese en su celular, deberás aprobar su móvil en la pestaña Móviles.",
                        fontSize = 12.sp,
                        color = AvisaOnSurfaceVariant
                    )
                    if (dialogError != null) {
                        Text(dialogError.orEmpty(), color = AvisaError, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = newDisplayName,
                        onValueChange = { newDisplayName = it },
                        label = { Text("Nombre (ej. Lucía Mostrador)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newUsername,
                        onValueChange = { newUsername = it; dialogError = null },
                        label = { Text("Usuario (minúsculas)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it; dialogError = null },
                        label = { Text("Contraseña (mín. 8)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !creating,
                    onClick = {
                        if (newUsername.trim().length < 3 || newPassword.length < 8) {
                            dialogError = "Usuario (mín. 3) y contraseña (mín. 8) requeridos"
                            return@Button
                        }
                        scope.launch {
                            creating = true
                            when (val r = repo.createCashier(newUsername, newPassword, newDisplayName)) {
                                is ApiResult.Ok -> {
                                    showCreateDialog = false
                                    feedback = "Cajero @${r.data.username} creado"
                                    reload()
                                }
                                is ApiResult.Err -> dialogError = r.message
                            }
                            creating = false
                        }
                    }
                ) {
                    Text(if (creating) "Creando..." else "Crear cajero")
                }
            },
            dismissButton = {
                TextButton(enabled = !creating, onClick = { showCreateDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
