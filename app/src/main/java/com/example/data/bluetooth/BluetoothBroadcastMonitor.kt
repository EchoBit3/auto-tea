package com.example.data.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import com.example.config.RoverDefaults
import com.example.model.BluetoothDeviceItem
import com.example.security.SecurityValidators

/**
 * Registers and handles Android system broadcasts for Bluetooth radio power state,
 * Classic device discovery, bonding updates, and unexpected ACL disconnections.
 */
internal class BluetoothBroadcastMonitor(
    private val appContext: Context,
    private val permissions: BluetoothPermissionHelper,
    private val onAdapterStateChanged: (enabled: Boolean, turningOff: Boolean) -> Unit,
    private val onDiscoveryStateChanged: (scanning: Boolean) -> Unit,
    private val onDeviceDiscovered: (BluetoothDeviceItem) -> Unit,
    private val onBondStateChanged: () -> Unit,
    private val onAclDisconnected: (address: String) -> Unit
) {

    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    val enabled = state == BluetoothAdapter.STATE_ON
                    val turningOff = state == BluetoothAdapter.STATE_OFF || state == BluetoothAdapter.STATE_TURNING_OFF
                    onAdapterStateChanged(enabled, turningOff)
                }

                BluetoothAdapter.ACTION_DISCOVERY_STARTED -> onDiscoveryStateChanged(true)
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> onDiscoveryStateChanged(false)

                BluetoothDevice.ACTION_FOUND -> {
                    val device = extractDevice(intent) ?: return
                    if (!permissions.hasConnectPermission()) return
                    // Ignore BLE-only beacons because RoverLink uses Classic SPP/RFCOMM
                    if (device.type == BluetoothDevice.DEVICE_TYPE_LE) return

                    val address = device.address ?: return
                    if (!SecurityValidators.isValidBluetoothMac(address)) return
                    val name = SecurityValidators.sanitizeDeviceName(
                        rawName = device.name,
                        fallback = RoverDefaults.DISCOVERED_BT_DEVICE_NAME
                    )
                    onDeviceDiscovered(
                        BluetoothDeviceItem(
                            name = name,
                            address = address,
                            isBonded = device.bondState == BluetoothDevice.BOND_BONDED
                        )
                    )
                }

                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> onBondStateChanged()

                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    val address = extractDevice(intent)?.address ?: return
                    onAclDisconnected(address)
                }
            }
        }
    }

    fun registerIfNeeded() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appContext.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            appContext.registerReceiver(receiver, filter)
        }
        registered = true
    }

    fun unregister() {
        if (!registered) return
        runCatching { appContext.unregisterReceiver(receiver) }
        registered = false
    }

    private fun extractDevice(intent: Intent): BluetoothDevice? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
}
