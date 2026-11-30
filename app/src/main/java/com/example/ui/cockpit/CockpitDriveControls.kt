package com.example.ui.cockpit

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.cockpit.help.CockpitHelpTarget
import com.example.ui.components.HornMegaphoneIcon
import com.example.ui.components.joystick.HorizontalAxisJoystick
import com.example.ui.components.joystick.VerticalAxisJoystick
import com.example.viewmodel.RoverUiState

/**
 * Bottom driving layer inside [CockpitScreen]: left vertical throttle joystick,
 * right horizontal steering joystick with horn satellite, and bottom telemetry sheet handle.
 */
@Composable
internal fun BoxScope.CockpitDriveControls(
    uiState: RoverUiState,
    joystickSize: Dp,
    interactionBlocked: Boolean,
    cockpitOriginInRoot: Offset,
    targetBounds: MutableMap<CockpitHelpTarget, Rect>,
    onThrottleAxisChange: (Float) -> Unit,
    onSteeringAxisChange: (Float) -> Unit,
    onSetHornActive: (Boolean) -> Unit,
    onOpenTelemetrySheet: () -> Unit
) {
    Box(
        modifier = Modifier
            .align(Alignment.BottomStart)
            .padding(start = 16.dp, bottom = 10.dp)
    ) {
        VerticalAxisJoystick(
            axisY = uiState.joystickY,
            hapticEnabled = uiState.settings.hapticFeedbackEnabled && !interactionBlocked,
            onAxisChange = { if (!interactionBlocked) onThrottleAxisChange(it) },
            modifier = Modifier
                .size(joystickSize)
                .registerHelpTarget(CockpitHelpTarget.VERTICAL_JOYSTICK, cockpitOriginInRoot, targetBounds)
        )
    }

    Box(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 16.dp, bottom = 10.dp)
    ) {
        HorizontalAxisJoystick(
            axisX = uiState.joystickX,
            hapticEnabled = uiState.settings.hapticFeedbackEnabled && !interactionBlocked,
            onAxisChange = { if (!interactionBlocked) onSteeringAxisChange(it) },
            modifier = Modifier
                .size(joystickSize)
                .registerHelpTarget(CockpitHelpTarget.HORIZONTAL_JOYSTICK, cockpitOriginInRoot, targetBounds)
        )

        OledCircleHoldSurface(
            contentDesc = stringResource(R.string.cockpit_horn),
            active = uiState.auxState.hornActive,
            isBlocked = interactionBlocked,
            hapticEnabled = uiState.settings.vibrationEnabled && !interactionBlocked,
            onPressChange = onSetHornActive,
            sizeDp = 50,
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-34).dp, y = (-30).dp)
                .registerHelpTarget(CockpitHelpTarget.HORN, cockpitOriginInRoot, targetBounds)
                .testTag("aux_horn")
        ) { tint -> HornMegaphoneIcon(tint = tint, size = 24.dp) }
    }

    Surface(
        onClick = { if (!interactionBlocked) onOpenTelemetrySheet() },
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .width(74.dp)
            .height(28.dp)
            .registerHelpTarget(CockpitHelpTarget.TELEMETRY_DRAWER, cockpitOriginInRoot, targetBounds)
            .testTag("cockpit_drawer_handle")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowUp,
                contentDescription = "Abrir panel de telemetría rápida",
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
