package com.example.viewmodel

import com.example.config.RoverDefaults
import com.example.model.CommandMap
import com.example.model.DriveDirection
import com.example.security.SecurityValidators

/**
 * Pure domain logic for dual-axis drive scaling, deadzone filtering, 8-way direction mapping,
 * and command token sanitization. Kept framework-free for deterministic unit testing.
 */
object DriveAxisController {

    fun scaleAxis(rawAxis: Float, maxLimitPercent: Int): Float {
        val safePercent = maxLimitPercent.coerceIn(
            RoverDefaults.AXIS_LIMIT_MIN,
            RoverDefaults.AXIS_LIMIT_MAX
        )
        val scale = safePercent / RoverDefaults.AXIS_LIMIT_MAX.toFloat()
        return (rawAxis.coerceIn(-1f, 1f) * scale).coerceIn(-1f, 1f)
    }

    fun resolveDirection(
        steerX: Float,
        throttleY: Float,
        deadzone: Float = RoverDefaults.AXIS_DEADZONE
    ): DriveDirection {
        val vertical = when {
            throttleY > deadzone -> 1
            throttleY < -deadzone -> -1
            else -> 0
        }
        val horizontal = when {
            steerX > deadzone -> 1
            steerX < -deadzone -> -1
            else -> 0
        }

        return when {
            vertical > 0 && horizontal < 0 -> DriveDirection.FORWARD_LEFT
            vertical > 0 && horizontal > 0 -> DriveDirection.FORWARD_RIGHT
            vertical > 0 -> DriveDirection.FORWARD
            vertical < 0 && horizontal < 0 -> DriveDirection.BACKWARD_LEFT
            vertical < 0 && horizontal > 0 -> DriveDirection.BACKWARD_RIGHT
            vertical < 0 -> DriveDirection.BACKWARD
            horizontal < 0 -> DriveDirection.LEFT
            horizontal > 0 -> DriveDirection.RIGHT
            else -> DriveDirection.STOP
        }
    }

    fun sanitizeCommandMap(raw: CommandMap): CommandMap = CommandMap(
        forward = SecurityValidators.sanitizeCommandToken(raw.forward),
        backward = SecurityValidators.sanitizeCommandToken(raw.backward),
        left = SecurityValidators.sanitizeCommandToken(raw.left),
        right = SecurityValidators.sanitizeCommandToken(raw.right),
        forwardLeft = SecurityValidators.sanitizeCommandToken(raw.forwardLeft),
        forwardRight = SecurityValidators.sanitizeCommandToken(raw.forwardRight),
        backwardLeft = SecurityValidators.sanitizeCommandToken(raw.backwardLeft),
        backwardRight = SecurityValidators.sanitizeCommandToken(raw.backwardRight),
        stop = SecurityValidators.sanitizeCommandToken(raw.stop),
        hornOn = SecurityValidators.sanitizeCommandToken(raw.hornOn),
        hornOff = SecurityValidators.sanitizeCommandToken(raw.hornOff),
        hazardOn = SecurityValidators.sanitizeCommandToken(raw.hazardOn),
        hazardOff = SecurityValidators.sanitizeCommandToken(raw.hazardOff),
        ultrasonicOn = SecurityValidators.sanitizeCommandToken(raw.ultrasonicOn),
        ultrasonicOff = SecurityValidators.sanitizeCommandToken(raw.ultrasonicOff)
    )
}
