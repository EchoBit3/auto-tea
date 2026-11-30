package com.example.ui.components.ultrasonic

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.config.RoverDefaults
import com.example.model.UltrasonicState
import com.example.ui.theme.AmberCaution

/**
 * Pure threshold calculations for the dual front ultrasonic radar HUD.
 * Thresholds come from [RoverDefaults] to avoid scattered magic numbers.
 */
internal object UltrasonicProximityMath {

    fun arcLevels(distanceCm: Int?, enabled: Boolean): Int {
        if (!enabled || distanceCm == null) return 0
        return when {
            distanceCm < RoverDefaults.ULTRASONIC_DANGER_CM -> 3
            distanceCm <= RoverDefaults.ULTRASONIC_CAUTION_CM -> 2
            else -> 1
        }
    }

    fun hasCloseObstacle(state: UltrasonicState): Boolean {
        if (!state.sensorsEnabled) return false
        val left = state.frontLeftCm
        val right = state.frontRightCm
        return (left != null && left < RoverDefaults.ULTRASONIC_DANGER_CM) ||
            (right != null && right < RoverDefaults.ULTRASONIC_DANGER_CM)
    }

    fun formatDistance(distanceCm: Int?, enabled: Boolean): String {
        if (!enabled) return "OFF"
        return if (distanceCm != null) "$distanceCm cm" else "— cm"
    }

    @Composable
    fun proximityColor(distanceCm: Int?, enabled: Boolean): Color {
        if (!enabled || distanceCm == null) {
            return MaterialTheme.colorScheme.onSurfaceVariant
        }
        return when {
            distanceCm < RoverDefaults.ULTRASONIC_DANGER_CM -> MaterialTheme.colorScheme.error
            distanceCm <= RoverDefaults.ULTRASONIC_CAUTION_CM -> AmberCaution
            else -> MaterialTheme.colorScheme.primary
        }
    }
}
