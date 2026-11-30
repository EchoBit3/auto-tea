package com.example.ui.connection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BluetoothDeviceItem
import com.example.viewmodel.RoverUiState

/**
 * Emits Bluetooth Classic permission, radio-state, paired-device, and live-discovery items
 * inside the Connection screen's [LazyListScope].
 */
internal fun LazyListScope.bluetoothConnectionItems(
    uiState: RoverUiState,
    onRequestPermissions: () -> Unit,
    onRequestEnableBluetooth: () -> Unit,
    onRefreshHardware: () -> Unit,
    onToggleBluetoothScan: () -> Unit,
    onConnectBluetooth: (BluetoothDeviceItem) -> Unit,
    onDisconnect: () -> Unit
) {
    if (!uiState.bluetoothSupported) {
        item(key = "bt_unsupported") {
            InfoBannerCard(
                icon = Icons.Filled.BluetoothDisabled,
                title = "Bluetooth no disponible",
                description = stringResource(R.string.conn_bt_unavailable)
            )
        }
        return
    }

    if (!uiState.hasBluetoothPermissions) {
        item(key = "bt_permission") {
            ActionBannerCard(
                icon = Icons.Filled.Security,
                title = stringResource(R.string.conn_bt_permission_title),
                description = stringResource(R.string.conn_bt_permission_desc),
                actionLabel = stringResource(R.string.conn_bt_grant_btn),
                testTag = "grant_bt_permissions_btn",
                onAction = onRequestPermissions
            )
        }
        return
    }

    if (!uiState.bluetoothEnabled) {
        item(key = "bt_disabled") {
            ActionBannerCard(
                icon = Icons.Filled.BluetoothDisabled,
                title = stringResource(R.string.conn_bt_disabled_title),
                description = stringResource(R.string.conn_bt_disabled_desc),
                actionLabel = stringResource(R.string.conn_bt_enable_btn),
                testTag = "enable_bt_btn",
                onAction = onRequestEnableBluetooth
            )
        }
        return
    }

    item(key = "bt_paired_header") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.conn_bt_paired_section),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onRefreshHardware, modifier = Modifier.testTag("bt_refresh_btn")) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh_bt),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
                OutlinedButton(
                    onClick = onToggleBluetoothScan,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("bt_scan_btn")
                ) {
                    if (uiState.isBluetoothScanning) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.conn_bt_scan_stop))
                    } else {
                        Icon(Icons.Filled.BluetoothSearching, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.conn_bt_scan_start))
                    }
                }
            }
        }
    }

    if (uiState.pairedBluetoothDevices.isEmpty()) {
        item(key = "bt_empty_paired") {
            InfoBannerCard(
                icon = Icons.Filled.Bluetooth,
                title = "Sin dispositivos vinculados",
                description = stringResource(R.string.conn_bt_empty_paired)
            )
        }
    } else {
        items(items = uiState.pairedBluetoothDevices, key = { "paired_${it.address}" }) { device ->
            BluetoothDeviceCard(device, uiState.connectionState, { onConnectBluetooth(device) }, onDisconnect)
        }
    }

    if (uiState.discoveredBluetoothDevices.isNotEmpty() || uiState.isBluetoothScanning) {
        item(key = "bt_discovered_header") {
            Text(
                text = stringResource(R.string.conn_bt_discovered_section),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        items(items = uiState.discoveredBluetoothDevices, key = { "found_${it.address}" }) { device ->
            BluetoothDeviceCard(device, uiState.connectionState, { onConnectBluetooth(device) }, onDisconnect)
        }
    }
}
