package com.example.viewmodel

import com.example.data.bluetooth.BluetoothManager
import com.example.data.settings.SettingsRepository
import com.example.data.wifi.WifiController
import com.example.model.BluetoothDeviceItem
import com.example.model.ConnectionState
import com.example.model.DriveDirection
import com.example.model.LogDirection
import com.example.model.TransportType
import com.example.model.WifiConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Coordinates Bluetooth Classic and Wi-Fi connection lifecycles and raw wire packet delivery.
 */
internal class ConnectionCoordinator(
    private val scope: CoroutineScope,
    private val uiState: MutableStateFlow<RoverUiState>,
    private val settingsRepository: SettingsRepository,
    private val bluetoothManager: BluetoothManager,
    private val wifiController: WifiController,
    private val onLog: (LogDirection, String) -> Unit,
    private val onStopDriveLoop: () -> Unit
) {

    private val profileCoordinator = WifiProfileCoordinator(scope, uiState, settingsRepository, onLog)

    var activeTransport: TransportType? = null
        private set

    fun requiredBluetoothPermissions(): Array<String> = bluetoothManager.requiredPermissions()

    fun refreshHardwareStatus() {
        val hasPerms = bluetoothManager.hasConnectPermission() && bluetoothManager.hasScanPermission()
        val btSupported = bluetoothManager.isBluetoothSupported()
        val btEnabled = bluetoothManager.isBluetoothEnabled()
        val wifiActive = wifiController.isWifiActive()
        uiState.update {
            it.copy(
                bluetoothSupported = btSupported,
                bluetoothEnabled = btEnabled,
                hasBluetoothPermissions = hasPerms,
                isWifiActive = wifiActive
            )
        }
        if (btSupported && btEnabled && bluetoothManager.hasConnectPermission()) {
            bluetoothManager.refreshPairedDevices()
        }
    }

    fun toggleBluetoothScan() {
        refreshHardwareStatus()
        if (uiState.value.isBluetoothScanning) {
            bluetoothManager.stopDiscovery()
            onLog(LogDirection.SYS, "Escaneo Bluetooth detenido.")
        } else if (bluetoothManager.startDiscovery()) {
            onLog(LogDirection.SYS, "Buscando módulos Bluetooth Classic cercanos…")
        } else {
            onLog(LogDirection.ERR, "No se pudo iniciar escaneo Bluetooth. Verifica permisos y radio.")
        }
    }

    fun connectBluetooth(device: BluetoothDeviceItem) {
        scope.launch {
            disconnect(logMessage = false)
            uiState.update {
                it.copy(connectionState = ConnectionState.Connecting(TransportType.BLUETOOTH, device.name))
            }
            onLog(LogDirection.SYS, "Conectando SPP a ${device.name} (${device.address})…")

            bluetoothManager.connect(device.address).fold(
                onSuccess = { info ->
                    activeTransport = TransportType.BLUETOOTH
                    uiState.update {
                        it.copy(
                            connectionState = ConnectionState.Connected(
                                transport = TransportType.BLUETOOTH,
                                deviceName = info.name,
                                endpointDetail = info.address,
                                protocolBadge = "BT SPP"
                            )
                        )
                    }
                    onLog(LogDirection.SYS, "Enlazado por Bluetooth SPP: ${info.name}")
                },
                onFailure = { err -> onConnectFailure(err.message ?: "Error al conectar por Bluetooth") }
            )
        }
    }

    fun connectWifi(config: WifiConfig) {
        scope.launch {
            disconnect(logMessage = false)
            settingsRepository.saveLastWifiConfig(config)
            uiState.update {
                it.copy(
                    wifiConfig = config,
                    connectionState = ConnectionState.Connecting(TransportType.WIFI, "${config.host}:${config.port}")
                )
            }
            onLog(LogDirection.SYS, "Abriendo enlace Wi-Fi ${config.protocol.label} hacia ${config.host}:${config.port}…")

            wifiController.connect(config).fold(
                onSuccess = {
                    activeTransport = TransportType.WIFI
                    uiState.update {
                        it.copy(
                            connectionState = ConnectionState.Connected(
                                transport = TransportType.WIFI,
                                deviceName = config.host,
                                endpointDetail = "${config.host}:${config.port}",
                                protocolBadge = "Wi-Fi ${config.protocol.label}"
                            )
                        )
                    }
                    onLog(LogDirection.SYS, "Enlace Wi-Fi ${config.protocol.label} establecido (${config.host}:${config.port})")
                },
                onFailure = { err -> onConnectFailure(err.message ?: "Error al conectar por Wi-Fi") }
            )
        }
    }

    fun saveWifiProfile(rawName: String, config: WifiConfig) = profileCoordinator.saveProfile(rawName, config)

    fun deleteWifiProfile(profileId: String) = profileCoordinator.deleteProfile(profileId)

    fun disconnect(logMessage: Boolean) {
        onStopDriveLoop()
        bluetoothManager.disconnect()
        wifiController.disconnect()
        activeTransport = null
        resetLinkUi(ConnectionState.Disconnected)
        if (logMessage) onLog(LogDirection.SYS, "Desconectado del hardware.")
    }

    fun handleConnectionLost(transport: TransportType, reason: String) {
        if (activeTransport != transport) return
        onStopDriveLoop()
        activeTransport = null
        resetLinkUi(ConnectionState.Error(reason))
        onLog(LogDirection.ERR, reason)
    }

    fun transmit(displayPayload: String, wirePayload: String, recordInLog: Boolean) {
        val transport = activeTransport
        uiState.update { it.copy(lastTxPayload = displayPayload) }
        if (transport == null) {
            if (recordInLog) onLog(LogDirection.SYS, "Vista previa (sin enlace): '$displayPayload'")
            return
        }
        scope.launch {
            val result = when (transport) {
                TransportType.BLUETOOTH -> bluetoothManager.send(wirePayload)
                TransportType.WIFI -> wifiController.send(wirePayload)
            }
            result.fold(
                onSuccess = {
                    uiState.update { it.copy(txPacketCount = it.txPacketCount + 1) }
                    if (recordInLog) onLog(LogDirection.TX, displayPayload)
                },
                onFailure = { err ->
                    onLog(LogDirection.ERR, "TX fallido ('$displayPayload'): ${err.message}")
                }
            )
        }
    }

    private fun onConnectFailure(message: String) {
        activeTransport = null
        uiState.update { it.copy(connectionState = ConnectionState.Error(message)) }
        onLog(LogDirection.ERR, message)
    }

    private fun resetLinkUi(nextState: ConnectionState) {
        uiState.update {
            it.copy(
                connectionState = nextState,
                activeDirection = DriveDirection.STOP,
                joystickX = 0f,
                joystickY = 0f,
                ultrasonicState = it.ultrasonicState.copy(frontLeftCm = null, frontRightCm = null)
            )
        }
    }
}
