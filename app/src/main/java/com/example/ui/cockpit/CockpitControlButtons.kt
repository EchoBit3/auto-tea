package com.example.ui.cockpit

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun OledHelpModeButton(
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
        label = "helpBg"
    )
    val tint by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
        label = "helpTint"
    )

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bg,
        border = BorderStroke(
            width = if (active) 1.5.dp else 1.dp,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .size(48.dp)
            .semantics { contentDescription = "Mostrar guía superpuesta de controles" }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.HelpOutline, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
internal fun OledCircleToggleSurface(
    contentDesc: String,
    active: Boolean,
    hapticEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Int = 48,
    content: @Composable (tint: Color) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val bg by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        label = "oledToggleBg"
    )
    val border by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outlineVariant,
        label = "oledToggleBorder"
    )
    val tint by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
        label = "oledToggleTint"
    )

    Surface(
        onClick = {
            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        shape = CircleShape,
        color = bg,
        border = BorderStroke(if (active) 1.5.dp else 1.dp, border),
        modifier = modifier
            .size(sizeDp.dp)
            .semantics { contentDescription = contentDesc }
    ) {
        Box(contentAlignment = Alignment.Center) { content(tint) }
    }
}

@Composable
internal fun OledCircleHoldSurface(
    contentDesc: String,
    active: Boolean,
    isBlocked: Boolean,
    hapticEnabled: Boolean,
    onPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Int = 50,
    content: @Composable (tint: Color) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val currentOnChange by rememberUpdatedState(onPressChange)
    val currentHaptic by rememberUpdatedState(hapticEnabled)
    val currentBlocked by rememberUpdatedState(isBlocked)

    val bg by animateColorAsState(
        targetValue = if (active && !isBlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
        label = "oledHoldBg"
    )
    val tint by animateColorAsState(
        targetValue = if (active && !isBlocked) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
        label = "oledHoldTint"
    )

    Surface(
        shape = CircleShape,
        color = bg,
        border = BorderStroke(
            width = if (active) 1.5.dp else 1.dp,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .size(sizeDp.dp)
            .semantics { contentDescription = "$contentDesc (mantener pulsado)" }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    if (!currentBlocked) {
                        if (currentHaptic) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentOnChange(true)
                        waitForUpOrCancellation()
                        currentOnChange(false)
                    } else {
                        waitForUpOrCancellation()
                    }
                }
            }
    ) {
        Box(contentAlignment = Alignment.Center) { content(tint) }
    }
}

@Composable
internal fun OledCircleActionSurface(
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .size(48.dp)
            .semantics { contentDescription = contentDesc }
    ) {
        Box(contentAlignment = Alignment.Center) { content() }
    }
}
