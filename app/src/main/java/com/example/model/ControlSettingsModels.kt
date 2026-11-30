package com.example.model

import com.example.config.RoverDefaults

enum class ControlMode {
    BASIC,
    ADVANCED
}

enum class ControllerSize(
    val labelEs: String,
    val labelEn: String,
    val scaleFactor: Float
) {
    SMALL("Pequeño", "Small", RoverDefaults.CONTROLLER_SCALE_SMALL),
    MEDIUM("Mediano", "Medium", RoverDefaults.CONTROLLER_SCALE_MEDIUM),
    LARGE("Grande", "Large", RoverDefaults.CONTROLLER_SCALE_LARGE)
}

enum class AppLanguage(val displayName: String) {
    SPANISH("Español"),
    ENGLISH("English")
}

/**
 * Visibility flags for optional controls in the main horizontal cockpit.
 * Essential controls (Dual Joysticks, Horn, Connection, Help, Menu Drawer)
 * remain cleanly accessible at all times.
 */
data class CockpitVisibilityConfig(
    val showHazardButton: Boolean = true,
    val showCommandAndTerminal: Boolean = false,
    val showUltrasonicHud: Boolean = true,
    val showLiveLogOverlay: Boolean = false
)

/**
 * Command protocol mapped exclusively to the vehicle's real hardware:
 * 8-way drive + stop, horn, hazard lights, and dual front ultrasonic sensors.
 */
data class CommandMap(
    val forward: String = RoverDefaults.CMD_FORWARD,
    val backward: String = RoverDefaults.CMD_BACKWARD,
    val left: String = RoverDefaults.CMD_LEFT,
    val right: String = RoverDefaults.CMD_RIGHT,
    val forwardLeft: String = RoverDefaults.CMD_FORWARD_LEFT,
    val forwardRight: String = RoverDefaults.CMD_FORWARD_RIGHT,
    val backwardLeft: String = RoverDefaults.CMD_BACKWARD_LEFT,
    val backwardRight: String = RoverDefaults.CMD_BACKWARD_RIGHT,
    val stop: String = RoverDefaults.CMD_STOP,
    val hornOn: String = RoverDefaults.CMD_HORN_ON,
    val hornOff: String = RoverDefaults.CMD_HORN_OFF,
    val hazardOn: String = RoverDefaults.CMD_HAZARD_ON,
    val hazardOff: String = RoverDefaults.CMD_HAZARD_OFF,
    val ultrasonicOn: String = RoverDefaults.CMD_ULTRASONIC_ON,
    val ultrasonicOff: String = RoverDefaults.CMD_ULTRASONIC_OFF
) {
    fun forDirection(direction: DriveDirection): String = when (direction) {
        DriveDirection.STOP -> stop
        DriveDirection.FORWARD -> forward
        DriveDirection.BACKWARD -> backward
        DriveDirection.LEFT -> left
        DriveDirection.RIGHT -> right
        DriveDirection.FORWARD_LEFT -> forwardLeft
        DriveDirection.FORWARD_RIGHT -> forwardRight
        DriveDirection.BACKWARD_LEFT -> backwardLeft
        DriveDirection.BACKWARD_RIGHT -> backwardRight
    }
}

data class ControllerSettings(
    val controlMode: ControlMode = ControlMode.BASIC,
    val repeatIntervalMs: Long = RoverDefaults.DEFAULT_REPEAT_INTERVAL_MS,
    val lineTerminator: LineTerminator = LineTerminator.NONE,
    val vibrationEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val darkModeEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.SPANISH,
    val receiveIncomingData: Boolean = true,
    val controllerSize: ControllerSize = ControllerSize.MEDIUM,
    val maxForwardBackward: Int = RoverDefaults.AXIS_LIMIT_MAX,
    val maxLeftRight: Int = RoverDefaults.AXIS_LIMIT_MAX,
    val keepScreenOn: Boolean = true,
    val visibility: CockpitVisibilityConfig = CockpitVisibilityConfig(),
    val commandMap: CommandMap = CommandMap()
)

enum class LogDirection {
    TX,
    RX,
    SYS,
    ERR
}

data class TelemetryLogEntry(
    val id: Long,
    val timestamp: String,
    val direction: LogDirection,
    val payload: String
)

data class AuxHardwareState(
    val hornActive: Boolean = false,
    val hazardLights: Boolean = false
)
