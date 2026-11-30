package com.example.ui.cockpit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.CockpitVisibilityConfig
import com.example.model.ControlMode
import com.example.model.ControllerSettings
import com.example.ui.cockpit.drawer.CockpitSettingsDrawer
import com.example.ui.cockpit.help.CockpitHelpOverlay
import com.example.ui.cockpit.help.CockpitHelpTarget
import com.example.viewmodel.RoverUiState

/**
 * Renders modal overlay layers above the cockpit: the simultaneous Help tooltip scrim and
 * the left slide-out settings drawer with its dimming backdrop.
 */
@Composable
internal fun BoxScope.CockpitOverlaysLayer(
    uiState: RoverUiState,
    userDisplayName: String,
    userEmail: String?,
    onSignOut: () -> Unit,
    isHelpMode: Boolean,
    isSettingsDrawerOpen: Boolean,
    inspectedTarget: CockpitHelpTarget?,
    targetBounds: Map<CockpitHelpTarget, Rect>,
    drawerWidth: Dp,
    onSelectInspectedTarget: (CockpitHelpTarget?) -> Unit,
    onDismissHelp: () -> Unit,
    onDismissDrawer: () -> Unit,
    onSelectControlMode: (ControlMode) -> Unit,
    onUpdateSettings: ((ControllerSettings) -> ControllerSettings) -> Unit,
    onUpdateVisibility: ((CockpitVisibilityConfig) -> CockpitVisibilityConfig) -> Unit,
    onRestoreAllDefaults: () -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenControlsGuide: () -> Unit,
    onOpenCommandMapping: () -> Unit
) {
    AnimatedVisibility(visible = isHelpMode, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background.copy(alpha = 0.68f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissHelp
                )
        ) {
            CockpitHelpOverlay(
                targetBounds = targetBounds,
                visibility = uiState.settings.visibility,
                commandMap = uiState.settings.commandMap,
                selectedTarget = inspectedTarget,
                onSelectTarget = onSelectInspectedTarget,
                onDismiss = onDismissHelp,
                modifier = Modifier
                    .fillMaxSize()
                    .displayCutoutPadding()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }

    AnimatedVisibility(visible = isSettingsDrawerOpen, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.36f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissDrawer
                )
        )
    }

    AnimatedVisibility(
        visible = isSettingsDrawerOpen,
        enter = slideInHorizontally(initialOffsetX = { -it }),
        exit = slideOutHorizontally(targetOffsetX = { -it }),
        modifier = Modifier.align(Alignment.CenterStart)
    ) {
        CockpitSettingsDrawer(
            settings = uiState.settings,
            userDisplayName = userDisplayName,
            userEmail = userEmail,
            rxPacketCount = uiState.rxPacketCount,
            totalLogCount = uiState.logs.size,
            drawerWidth = drawerWidth,
            onSignOut = onSignOut,
            onSelectControlMode = onSelectControlMode,
            onUpdateSettings = onUpdateSettings,
            onUpdateVisibility = onUpdateVisibility,
            onRestoreAllDefaults = onRestoreAllDefaults,
            onOpenTerminal = onOpenTerminal,
            onOpenControlsGuide = onOpenControlsGuide,
            onOpenCommandMapping = onOpenCommandMapping,
            onDismiss = onDismissDrawer
        )
    }
}
