package com.example.viewmodel

import com.example.model.DriveDirection
import com.example.model.LogDirection
import com.example.model.UltrasonicTelemetryParser
import com.example.security.SecurityValidators
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Owns active drive axis state, continuous repeat-on-hold transmission, auxiliary hardware
 * toggles (horn, hazards, dual front ultrasonic sensors), and RX ultrasonic telemetry decoding.
 */
internal class DriveSessionController(
    private val scope: CoroutineScope,
    private val uiState: MutableStateFlow<RoverUiState>,
    private val coordinator: ConnectionCoordinator,
    private val onLog: (LogDirection, String) -> Unit
) {

    private var repeatDriveJob: Job? = null

    fun onThrottleAxisChanged(throttleY: Float) {
        val scaledY = DriveAxisController.scaleAxis(throttleY, uiState.value.settings.maxForwardBackward)
        updateDualAxisState(steerX = uiState.value.joystickX, throttleY = scaledY)
    }

    fun onSteeringAxisChanged(steerX: Float) {
        val scaledX = DriveAxisController.scaleAxis(steerX, uiState.value.settings.maxLeftRight)
        updateDualAxisState(steerX = scaledX, throttleY = uiState.value.joystickY)
    }

    fun neutralizeJoysticks() {
        uiState.update {
            it.copy(
                joystickX = 0f,
                joystickY = 0f,
                auxState = it.auxState.copy(hornActive = false)
            )
        }
        onDirectionReleased()
    }

    fun setHornActive(active: Boolean) {
        if (uiState.value.auxState.hornActive == active) return
        uiState.update { it.copy(auxState = it.auxState.copy(hornActive = active)) }
        val map = uiState.value.settings.commandMap
        sendCommandPayload(if (active) map.hornOn else map.hornOff)
    }

    fun toggleHazardLights() {
        val next = !uiState.value.auxState.hazardLights
        uiState.update { it.copy(auxState = it.auxState.copy(hazardLights = next)) }
        val map = uiState.value.settings.commandMap
        sendCommandPayload(if (next) map.hazardOn else map.hazardOff)
    }

    fun toggleUltrasonicSensors() {
        val next = !uiState.value.ultrasonicState.sensorsEnabled
        uiState.update {
            it.copy(
                ultrasonicState = it.ultrasonicState.copy(
                    sensorsEnabled = next,
                    frontLeftCm = if (next) it.ultrasonicState.frontLeftCm else null,
                    frontRightCm = if (next) it.ultrasonicState.frontRightCm else null
                )
            )
        }
        val map = uiState.value.settings.commandMap
        sendCommandPayload(if (next) map.ultrasonicOn else map.ultrasonicOff)
    }

    fun handleIncomingData(message: String) {
        if (!uiState.value.settings.receiveIncomingData) return
        val distances = if (uiState.value.ultrasonicState.sensorsEnabled) {
            UltrasonicTelemetryParser.parse(message)
        } else {
            null
        }
        uiState.update { state ->
            state.copy(
                lastRxPayload = message,
                rxPacketCount = state.rxPacketCount + 1,
                ultrasonicState = if (distances != null) {
                    state.ultrasonicState.copy(
                        frontLeftCm = distances.first,
                        frontRightCm = distances.second
                    )
                } else {
                    state.ultrasonicState
                }
            )
        }
        onLog(LogDirection.RX, message)
    }

    fun cancelRepeatLoop() {
        repeatDriveJob?.cancel()
        repeatDriveJob = null
    }

    private fun updateDualAxisState(steerX: Float, throttleY: Float) {
        val mapped = DriveAxisController.resolveDirection(steerX, throttleY)
        val previous = uiState.value.activeDirection
        uiState.update { it.copy(joystickX = steerX, joystickY = throttleY) }
        if (mapped != previous) {
            if (mapped == DriveDirection.STOP) onDirectionReleased() else onDirectionPressed(mapped)
        }
    }

    private fun onDirectionPressed(direction: DriveDirection) {
        if (uiState.value.activeDirection == direction && repeatDriveJob?.isActive == true) return
        cancelRepeatLoop()
        uiState.update { it.copy(activeDirection = direction) }
        val cmd = uiState.value.settings.commandMap.forDirection(direction)
        sendCommandPayload(cmd)

        val interval = uiState.value.settings.repeatIntervalMs
        if (interval > 0L && direction != DriveDirection.STOP && coordinator.activeTransport != null) {
            repeatDriveJob = scope.launch {
                while (isActive) {
                    delay(interval)
                    sendCommandPayload(cmd, recordInLog = false)
                }
            }
        }
    }

    private fun onDirectionReleased() {
        cancelRepeatLoop()
        if (uiState.value.activeDirection != DriveDirection.STOP) {
            uiState.update { it.copy(activeDirection = DriveDirection.STOP) }
            sendCommandPayload(uiState.value.settings.commandMap.stop)
        }
    }

    private fun sendCommandPayload(command: String, recordInLog: Boolean = true) {
        val sanitized = SecurityValidators.sanitizeCommandToken(command)
        if (sanitized.isEmpty()) return
        val suffix = uiState.value.settings.lineTerminator.suffix
        coordinator.transmit(sanitized, sanitized + suffix, recordInLog)
    }
}
