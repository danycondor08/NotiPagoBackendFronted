package com.tuempresa.avisapago

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.tuempresa.avisapago.ui.auth.LoginScreen
import com.tuempresa.avisapago.ui.auth.UserRole
import com.tuempresa.avisapago.ui.cashier.CashierLiveScreen
import com.tuempresa.avisapago.ui.cashier.CashierNewPaymentScreen
import com.tuempresa.avisapago.ui.owner.OwnerHomeScreen
import com.tuempresa.avisapago.ui.owner.OwnerPermissionsScreen
import com.tuempresa.avisapago.ui.owner.OwnerReviewScreen
import com.tuempresa.avisapago.ui.settings.SettingsScreen
import com.tuempresa.avisapago.ui.theme.AvisaPagoTheme

private enum class AppScreen {
    LOGIN,
    OWNER_PERMISSIONS,
    OWNER_HOME,
    OWNER_REVIEW,
    CASHIER_LIVE,
    CASHIER_NEW_PAYMENT,
    SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AvisaPagoTheme {
                var currentScreen by remember { mutableStateOf(AppScreen.LOGIN) }
                var previousScreen by remember { mutableStateOf(AppScreen.OWNER_HOME) }
                var activeRole by remember { mutableStateOf(UserRole.OWNER) }

                // Intercepta el botón y el gesto "Atrás" del sistema
                // Solo se activa en pantallas secundarias; en LOGIN, OWNER_HOME y CASHIER_LIVE
                // dejará que Android cierre/minimice la app normalmente.
                BackHandler(
                    enabled = currentScreen in listOf(
                        AppScreen.OWNER_PERMISSIONS,
                        AppScreen.OWNER_REVIEW,
                        AppScreen.CASHIER_NEW_PAYMENT,
                        AppScreen.SETTINGS
                    )
                ) {
                    currentScreen = when (currentScreen) {
                        AppScreen.OWNER_PERMISSIONS -> AppScreen.LOGIN
                        AppScreen.OWNER_REVIEW -> AppScreen.OWNER_HOME
                        AppScreen.CASHIER_NEW_PAYMENT -> AppScreen.CASHIER_LIVE
                        AppScreen.SETTINGS -> previousScreen
                        else -> currentScreen
                    }
                }

                when (currentScreen) {
                    AppScreen.LOGIN -> LoginScreen(
                        modifier = Modifier.fillMaxSize(),
                        onLoginSuccess = { role ->
                            activeRole = role
                            currentScreen = when (role) {
                                UserRole.OWNER -> AppScreen.OWNER_PERMISSIONS
                                UserRole.CASHIER -> AppScreen.CASHIER_LIVE
                            }
                        }
                    )

                    AppScreen.OWNER_PERMISSIONS -> OwnerPermissionsScreen(
                        modifier = Modifier.fillMaxSize(),
                        onContinue = {
                            currentScreen = AppScreen.OWNER_HOME
                        }
                    )

                    AppScreen.OWNER_HOME -> OwnerHomeScreen(
                        modifier = Modifier.fillMaxSize(),
                        onOpenSettings = {
                            previousScreen = AppScreen.OWNER_HOME
                            currentScreen = AppScreen.SETTINGS
                        },
                        onOpenPendingReview = {
                            currentScreen = AppScreen.OWNER_REVIEW
                        }
                    )

                    AppScreen.OWNER_REVIEW -> OwnerReviewScreen(
                        modifier = Modifier.fillMaxSize(),
                        onBack = {
                            currentScreen = AppScreen.OWNER_HOME
                        }
                    )

                    AppScreen.CASHIER_LIVE -> CashierLiveScreen(
                        modifier = Modifier.fillMaxSize(),
                        onTestSound = {
                            currentScreen = AppScreen.CASHIER_NEW_PAYMENT
                        },
                        onOpenSettings = {
                            previousScreen = AppScreen.CASHIER_LIVE
                            currentScreen = AppScreen.SETTINGS
                        }
                    )

                    AppScreen.CASHIER_NEW_PAYMENT -> CashierNewPaymentScreen(
                        modifier = Modifier.fillMaxSize(),
                        onDismiss = {
                            currentScreen = AppScreen.CASHIER_LIVE
                        }
                    )

                    AppScreen.SETTINGS -> SettingsScreen(
                        modifier = Modifier.fillMaxSize(),
                        username = if (activeRole == UserRole.OWNER) "admin_dueno" else "cajero_mostrador",
                        roleLabel = if (activeRole == UserRole.OWNER) "Administrador" else "Cajero",
                        subtitle = if (activeRole == UserRole.OWNER) "Dueño del negocio" else "Mostrador principal",
                        onBack = {
                            currentScreen = previousScreen
                        },
                        onLogout = {
                            currentScreen = AppScreen.LOGIN
                        }
                    )
                }
            }
        }
    }
}