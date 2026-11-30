package com.example.viewmodel

import com.example.model.AuxHardwareState
import com.example.model.BluetoothDeviceItem
import com.example.model.ConnectionState
import com.example.model.ControllerSettings
import com.example.model.DriveDirection
import com.example.model.TelemetryLogEntry
import com.example.model.UltrasonicState
import com.example.model.WifiConfig
import com.example.model.WifiProfile

/**
 * Immutable UI snapshot consumed by all RoverLink Compose screens.
 */
data class RoverUiState(
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val activeDirection: DriveDirection = DriveDirection.STOP,
    val auxState: AuxHardwareState = AuxHardwareState(),
    val ultrasonicState: UltrasonicState = UltrasonicState(),
    val joystickX: Float = 0f,
    val joystickY: Float = 0f,
    val lastTxPayload: String = "—",
    val lastRxPayload: String = "—",
    val txPacketCount: Int = 0,
    val rxPacketCount: Int = 0,
    val logs: List<TelemetryLogEntry> = emptyList(),
    val settings: ControllerSettings = ControllerSettings(),
    val wifiConfig: WifiConfig = WifiConfig(),
    val wifiProfiles: List<WifiProfile> = emptyList(),
    val isWifiActive: Boolean = false,
    val bluetoothSupported: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val hasBluetoothPermissions: Boolean = false,
    val pairedBluetoothDevices: List<BluetoothDeviceItem> = emptyList(),
    val discoveredBluetoothDevices: List<BluetoothDeviceItem> = emptyList(),
    val isBluetoothScanning: Boolean = false
)
