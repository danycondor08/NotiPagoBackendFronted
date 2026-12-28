package com.tuempresa.avisapago

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.tuempresa.avisapago.data.local.StoredSession
import com.tuempresa.avisapago.ui.auth.LoginScreen
import com.tuempresa.avisapago.ui.auth.OwnerRegisterScreen
import com.tuempresa.avisapago.ui.cashier.CashierLiveScreen
import com.tuempresa.avisapago.ui.cashier.CashierNewPaymentScreen
import com.tuempresa.avisapago.ui.cashier.CashierPaymentUi
import com.tuempresa.avisapago.ui.cashier.CashierPendingApprovalScreen
import com.tuempresa.avisapago.ui.owner.OwnerHomeScreen
import com.tuempresa.avisapago.ui.owner.OwnerPermissionsScreen
import com.tuempresa.avisapago.ui.owner.OwnerReviewScreen
import com.tuempresa.avisapago.ui.owner.OwnerTeamDevicesScreen
import com.tuempresa.avisapago.ui.settings.SettingsScreen
import com.tuempresa.avisapago.ui.theme.AvisaPagoTheme
import com.tuempresa.avisapago.worker.HeartbeatWorker
import kotlinx.coroutines.launch

private enum class AppScreen {
    LOGIN,
    OWNER_REGISTER,
    OWNER_PERMISSIONS,
    OWNER_HOME,
    OWNER_REVIEW,
    OWNER_TEAM_DEVICES,
    CASHIER_PENDING,
    CASHIER_LIVE,
    CASHIER_NEW_PAYMENT,
    SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = AvisaPagoApp.instance
        val savedSession = app.sessionStore.getSession()

        fun screenForSession(session: StoredSession?): AppScreen {
            if (session == null) return AppScreen.LOGIN
            return when (session.role) {
                "OWNER" -> if (HeartbeatWorker.isNotificationListenerEnabled(this)) {
                    AppScreen.OWNER_HOME
                } else {
                    AppScreen.OWNER_PERMISSIONS
                }
                else -> if (session.deviceStatus == "APPROVED") {
                    AppScreen.CASHIER_LIVE
                } else {
                    AppScreen.CASHIER_PENDING
                }
            }
        }

        setContent {
            AvisaPagoTheme {
                val scope = rememberCoroutineScope()
                var session by remember { mutableStateOf(savedSession) }
                var currentScreen by remember { mutableStateOf(screenForSession(savedSession)) }
                var previousScreen by remember { mutableStateOf(AppScreen.OWNER_HOME) }
                var alertPayment by remember { mutableStateOf<CashierPaymentUi?>(null) }

                // Si el refresh token expira o se revoca en segundo plano, volver al login
                LaunchedEffect(Unit) {
                    app.sessionExpired.collect {
                        HeartbeatWorker.cancel(this@MainActivity)
                        session = null
                        currentScreen = AppScreen.LOGIN
                    }
                }

                fun performLogout() {
                    scope.launch {
                        HeartbeatWorker.cancel(this@MainActivity)
                        app.repository.logout()
                        session = null
                        currentScreen = AppScreen.LOGIN
                    }
                }

                when (currentScreen) {
                    AppScreen.LOGIN -> LoginScreen(
                        modifier = Modifier.fillMaxSize(),
                        onLoginSuccess = { s ->
                            session = s
                            currentScreen = screenForSession(s)
                        },
                        onOpenRegisterOwner = {
                            currentScreen = AppScreen.OWNER_REGISTER
                        }
                    )

                    AppScreen.OWNER_REGISTER -> OwnerRegisterScreen(
                        modifier = Modifier.fillMaxSize(),
                        onBack = { currentScreen = AppScreen.LOGIN },
                        onRegistered = { s ->
                            session = s
                            currentScreen = AppScreen.OWNER_PERMISSIONS
                        }
                    )

                    AppScreen.OWNER_PERMISSIONS -> OwnerPermissionsScreen(
                        modifier = Modifier.fillMaxSize(),
                        onContinue = { currentScreen = AppScreen.OWNER_HOME }
                    )

                    AppScreen.OWNER_HOME -> OwnerHomeScreen(
                        modifier = Modifier.fillMaxSize(),
                        businessName = session?.businessName.orEmpty(),
                        onOpenSettings = {
                            previousScreen = AppScreen.OWNER_HOME
                            currentScreen = AppScreen.SETTINGS
                        },
                        onOpenPendingReview = { currentScreen = AppScreen.OWNER_REVIEW },
                        onOpenTeamDevices = { currentScreen = AppScreen.OWNER_TEAM_DEVICES }
                    )

                    AppScreen.OWNER_REVIEW -> OwnerReviewScreen(
                        modifier = Modifier.fillMaxSize(),
                        onBack = { currentScreen = AppScreen.OWNER_HOME }
                    )

                    AppScreen.OWNER_TEAM_DEVICES -> OwnerTeamDevicesScreen(
                        modifier = Modifier.fillMaxSize(),
                        onBack = { currentScreen = AppScreen.OWNER_HOME }
                    )

                    AppScreen.CASHIER_PENDING -> CashierPendingApprovalScreen(
                        modifier = Modifier.fillMaxSize(),
                        businessName = session?.businessName.orEmpty().ifBlank { "tu negocio" },
                        deviceName = app.sessionStore.deviceDisplayName(),
                        onApproved = {
                            session = app.sessionStore.getSession()
                            currentScreen = AppScreen.CASHIER_LIVE
                        },
                        onLogout = { performLogout() }
                    )

                    AppScreen.CASHIER_LIVE -> CashierLiveScreen(
                        modifier = Modifier.fillMaxSize(),
                        businessName = session?.businessName.orEmpty(),
                        onNewPaymentAlert = { payment ->
                            alertPayment = payment
                            currentScreen = AppScreen.CASHIER_NEW_PAYMENT
                        },
                        onDeviceRevoked = {
                            session = app.sessionStore.getSession()
                            currentScreen = AppScreen.CASHIER_PENDING
                        },
                        onOpenSettings = {
                            previousScreen = AppScreen.CASHIER_LIVE
                            currentScreen = AppScreen.SETTINGS
                        }
                    )

                    AppScreen.CASHIER_NEW_PAYMENT -> {
                        val p = alertPayment
                        CashierNewPaymentScreen(
                            modifier = Modifier.fillMaxSize(),
                            amountFormatted = p?.amountFormatted ?: "S/ 25.00",
                            payerName = p?.payerName ?: "Cliente",
                            source = p?.source ?: "Yape",
                            timeText = p?.timeText ?: "Ahora",
                            onDismiss = { currentScreen = AppScreen.CASHIER_LIVE }
                        )
                    }

                    AppScreen.SETTINGS -> SettingsScreen(
                        modifier = Modifier.fillMaxSize(),
                        username = session?.username ?: "usuario",
                        roleLabel = if (session?.role == "OWNER") "Administrador" else "Cajero",
                        subtitle = session?.businessName ?: "AvisaPago",
                        onBack = { currentScreen = previousScreen },
                        onLogout = { performLogout() }
                    )
                }
            }
        }
    }
}
