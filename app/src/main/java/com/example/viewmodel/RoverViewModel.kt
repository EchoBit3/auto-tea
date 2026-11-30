package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.bluetooth.BluetoothManager
import com.example.data.settings.SettingsRepository
import com.example.data.wifi.WifiController
import com.example.model.BluetoothDeviceItem
import com.example.model.CockpitVisibilityConfig
import com.example.model.CommandMap
import com.example.model.ControlMode
import com.example.model.ControllerSettings
import com.example.model.LineTerminator
import com.example.model.LogDirection
import com.example.model.TransportType
import com.example.model.WifiConfig
import com.example.model.WifiProfile
import com.example.model.WifiProtocol
import com.example.security.SecurityValidators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Primary ViewModel orchestrating RoverLink UI state across Cockpit, Connection, Terminal,
 * and Settings screens. All heavy logic is delegated to focused controllers under `viewmodel/`.
 */
class RoverViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val bluetoothManager = BluetoothManager(application)
    private val wifiController = WifiController(application)
    private val logManager = TelemetryLogManager()

    private val _uiState = MutableStateFlow(RoverUiState())
    val uiState: StateFlow<RoverUiState> = _uiState.asStateFlow()

    private lateinit var driveSession: DriveSessionController

    private val coordinator = ConnectionCoordinator(
        scope = viewModelScope,
        uiState = _uiState,
        settingsRepository = settingsRepository,
        bluetoothManager = bluetoothManager,
        wifiController = wifiController,
        onLog = ::appendLog,
        onStopDriveLoop = { if (::driveSession.isInitialized) driveSession.cancelRepeatLoop() }
    )

    init {
        driveSession = DriveSessionController(
            scope = viewModelScope,
            uiState = _uiState,
            coordinator = coordinator,
            onLog = ::appendLog
        )
        coordinator.refreshHardwareStatus()
        observeFlows()
        appendLog(LogDirection.SYS, "RoverLink inicializado. Listo para enlazar BT SPP o Wi-Fi.")
    }

    private fun observeFlows() {
        viewModelScope.launch { settingsRepository.settingsFlow.collect { s -> _uiState.update { it.copy(settings = s) } } }
        viewModelScope.launch { settingsRepository.wifiConfigFlow.collect { c -> _uiState.update { it.copy(wifiConfig = c) } } }
        viewModelScope.launch { settingsRepository.wifiProfilesFlow.collect { p -> _uiState.update { it.copy(wifiProfiles = p) } } }
        viewModelScope.launch { bluetoothManager.bluetoothEnabled.collect { e -> _uiState.update { it.copy(bluetoothEnabled = e) } } }
        viewModelScope.launch { bluetoothManager.pairedDevices.collect { d -> _uiState.update { it.copy(pairedBluetoothDevices = d) } } }
        viewModelScope.launch { bluetoothManager.discoveredDevices.collect { d -> _uiState.update { it.copy(discoveredBluetoothDevices = d) } } }
        viewModelScope.launch { bluetoothManager.isScanning.collect { s -> _uiState.update { it.copy(isBluetoothScanning = s) } } }
        viewModelScope.launch { bluetoothManager.incomingMessages.collect(driveSession::handleIncomingData) }
        viewModelScope.launch { wifiController.incomingMessages.collect(driveSession::handleIncomingData) }
        viewModelScope.launch { bluetoothManager.connectionLost.collect { coordinator.handleConnectionLost(TransportType.BLUETOOTH, it) } }
        viewModelScope.launch { wifiController.connectionLost.collect { coordinator.handleConnectionLost(TransportType.WIFI, it) } }
    }

    fun requiredBluetoothPermissions(): Array<String> = coordinator.requiredBluetoothPermissions()
    fun refreshHardwareStatus() = coordinator.refreshHardwareStatus()
    fun toggleBluetoothScan() = coordinator.toggleBluetoothScan()
    fun connectBluetooth(device: BluetoothDeviceItem) = coordinator.connectBluetooth(device)
    fun connectWifi(config: WifiConfig = _uiState.value.wifiConfig) = coordinator.connectWifi(config)
    fun disconnect() = coordinator.disconnect(logMessage = true)
    fun saveCurrentWifiProfile(name: String) = coordinator.saveWifiProfile(name, _uiState.value.wifiConfig)
    fun deleteWifiProfile(profileId: String) = coordinator.deleteWifiProfile(profileId)

    fun onThrottleAxisChanged(throttleY: Float) = driveSession.onThrottleAxisChanged(throttleY)
    fun onSteeringAxisChanged(steerX: Float) = driveSession.onSteeringAxisChanged(steerX)
    fun neutralizeJoysticks() = driveSession.neutralizeJoysticks()
    fun setHornActive(active: Boolean) = driveSession.setHornActive(active)
    fun toggleHazardLights() = driveSession.toggleHazardLights()
    fun toggleUltrasonicSensors() = driveSession.toggleUltrasonicSensors()

    fun updateWifiConfigDraft(
        host: String = _uiState.value.wifiConfig.host,
        port: Int = _uiState.value.wifiConfig.port,
        protocol: WifiProtocol = _uiState.value.wifiConfig.protocol,
        httpPathTemplate: String = _uiState.value.wifiConfig.httpPathTemplate
    ) {
        _uiState.update { it.copy(wifiConfig = WifiConfig(host, port, protocol, httpPathTemplate)) }
    }

    fun selectWifiProtocol(protocol: WifiProtocol) {
        val current = _uiState.value.wifiConfig
        val nextPort = if (current.port == current.protocol.defaultPort) protocol.defaultPort else current.port
        updateWifiConfigDraft(protocol = protocol, port = nextPort)
    }

    fun applyWifiProfile(profile: WifiProfile) =
        updateWifiConfigDraft(profile.host, profile.port, profile.protocol, profile.httpPathTemplate)

    fun sendManualTerminalCommand(rawText: String, terminator: LineTerminator) {
        val sanitized = SecurityValidators.sanitizeManualPayload(rawText)
        if (sanitized.isEmpty()) return
        coordinator.transmit(sanitized, sanitized + terminator.suffix, recordInLog = true)
    }

    fun clearLogs() = _uiState.update { it.copy(logs = emptyList()) }

    fun selectControlMode(mode: ControlMode) {
        updateSettings { current ->
            current.copy(
                controlMode = mode,
                visibility = current.visibility.copy(showCommandAndTerminal = mode == ControlMode.ADVANCED)
            )
        }
    }

    fun updateSettings(transform: (ControllerSettings) -> ControllerSettings) {
        val updated = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = updated) }
        viewModelScope.launch { settingsRepository.updateSettings(updated) }
    }

    fun updateVisibility(transform: (CockpitVisibilityConfig) -> CockpitVisibilityConfig) =
        updateSettings { it.copy(visibility = transform(it.visibility)) }

    fun updateCommandMap(transform: (CommandMap) -> CommandMap) =
        updateSettings { current ->
            current.copy(commandMap = DriveAxisController.sanitizeCommandMap(transform(current.commandMap)))
        }

    fun restoreDefaultCommandMap() {
        updateSettings { it.copy(commandMap = CommandMap()) }
        appendLog(LogDirection.SYS, "Mapa de comandos restaurado al estándar.")
    }

    fun restoreAllDefaults() {
        updateSettings { ControllerSettings() }
        appendLog(LogDirection.SYS, "Configuración restablecida a valores predeterminados.")
    }

    private fun appendLog(direction: LogDirection, payload: String) {
        _uiState.update { state -> state.copy(logs = logManager.append(state.logs, direction, payload)) }
    }

    override fun onCleared() {
        super.onCleared()
        driveSession.cancelRepeatLoop()
        bluetoothManager.release()
        wifiController.disconnect()
    }
}
