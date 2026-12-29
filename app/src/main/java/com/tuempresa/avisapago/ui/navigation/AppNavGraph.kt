package com.tuempresa.avisapago.ui.navigation

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.tuempresa.avisapago.AvisaPagoApp
import com.tuempresa.avisapago.data.local.StoredSession
import com.tuempresa.avisapago.ui.AvisaViewModelFactory
import com.tuempresa.avisapago.ui.auth.AuthEvent
import com.tuempresa.avisapago.ui.auth.AuthViewModel
import com.tuempresa.avisapago.ui.auth.LoginScreen
import com.tuempresa.avisapago.ui.auth.OwnerRegisterScreen
import com.tuempresa.avisapago.ui.cashier.CashierLiveScreen
import com.tuempresa.avisapago.ui.cashier.CashierPendingApprovalScreen
import com.tuempresa.avisapago.ui.cashier.CashierViewModel
import com.tuempresa.avisapago.ui.owner.OwnerHomeScreen
import com.tuempresa.avisapago.ui.owner.OwnerPermissionsScreen
import com.tuempresa.avisapago.ui.owner.OwnerReviewScreen
import com.tuempresa.avisapago.ui.owner.OwnerTeamDevicesScreen
import com.tuempresa.avisapago.ui.owner.OwnerViewModel
import com.tuempresa.avisapago.ui.settings.SettingsScreen
import com.tuempresa.avisapago.ui.settings.SettingsViewModel
import com.tuempresa.avisapago.worker.HeartbeatWorker

object Routes {
    const val LOGIN = "login"
    const val OWNER_REGISTER = "owner_register"
    const val OWNER_PERMISSIONS = "owner_permissions"
    const val OWNER_HOME = "owner_home"
    const val OWNER_REVIEW = "owner_review"
    const val OWNER_TEAM_DEVICES = "owner_team_devices"
    const val CASHIER_PENDING = "cashier_pending"
    const val CASHIER_LIVE = "cashier_live"
    const val SETTINGS = "settings"
}

fun routeForSession(context: Context, session: StoredSession?): String {
    if (session == null) return Routes.LOGIN
    return when (session.role) {
        "OWNER" -> if (HeartbeatWorker.isNotificationListenerEnabled(context)) {
            Routes.OWNER_HOME
        } else {
            Routes.OWNER_PERMISSIONS
        }
        else -> if (session.deviceStatus == "APPROVED") {
            Routes.CASHIER_LIVE
        } else {
            Routes.CASHIER_PENDING
        }
    }
}

@Composable
fun AppNavGraph(
    startDestination: String,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val app = AvisaPagoApp.instance

    // ViewModels compartidos a nivel Activity: sobreviven a rotación y back stack
    val authVm: AuthViewModel = viewModel(factory = AvisaViewModelFactory)
    val ownerVm: OwnerViewModel = viewModel(factory = AvisaViewModelFactory)
    val cashierVm: CashierViewModel = viewModel(factory = AvisaViewModelFactory)
    val settingsVm: SettingsViewModel = viewModel(factory = AvisaViewModelFactory)

    fun navigateAsRoot(route: String) {
        navController.navigate(route) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    fun handleSessionEnded() {
        HeartbeatWorker.cancel(context)
        authVm.resetOnLogout()
        ownerVm.resetOnLogout()
        cashierVm.resetOnLogout()
        navigateAsRoot(Routes.LOGIN)
    }

    // Sesión expirada / revocada desde el TokenAuthenticator
    LaunchedEffect(Unit) {
        app.sessionExpired.collect { handleSessionEnded() }
    }

    // Login / registro exitoso desde AuthViewModel
    LaunchedEffect(Unit) {
        authVm.events.collect { event ->
            when (event) {
                is AuthEvent.Authenticated -> {
                    val target = if (event.session.role == "OWNER") {
                        if (HeartbeatWorker.isNotificationListenerEnabled(context)) {
                            Routes.OWNER_HOME
                        } else {
                            Routes.OWNER_PERMISSIONS
                        }
                    } else if (event.session.deviceStatus == "APPROVED") {
                        Routes.CASHIER_LIVE
                    } else {
                        Routes.CASHIER_PENDING
                    }
                    navigateAsRoot(target)
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier
    ) {
        composable(Routes.LOGIN) {
            val state by authVm.loginState.collectAsState()
            LoginScreen(
                state = state,
                onRoleSelected = authVm::onRoleSelected,
                onUsernameChange = authVm::onLoginUsernameChange,
                onPasswordChange = authVm::onLoginPasswordChange,
                onTogglePasswordVisible = authVm::onToggleLoginPasswordVisible,
                onSubmit = authVm::submitLogin,
                onOpenRegisterOwner = { navController.navigate(Routes.OWNER_REGISTER) },
                onDebugServerUrlChange = authVm::onDebugServerUrlChange,
                onSaveAndTestDebugServerUrl = authVm::saveAndTestDebugServerUrl
            )
        }

        composable(Routes.OWNER_REGISTER) {
            val state by authVm.registerState.collectAsState()
            OwnerRegisterScreen(
                state = state,
                onBusinessNameChange = authVm::onBusinessNameChange,
                onDisplayNameChange = authVm::onDisplayNameChange,
                onUsernameChange = authVm::onRegisterUsernameChange,
                onPasswordChange = authVm::onRegisterPasswordChange,
                onTogglePasswordVisible = authVm::onToggleRegisterPasswordVisible,
                onSubmit = authVm::submitRegisterOwner,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.OWNER_PERMISSIONS) {
            val state by ownerVm.permissions.collectAsState()
            OwnerPermissionsScreen(
                state = state,
                onTestConnection = ownerVm::testConnection,
                onContinue = { navigateAsRoot(Routes.OWNER_HOME) }
            )
        }

        composable(Routes.OWNER_HOME) {
            val state by ownerVm.dashboard.collectAsState()
            val offlineQueue by ownerVm.offlineQueueCount.collectAsState()
            val unrecognized by ownerVm.unrecognizedNotices.collectAsState()

            DisposableEffect(Unit) {
                HeartbeatWorker.schedule(context)
                ownerVm.startDashboardSync {
                    HeartbeatWorker.isNotificationListenerEnabled(context)
                }
                onDispose { ownerVm.stopDashboardSync() }
            }

            OwnerHomeScreen(
                state = state,
                offlineQueueCount = offlineQueue,
                unrecognizedCount = unrecognized.size,
                onRefresh = ownerVm::refreshDashboardNow,
                onOpenSettings = {
                    settingsVm.refreshProfile()
                    navController.navigate(Routes.SETTINGS)
                },
                onOpenPendingReview = { navController.navigate(Routes.OWNER_REVIEW) },
                onOpenTeamDevices = {
                    ownerVm.loadTeamAndDevices()
                    navController.navigate(Routes.OWNER_TEAM_DEVICES)
                }
            )
        }

        composable(Routes.OWNER_REVIEW) {
            val notices by ownerVm.unrecognizedNotices.collectAsState()
            OwnerReviewScreen(
                pendingNotices = notices,
                onMarkReviewed = ownerVm::markNoticeReviewed,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.OWNER_TEAM_DEVICES) {
            val state by ownerVm.team.collectAsState()
            LaunchedEffect(Unit) { ownerVm.loadTeamAndDevices() }
            OwnerTeamDevicesScreen(
                state = state,
                onRefresh = ownerVm::loadTeamAndDevices,
                onUpdateDeviceName = ownerVm::updateDeviceName,
                onApproveDevice = ownerVm::approveDevice,
                onRevokeDevice = ownerVm::revokeDevice,
                onCreateCashier = ownerVm::createCashier,
                onUpdateCashier = ownerVm::updateCashier,
                onSetCashierActive = ownerVm::setCashierActive,
                onDeleteCashier = ownerVm::deleteCashier,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.CASHIER_PENDING) {
            val state by cashierVm.pendingState.collectAsState()
            DisposableEffect(Unit) {
                cashierVm.startPendingApprovalPolling {
                    navigateAsRoot(Routes.CASHIER_LIVE)
                }
                onDispose { cashierVm.stopPendingApprovalPolling() }
            }
            CashierPendingApprovalScreen(
                state = state,
                onLogout = { settingsVm.logout { handleSessionEnded() } }
            )
        }

        composable(Routes.CASHIER_LIVE) {
            val state by cashierVm.liveState.collectAsState()
            DisposableEffect(Unit) {
                cashierVm.startLiveSync()
                onDispose { cashierVm.stopLiveSync() }
            }
            LaunchedEffect(state.deviceRevoked) {
                if (state.deviceRevoked) {
                    navigateAsRoot(Routes.CASHIER_PENDING)
                }
            }
            CashierLiveScreen(
                state = state,
                onToggleMute = cashierVm::toggleAlertsMuted,
                onTestSound = cashierVm::triggerTestAlert,
                onDismissAlert = cashierVm::dismissActiveAlert,
                onOpenSettings = {
                    settingsVm.refreshProfile()
                    navController.navigate(Routes.SETTINGS)
                }
            )
        }

        composable(Routes.SETTINGS) {
            val state by settingsVm.uiState.collectAsState()
            LaunchedEffect(Unit) { settingsVm.refreshProfile() }
            SettingsScreen(
                state = state,
                onSoundToggle = settingsVm::onSoundToggle,
                onVibrationToggle = settingsVm::onVibrationToggle,
                onServerUrlChange = settingsVm::onServerUrlChange,
                onSaveServerUrl = settingsVm::saveServerUrl,
                onTestSound = {
                    settingsVm.playTestAlert()
                },
                onBack = { navController.popBackStack() },
                onLogout = { settingsVm.logout { handleSessionEnded() } }
            )
        }
    }
}
