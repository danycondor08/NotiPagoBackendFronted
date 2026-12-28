package com.tuempresa.avisapago.ui.owner

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tuempresa.avisapago.AvisaPagoApp
import com.tuempresa.avisapago.data.repository.ApiResult
import com.tuempresa.avisapago.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun OwnerPermissionsScreen(
    modifier: Modifier = Modifier,
    onContinue: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasNotificationAccess by remember {
        mutableStateOf(isNotificationServiceEnabled(context))
    }
    var isBatteryUnrestricted by remember {
        mutableStateOf(isIgnoringBatteryOptimizations(context))
    }
    var isConnectionTested by remember { mutableStateOf(false) }
    var isTestingConnection by remember { mutableStateOf(false) }
    var connectionError by remember { mutableStateOf<String?>(null) }

    // Actualiza el estado real de los permisos cada vez que el usuario regresa de Ajustes
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationAccess = isNotificationServiceEnabled(context)
                isBatteryUnrestricted = isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val completedSteps = listOf(
        hasNotificationAccess,
        isBatteryUnrestricted,
        isConnectionTested
    ).count { it }
    val allReady = completedSteps == 3

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = AvisaBackground,
        topBar = {
            Surface(color = AvisaPrimary) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "AvisaPago",
                            color = AvisaOnPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Dueño · Configuración inicial",
                            color = AvisaOnPrimaryContainer,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(AvisaPrimaryContainer)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "$completedSteps de 3 listos",
                            color = AvisaOnPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = AvisaSurfaceLowest,
                border = BorderStroke(1.dp, AvisaOutlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onContinue,
                        enabled = allReady,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AvisaPrimary,
                            contentColor = AvisaOnPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(
                            text = "Continuar",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (!allReady) {
                        Text(
                            text = "Completa los 3 pasos para continuar",
                            color = AvisaOnSurfaceVariant,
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Prepara tu teléfono para avisar pagos",
                color = AvisaOnSurface,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Activa estos permisos para que el cajero reciba cada alerta al instante. Solo leemos los avisos de pago de Yape.",
                color = AvisaOnSurfaceVariant,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Paso 1: Notificaciones
            PermissionStepCard(
                icon = Icons.Default.NotificationsActive,
                title = "Permitir acceso a notificaciones",
                description = "Detecta el aviso apenas llega el pago por billetera digital.",
                isDone = hasNotificationAccess,
                buttonText = if (hasNotificationAccess) "Revisar permiso" else "Activar permiso",
                onClick = {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                }
            )

            // Paso 2: Batería
            PermissionStepCard(
                icon = Icons.Default.BatteryChargingFull,
                title = "Quitar restricción de batería",
                description = "Evita que Android pause las alertas cuando apagues la pantalla.",
                isDone = isBatteryUnrestricted,
                buttonText = if (isBatteryUnrestricted) "Configurado" else "Quitar restricción",
                onClick = {
                    val requestIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    try {
                        context.startActivity(requestIntent)
                    } catch (_: Exception) {
                        // Fallback: abre los detalles de AvisaPago para cambiar Batería manualmente
                        val detailsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        context.startActivity(detailsIntent)
                    }
                }
            )

            // Paso 3: Probar conexión real contra el backend (GET /health + heartbeat)
            PermissionStepCard(
                icon = Icons.Default.Wifi,
                title = "Probar conexión",
                description = connectionError ?: "Confirma que el servidor responde y registra el estado de tu celular.",
                isDone = isConnectionTested,
                buttonText = when {
                    isTestingConnection -> "Probando..."
                    isConnectionTested -> "Conexión verificada"
                    else -> "Probar conexión"
                },
                onClick = {
                    if (!isTestingConnection) {
                        scope.launch {
                            isTestingConnection = true
                            connectionError = null
                            val repo = AvisaPagoApp.instance.repository
                            when (val r = repo.checkHealth()) {
                                is ApiResult.Ok -> {
                                    repo.sendHeartbeat(hasNotificationAccess)
                                    isConnectionTested = true
                                }
                                is ApiResult.Err -> {
                                    connectionError = r.message
                                    isConnectionTested = false
                                }
                            }
                            isTestingConnection = false
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun PermissionStepCard(
    icon: ImageVector,
    title: String,
    description: String,
    isDone: Boolean,
    buttonText: String,
    onClick: () -> Unit
) {
    Surface(
        color = AvisaSurfaceLowest,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isDone) AvisaConfirmed else AvisaOutlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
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
                        .background(if (isDone) AvisaConfirmedContainer else AvisaSecondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isDone) Icons.Default.CheckCircle else icon,
                        contentDescription = null,
                        tint = if (isDone) AvisaOnConfirmedContainer else AvisaPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = title,
                            color = AvisaOnSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isDone) AvisaConfirmedContainer else AvisaDelayedContainer)
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (isDone) "Listo" else "Pendiente",
                                color = if (isDone) AvisaOnConfirmedContainer else AvisaDelayed,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = description,
                        color = AvisaOnSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
            }

            OutlinedButton(
                onClick = onClick,
                shape = CircleShape,
                border = BorderStroke(1.dp, if (isDone) AvisaConfirmed else AvisaOutlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Text(
                    text = buttonText,
                    color = if (isDone) AvisaConfirmed else AvisaPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun isNotificationServiceEnabled(context: Context): Boolean {
    val pkgName = context.packageName
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
    if (!TextUtils.isEmpty(flat)) {
        for (name in flat.split(":")) {
            val cn = ComponentName.unflattenFromString(name)
            if (cn != null && TextUtils.equals(pkgName, cn.packageName)) return true
        }
    }
    return false
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}