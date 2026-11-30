package com.example.ui.cockpit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DriveDirection
import com.example.ui.cockpit.help.CockpitHelpTarget
import com.example.ui.components.StaggeredMenuIcon
import com.example.ui.components.UltrasonicWavesIcon
import com.example.ui.components.ultrasonic.UltrasonicRadarHud
import com.example.viewmodel.RoverUiState

/**
 * Renders the top row of the horizontal cockpit: top-left hardware toggles, top-center dual
 * ultrasonic radar HUD, and top-right connection / help / settings / terminal controls.
 */
@Composable
internal fun BoxScope.CockpitTopControls(
    uiState: RoverUiState,
    isHelpMode: Boolean,
    inspectedTarget: CockpitHelpTarget?,
    interactionBlocked: Boolean,
    cockpitOriginInRoot: Offset,
    targetBounds: MutableMap<CockpitHelpTarget, Rect>,
    onToggleHazardLights: () -> Unit,
    onToggleUltrasonicSensors: () -> Unit,
    onNavigateToConnection: () -> Unit,
    onNavigateToTerminal: () -> Unit,
    onToggleHelpMode: () -> Unit,
    onOpenSettingsDrawer: () -> Unit,
    onInspectUltrasonic: () -> Unit
) {
    val visibility = uiState.settings.visibility
    val activeCmd = uiState.settings.commandMap.forDirection(uiState.activeDirection)

    Row(
        modifier = Modifier.align(Alignment.TopStart),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (visibility.showHazardButton) {
            OledCircleToggleSurface(
                contentDesc = stringResource(R.string.cockpit_hazard),
                active = uiState.auxState.hazardLights,
                hapticEnabled = uiState.settings.vibrationEnabled && !interactionBlocked,
                onClick = { if (!interactionBlocked) onToggleHazardLights() },
                modifier = Modifier
                    .registerHelpTarget(CockpitHelpTarget.HAZARD, cockpitOriginInRoot, targetBounds)
                    .testTag("aux_hazard")
            ) { tint ->
                Icon(Icons.Filled.Warning, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
            }
        }

        OledCircleToggleSurface(
            contentDesc = stringResource(R.string.cockpit_ultrasonic_toggle),
            active = uiState.ultrasonicState.sensorsEnabled,
            hapticEnabled = uiState.settings.vibrationEnabled && !interactionBlocked,
            onClick = { if (!interactionBlocked) onToggleUltrasonicSensors() },
            modifier = Modifier
                .registerHelpTarget(CockpitHelpTarget.ULTRASONIC_TOGGLE, cockpitOriginInRoot, targetBounds)
                .testTag("ultrasonic_toggle_btn")
        ) { tint ->
            UltrasonicWavesIcon(tint = tint, size = 22.dp)
        }

        if (visibility.showCommandAndTerminal) {
            CommandStatusPill(
                commandText = activeCmd,
                isStopped = uiState.activeDirection == DriveDirection.STOP,
                onClick = { if (!interactionBlocked) onNavigateToTerminal() },
                modifier = Modifier
                    .registerHelpTarget(CockpitHelpTarget.COMMAND_PILL, cockpitOriginInRoot, targetBounds)
                    .testTag("command_status_pill")
            )
        }
    }

    if (visibility.showUltrasonicHud) {
        UltrasonicRadarHud(
            ultrasonicState = uiState.ultrasonicState,
            isInspected = isHelpMode && inspectedTarget == CockpitHelpTarget.ULTRASONIC_HUD,
            isHelpMode = isHelpMode,
            onInspectClick = onInspectUltrasonic,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .registerHelpTarget(CockpitHelpTarget.ULTRASONIC_HUD, cockpitOriginInRoot, targetBounds)
        )
    }

    Row(
        modifier = Modifier.align(Alignment.TopEnd),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        ConnectionPlugButton(
            connectionState = uiState.connectionState,
            onClick = { if (!interactionBlocked) onNavigateToConnection() },
            modifier = Modifier
                .registerHelpTarget(CockpitHelpTarget.CONNECTION, cockpitOriginInRoot, targetBounds)
                .testTag("nav_connection")
        )

        OledHelpModeButton(
            active = isHelpMode,
            onClick = onToggleHelpMode,
            modifier = Modifier
                .registerHelpTarget(CockpitHelpTarget.HELP_BUTTON, cockpitOriginInRoot, targetBounds)
                .testTag("cockpit_help_btn")
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OledCircleActionSurface(
                contentDesc = stringResource(R.string.nav_settings),
                onClick = { if (!isHelpMode) onOpenSettingsDrawer() },
                modifier = Modifier
                    .registerHelpTarget(CockpitHelpTarget.SETTINGS, cockpitOriginInRoot, targetBounds)
                    .testTag("nav_settings")
            ) {
                StaggeredMenuIcon(tint = MaterialTheme.colorScheme.onBackground, size = 21.dp)
            }

            if (visibility.showCommandAndTerminal) {
                OledCircleActionSurface(
                    contentDesc = stringResource(R.string.nav_terminal),
                    onClick = { if (!interactionBlocked) onNavigateToTerminal() },
                    modifier = Modifier
                        .registerHelpTarget(CockpitHelpTarget.TERMINAL, cockpitOriginInRoot, targetBounds)
                        .testTag("nav_terminal")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

internal fun Modifier.registerHelpTarget(
    target: CockpitHelpTarget,
    cockpitOriginInRoot: Offset,
    boundsMap: MutableMap<CockpitHelpTarget, Rect>
): Modifier = this.onGloballyPositioned { coords ->
    val topLeft = coords.positionInRoot() - cockpitOriginInRoot
    val size = coords.size
    val rect = Rect(topLeft.x, topLeft.y, topLeft.x + size.width, topLeft.y + size.height)
    if (boundsMap[target] != rect) boundsMap[target] = rect
}
