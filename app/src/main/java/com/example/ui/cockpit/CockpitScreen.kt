package com.example.ui.cockpit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import com.example.model.CockpitVisibilityConfig
import com.example.model.ControlMode
import com.example.model.ControllerSettings
import com.example.ui.cockpit.help.CockpitHelpTarget
import com.example.viewmodel.RoverUiState

/**
 * Main landscape driving cockpit coordinating top controls, live logs, dual joysticks,
 * interactive help overlay, left settings drawer, and quick telemetry bottom sheet.
 */
@Composable
fun CockpitScreen(
    uiState: RoverUiState,
    userDisplayName: String,
    userEmail: String?,
    onSignOut: () -> Unit,
    onNavigateToConnection: () -> Unit,
    onNavigateToTerminal: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onDisconnect: () -> Unit,
    onNeutralizeJoysticks: () -> Unit,
    onThrottleAxisChange: (Float) -> Unit,
    onSteeringAxisChange: (Float) -> Unit,
    onSetHornActive: (Boolean) -> Unit,
    onToggleHazardLights: () -> Unit,
    onToggleUltrasonicSensors: () -> Unit,
    onSelectControlMode: (ControlMode) -> Unit,
    onUpdateSettings: ((ControllerSettings) -> ControllerSettings) -> Unit,
    onUpdateVisibility: ((CockpitVisibilityConfig) -> CockpitVisibilityConfig) -> Unit,
    onRestoreAllDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showDrawerSheet by rememberSaveable { mutableStateOf(false) }
    var isHelpMode by rememberSaveable { mutableStateOf(false) }
    var isSettingsDrawerOpen by rememberSaveable { mutableStateOf(false) }
    var inspectedTarget by remember { mutableStateOf<CockpitHelpTarget?>(null) }

    var cockpitOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val targetBounds = remember { mutableStateMapOf<CockpitHelpTarget, Rect>() }

    val visibility = uiState.settings.visibility
    val interactionBlocked = isHelpMode || isSettingsDrawerOpen

    BackHandler(enabled = isHelpMode || isSettingsDrawerOpen) {
        if (isSettingsDrawerOpen) {
            isSettingsDrawerOpen = false
        } else {
            isHelpMode = false
            inspectedTarget = null
        }
    }

    fun toggleHelpMode() {
        val next = !isHelpMode
        if (next) {
            isSettingsDrawerOpen = false
            onNeutralizeJoysticks()
        } else {
            inspectedTarget = null
        }
        isHelpMode = next
    }

    fun openSettingsDrawer() {
        isHelpMode = false
        inspectedTarget = null
        onNeutralizeJoysticks()
        isSettingsDrawerOpen = true
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
    ) {
        val drawerWidth = (maxWidth * 0.42f).coerceIn(272.dp, 344.dp)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .onGloballyPositioned { coords ->
                    val topLeft = coords.positionInRoot()
                    if (topLeft != cockpitOriginInRoot) cockpitOriginInRoot = topLeft
                }
        ) {
            val joystickSize = (maxHeight * 0.54f * uiState.settings.controllerSize.scaleFactor)
                .coerceIn(138.dp, 236.dp)

            CockpitTopControls(
                uiState = uiState,
                isHelpMode = isHelpMode,
                inspectedTarget = inspectedTarget,
                interactionBlocked = interactionBlocked,
                cockpitOriginInRoot = cockpitOriginInRoot,
                targetBounds = targetBounds,
                onToggleHazardLights = onToggleHazardLights,
                onToggleUltrasonicSensors = onToggleUltrasonicSensors,
                onNavigateToConnection = onNavigateToConnection,
                onNavigateToTerminal = onNavigateToTerminal,
                onToggleHelpMode = ::toggleHelpMode,
                onOpenSettingsDrawer = ::openSettingsDrawer,
                onInspectUltrasonic = { inspectedTarget = CockpitHelpTarget.ULTRASONIC_HUD }
            )

            if (visibility.showLiveLogOverlay && !isHelpMode) {
                CockpitLiveLogCard(
                    logs = uiState.logs,
                    rxCount = uiState.rxPacketCount,
                    onOpenFullTerminal = { if (!interactionBlocked) onNavigateToTerminal() },
                    modifier = Modifier.align(Alignment.Center).padding(top = 18.dp, bottom = 24.dp)
                )
            }

            CockpitDriveControls(
                uiState = uiState,
                joystickSize = joystickSize,
                interactionBlocked = interactionBlocked,
                cockpitOriginInRoot = cockpitOriginInRoot,
                targetBounds = targetBounds,
                onThrottleAxisChange = onThrottleAxisChange,
                onSteeringAxisChange = onSteeringAxisChange,
                onSetHornActive = onSetHornActive,
                onOpenTelemetrySheet = { showDrawerSheet = true }
            )
        }

        CockpitOverlaysLayer(
            uiState = uiState,
            userDisplayName = userDisplayName,
            userEmail = userEmail,
            onSignOut = onSignOut,
            isHelpMode = isHelpMode,
            isSettingsDrawerOpen = isSettingsDrawerOpen,
            inspectedTarget = inspectedTarget,
            targetBounds = targetBounds,
            drawerWidth = drawerWidth,
            onSelectInspectedTarget = { inspectedTarget = it },
            onDismissHelp = { isHelpMode = false; inspectedTarget = null },
            onDismissDrawer = { isSettingsDrawerOpen = false },
            onSelectControlMode = onSelectControlMode,
            onUpdateSettings = onUpdateSettings,
            onUpdateVisibility = onUpdateVisibility,
            onRestoreAllDefaults = onRestoreAllDefaults,
            onOpenTerminal = { isSettingsDrawerOpen = false; onNavigateToTerminal() },
            onOpenControlsGuide = { isSettingsDrawerOpen = false; isHelpMode = true },
            onOpenCommandMapping = { isSettingsDrawerOpen = false; onNavigateToSettings() }
        )
    }

    if (showDrawerSheet) {
        CockpitTelemetrySheet(
            uiState = uiState,
            onDismiss = { showDrawerSheet = false },
            onNavigateToConnection = onNavigateToConnection,
            onNavigateToTerminal = onNavigateToTerminal,
            onDisconnect = onDisconnect
        )
    }
}
