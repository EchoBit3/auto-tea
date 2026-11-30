package com.example.data.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager as AndroidBluetoothManager
import android.content.Context
import com.example.config.RoverDefaults
import com.example.model.BluetoothDeviceItem
import com.example.security.SecurityValidators
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * Coordinates Classic Bluetooth (SPP / RFCOMM) lifecycle, delegating device discovery to
 * [BluetoothDeviceCatalog], broadcasts to [BluetoothBroadcastMonitor], and I/O to [BluetoothRfcommSession].
 */
class BluetoothManager(context: Context) {

    private val appContext: Context = context.applicationContext
    private val systemBluetoothManager: AndroidBluetoothManager? =
        appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? AndroidBluetoothManager

    val bluetoothAdapter: BluetoothAdapter?
        get() = systemBluetoothManager?.adapter

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val permissions = BluetoothPermissionHelper(appContext)
    private val catalog = BluetoothDeviceCatalog({ bluetoothAdapter }, permissions)

    private val _bluetoothEnabled = MutableStateFlow(bluetoothAdapter?.isEnabled == true)
    val bluetoothEnabled: StateFlow<Boolean> = _bluetoothEnabled.asStateFlow()

    val pairedDevices: StateFlow<List<BluetoothDeviceItem>> = catalog.pairedDevices
    val discoveredDevices: StateFlow<List<BluetoothDeviceItem>> = catalog.discoveredDevices
    val isScanning: StateFlow<Boolean> = catalog.isScanning

    private val _connectionStatus =
        MutableStateFlow<BluetoothConnectionStatus>(BluetoothConnectionStatus.Disconnected)
    val connectionStatus: StateFlow<BluetoothConnectionStatus> = _connectionStatus.asStateFlow()

    private val _incomingMessages = MutableSharedFlow<String>(
        extraBufferCapacity = RoverDefaults.INCOMING_FLOW_BUFFER_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val incomingMessages: SharedFlow<String> = _incomingMessages.asSharedFlow()

    private val _connectionLost = MutableSharedFlow<String>(
        extraBufferCapacity = RoverDefaults.CONNECTION_LOST_BUFFER_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val connectionLost: SharedFlow<String> = _connectionLost.asSharedFlow()

    private val rfcommSession = BluetoothRfcommSession(
        scope = scope,
        onIncomingMessage = { _incomingMessages.tryEmit(it) },
        onSessionLost = { reason ->
            _connectionStatus.value = BluetoothConnectionStatus.Disconnected
            _connectionLost.tryEmit(reason)
        }
    )

    private val broadcastMonitor = BluetoothBroadcastMonitor(
        appContext = appContext,
        permissions = permissions,
        onAdapterStateChanged = { enabled, turningOff ->
            _bluetoothEnabled.value = enabled
            if (enabled) {
                catalog.refreshPairedDevices()
            } else if (turningOff) {
                catalog.clearAll()
                if (rfcommSession.isConnected()) {
                    disconnect()
                    _connectionLost.tryEmit("Bluetooth fue desactivado en el dispositivo")
                }
            }
        },
        onDiscoveryStateChanged = { scanning -> catalog.setScanning(scanning) },
        onDeviceDiscovered = { item -> catalog.upsertDiscovered(item) },
        onBondStateChanged = { catalog.refreshPairedDevices() },
        onAclDisconnected = { address ->
            if (address == rfcommSession.connectedAddress) {
                disconnect()
                _connectionLost.tryEmit("Enlace Bluetooth cerrado por el dispositivo remoto")
            }
        }
    )

    init {
        broadcastMonitor.registerIfNeeded()
        if (hasConnectPermission() && isBluetoothEnabled()) catalog.refreshPairedDevices()
    }

    fun isBluetoothSupported(): Boolean = bluetoothAdapter != null

    fun isBluetoothEnabled(): Boolean {
        val enabled = bluetoothAdapter?.isEnabled == true
        _bluetoothEnabled.value = enabled
        return enabled
    }

    fun requiredPermissions(): Array<String> = permissions.requiredPermissions()
    fun hasConnectPermission(): Boolean = permissions.hasConnectPermission()
    fun hasScanPermission(): Boolean = permissions.hasScanPermission()
    fun refreshPairedDevices() = catalog.refreshPairedDevices()
    fun startDiscovery(): Boolean = catalog.startDiscovery { broadcastMonitor.registerIfNeeded() }
    fun stopDiscovery() = catalog.stopDiscovery()

    @SuppressLint("MissingPermission")
    suspend fun connect(address: String): Result<BluetoothDeviceItem> = withContext(Dispatchers.IO) {
        val adapter = validateReadyAdapter().getOrElse { return@withContext Result.failure(it) }
        if (!SecurityValidators.isValidBluetoothMac(address) || !BluetoothAdapter.checkBluetoothAddress(address)) {
            return@withContext Result.failure(IllegalArgumentException("Dirección MAC Bluetooth inválida"))
        }
        val remoteDevice = runCatching { adapter.getRemoteDevice(address) }
            .getOrElse { return@withContext Result.failure(it) }
        connect(remoteDevice)
    }

    @SuppressLint("MissingPermission")
    suspend fun connect(device: BluetoothDevice): Result<BluetoothDeviceItem> = withContext(Dispatchers.IO) {
        validateReadyAdapter().getOrElse { return@withContext Result.failure(it) }

        val displayName = SecurityValidators.sanitizeDeviceName(device.name)
        disconnect()
        stopDiscovery()
        _connectionStatus.value = BluetoothConnectionStatus.Connecting(device.address, displayName)

        rfcommSession.open(device).onFailure { error ->
            _connectionStatus.value = BluetoothConnectionStatus.Error(
                error.message ?: "No se pudo conectar a $displayName"
            )
            return@withContext Result.failure(error)
        }

        val info = BluetoothDeviceItem(
            name = displayName,
            address = device.address,
            isBonded = device.bondState == BluetoothDevice.BOND_BONDED
        )
        _connectionStatus.value = BluetoothConnectionStatus.Connected(info)
        Result.success(info)
    }

    suspend fun send(payload: String): Result<Unit> =
        rfcommSession.sendBytes(payload.toByteArray(Charsets.UTF_8))

    fun disconnect() {
        rfcommSession.close()
        _connectionStatus.value = BluetoothConnectionStatus.Disconnected
    }

    fun release() {
        stopDiscovery()
        disconnect()
        broadcastMonitor.unregister()
        scope.cancel()
    }

    private fun validateReadyAdapter(): Result<BluetoothAdapter> {
        val adapter = bluetoothAdapter
            ?: return Result.failure(IllegalStateException("Hardware Bluetooth no disponible"))
        if (!hasConnectPermission()) {
            return Result.failure(SecurityException("Falta permiso BLUETOOTH_CONNECT"))
        }
        if (!adapter.isEnabled) {
            return Result.failure(IllegalStateException("Bluetooth está desactivado"))
        }
        return Result.success(adapter)
    }
}
