package com.example.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.config.RoverDefaults
import com.example.ui.cockpit.CockpitScreen
import com.example.ui.components.SubScreenTopBar
import com.example.ui.connection.ConnectionScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.terminal.TerminalScreen
import com.example.ui.theme.RoverLinkTheme
import com.example.viewmodel.RoverViewModel

/**
 * Authenticated root navigation host keyed by [currentUserId] so signing out or switching
 * Google accounts tears down and recreates controller state cleanly.
 */
@Composable
fun RoverLinkApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    onSignOut: (onBeforeSignOut: () -> Unit) -> Unit,
    onKeepScreenOnChanged: (Boolean) -> Unit,
    onDarkModeChanged: (Boolean) -> Unit,
    viewModel: RoverViewModel = viewModel(key = currentUserId)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: RoverDefaults.ROUTE_COCKPIT

    DisposableEffect(uiState.settings.keepScreenOn) {
        onKeepScreenOnChanged(uiState.settings.keepScreenOn)
        onDispose { onKeepScreenOnChanged(false) }
    }
    DisposableEffect(uiState.settings.darkModeEnabled) {
        onDarkModeChanged(uiState.settings.darkModeEnabled)
        onDispose {}
    }

    fun openSubScreen(route: String) {
        if (currentRoute == route) return
        navController.navigate(route) { launchSingleTop = true }
    }

    RoverLinkTheme(darkTheme = uiState.settings.darkModeEnabled) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (currentRoute != RoverDefaults.ROUTE_COCKPIT) {
                    val title = when (currentRoute) {
                        RoverDefaults.ROUTE_CONNECTION -> stringResource(R.string.nav_connection)
                        RoverDefaults.ROUTE_TERMINAL -> stringResource(R.string.nav_terminal)
                        RoverDefaults.ROUTE_SETTINGS -> stringResource(R.string.settings_title)
                        else -> stringResource(R.string.app_name)
                    }
                    SubScreenTopBar(
                        title = title,
                        connectionState = uiState.connectionState,
                        onBackClick = { navController.popBackStack() }
                    )
                }
            }
        ) { innerPadding ->
            val subScreenModifier = Modifier.displayCutoutPadding().navigationBarsPadding()
            NavHost(
                navController = navController,
                startDestination = RoverDefaults.ROUTE_COCKPIT,
                modifier = Modifier.fillMaxSize().padding(innerPadding)
            ) {
                composable(RoverDefaults.ROUTE_COCKPIT) {
                    CockpitScreen(
                        uiState = uiState,
                        userDisplayName = userDisplayName,
                        userEmail = userEmail,
                        onSignOut = { onSignOut { viewModel.disconnect() } },
                        onNavigateToConnection = { openSubScreen(RoverDefaults.ROUTE_CONNECTION) },
                        onNavigateToTerminal = { openSubScreen(RoverDefaults.ROUTE_TERMINAL) },
                        onNavigateToSettings = { openSubScreen(RoverDefaults.ROUTE_SETTINGS) },
                        onDisconnect = viewModel::disconnect,
                        onNeutralizeJoysticks = viewModel::neutralizeJoysticks,
                        onThrottleAxisChange = viewModel::onThrottleAxisChanged,
                        onSteeringAxisChange = viewModel::onSteeringAxisChanged,
                        onSetHornActive = viewModel::setHornActive,
                        onToggleHazardLights = viewModel::toggleHazardLights,
                        onToggleUltrasonicSensors = viewModel::toggleUltrasonicSensors,
                        onSelectControlMode = viewModel::selectControlMode,
                        onUpdateSettings = viewModel::updateSettings,
                        onUpdateVisibility = viewModel::updateVisibility,
                        onRestoreAllDefaults = viewModel::restoreAllDefaults
                    )
                }
                composable(RoverDefaults.ROUTE_CONNECTION) {
                    ConnectionScreen(
                        uiState = uiState,
                        requiredBtPermissions = viewModel.requiredBluetoothPermissions(),
                        onRefreshHardware = viewModel::refreshHardwareStatus,
                        onToggleBluetoothScan = viewModel::toggleBluetoothScan,
                        onConnectBluetooth = viewModel::connectBluetooth,
                        onSelectWifiProtocol = viewModel::selectWifiProtocol,
                        onUpdateWifiDraft = { host, port, path ->
                            viewModel.updateWifiConfigDraft(host = host, port = port, httpPathTemplate = path)
                        },
                        onConnectWifi = viewModel::connectWifi,
                        onSaveWifiProfile = viewModel::saveCurrentWifiProfile,
                        onApplyWifiProfile = viewModel::applyWifiProfile,
                        onDeleteWifiProfile = viewModel::deleteWifiProfile,
                        onDisconnect = viewModel::disconnect,
                        modifier = subScreenModifier
                    )
                }
                composable(RoverDefaults.ROUTE_TERMINAL) {
                    TerminalScreen(
                        uiState = uiState,
                        onSendRawCommand = viewModel::sendManualTerminalCommand,
                        onToggleReceiveIncoming = { enabled ->
                            viewModel.updateSettings { it.copy(receiveIncomingData = enabled) }
                        },
                        onClearLogs = viewModel::clearLogs,
                        modifier = subScreenModifier
                    )
                }
                composable(RoverDefaults.ROUTE_SETTINGS) {
                    SettingsScreen(
                        settings = uiState.settings,
                        onUpdateSettings = viewModel::updateSettings,
                        onUpdateVisibility = viewModel::updateVisibility,
                        onUpdateCommandMap = viewModel::updateCommandMap,
                        onRestoreDefaults = viewModel::restoreDefaultCommandMap,
                        modifier = subScreenModifier
                    )
                }
            }
        }
    }
}
