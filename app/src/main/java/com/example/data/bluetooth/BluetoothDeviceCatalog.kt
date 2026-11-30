package com.example.data.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import com.example.config.RoverDefaults
import com.example.model.BluetoothDeviceItem
import com.example.security.SecurityValidators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class BluetoothConnectionStatus {
    data object Disconnected : BluetoothConnectionStatus()
    data class Connecting(val address: String, val name: String) : BluetoothConnectionStatus()
    data class Connected(val device: BluetoothDeviceItem) : BluetoothConnectionStatus()
    data class Error(val message: String) : BluetoothConnectionStatus()
}

/**
 * Manages paired Classic Bluetooth listings and active discovery scan state.
 */
internal class BluetoothDeviceCatalog(
    private val adapterProvider: () -> BluetoothAdapter?,
    private val permissions: BluetoothPermissionHelper
) {
    private val _pairedDevices = MutableStateFlow<List<BluetoothDeviceItem>>(emptyList())
    val pairedDevices: StateFlow<List<BluetoothDeviceItem>> = _pairedDevices.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<BluetoothDeviceItem>>(emptyList())
    val discoveredDevices: StateFlow<List<BluetoothDeviceItem>> = _discoveredDevices.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    fun setScanning(scanning: Boolean) {
        _isScanning.value = scanning
    }

    fun clearAll() {
        _isScanning.value = false
        _pairedDevices.value = emptyList()
        _discoveredDevices.value = emptyList()
    }

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices() {
        val adapter = adapterProvider() ?: return
        if (!permissions.hasConnectPermission() || !adapter.isEnabled) {
            _pairedDevices.value = emptyList()
            return
        }
        val bonded = runCatching { adapter.bondedDevices }.getOrNull().orEmpty()
        _pairedDevices.value = bonded
            .filter { it.type != BluetoothDevice.DEVICE_TYPE_LE }
            .map { device ->
                BluetoothDeviceItem(
                    name = SecurityValidators.sanitizeDeviceName(device.name),
                    address = device.address ?: RoverDefaults.FALLBACK_BT_MAC,
                    isBonded = true
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery(ensureMonitorRegistered: () -> Unit): Boolean {
        val adapter = adapterProvider() ?: return false
        if (!permissions.hasScanPermission() || !adapter.isEnabled) return false
        ensureMonitorRegistered()
        _discoveredDevices.value = emptyList()
        if (adapter.isDiscovering) runCatching { adapter.cancelDiscovery() }
        val started = runCatching { adapter.startDiscovery() }.getOrDefault(false)
        _isScanning.value = started
        return started
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        val adapter = adapterProvider() ?: return
        if (permissions.hasScanPermission() && adapter.isDiscovering) {
            runCatching { adapter.cancelDiscovery() }
        }
        _isScanning.value = false
    }

    fun upsertDiscovered(item: BluetoothDeviceItem) {
        val current = _discoveredDevices.value
        val existingIndex = current.indexOfFirst { it.address == item.address }
        _discoveredDevices.value = if (existingIndex >= 0) {
            current.toMutableList().apply { set(existingIndex, item) }
        } else {
            current + item
        }
    }
}
