package com.example.ui.components.joystick

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import com.example.config.RoverDefaults
import kotlin.math.abs

internal enum class JoystickHapticEvent {
    ENGAGE_DIRECTION,
    REVERSE_DIRECTION,
    EDGE_DETENT,
    RETURN_NEUTRAL
}

/**
 * Shared 4-stage directional haptic engine for both throttle and steering pads.
 * Distinct feedback on engagement, axis reversal, full-throw edge, and release improves eyes-free driving.
 */
internal fun View.triggerJoystickHaptic(event: JoystickHapticEvent) {
    val constant = when (event) {
        JoystickHapticEvent.ENGAGE_DIRECTION -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.GESTURE_START
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
        }
        JoystickHapticEvent.REVERSE_DIRECTION -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                HapticFeedbackConstants.CONTEXT_CLICK
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
        }
        JoystickHapticEvent.EDGE_DETENT -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HapticFeedbackConstants.SEGMENT_TICK
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
        }
        JoystickHapticEvent.RETURN_NEUTRAL -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                HapticFeedbackConstants.VIRTUAL_KEY_RELEASE
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
        }
    }
    performHapticFeedback(constant)
}

internal fun boostAxisInput(normalized: Float): Float = when {
    abs(normalized) < 0.14f -> 0f
    normalized > 0f -> normalized.coerceAtLeast(0.45f)
    else -> normalized.coerceAtMost(-0.45f)
}

internal fun axisToZone(value: Float): Int = when {
    value > RoverDefaults.AXIS_DEADZONE -> 1
    value < -RoverDefaults.AXIS_DEADZONE -> -1
    else -> 0
}

internal fun dispatchZoneHaptic(
    view: View,
    hapticEnabled: Boolean,
    previousZone: Int,
    newZone: Int,
    wasAtEdge: Boolean,
    isAtEdge: Boolean
) {
    if (!hapticEnabled) return
    when {
        newZone != 0 && previousZone == 0 -> view.triggerJoystickHaptic(JoystickHapticEvent.ENGAGE_DIRECTION)
        newZone != 0 && previousZone != 0 && newZone != previousZone ->
            view.triggerJoystickHaptic(JoystickHapticEvent.REVERSE_DIRECTION)
        newZone == 0 && previousZone != 0 -> view.triggerJoystickHaptic(JoystickHapticEvent.RETURN_NEUTRAL)
        isAtEdge && !wasAtEdge -> view.triggerJoystickHaptic(JoystickHapticEvent.EDGE_DETENT)
    }
}
