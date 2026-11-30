package com.example.ui.connection

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.BluetoothDeviceItem
import com.example.model.TransportType
import com.example.model.WifiConfig
import com.example.model.WifiProfile
import com.example.model.WifiProtocol
import com.example.viewmodel.RoverUiState

/**
 * Hardware connection manager supporting Classic Bluetooth (SPP) discovery/linking and
 * Wi-Fi (TCP / UDP / HTTP) configuration with saved profiles.
 */
@Composable
fun ConnectionScreen(
    uiState: RoverUiState,
    requiredBtPermissions: Array<String>,
    onRefreshHardware: () -> Unit,
    onToggleBluetoothScan: () -> Unit,
    onConnectBluetooth: (BluetoothDeviceItem) -> Unit,
    onSelectWifiProtocol: (WifiProtocol) -> Unit,
    onUpdateWifiDraft: (host: String, port: Int, httpPath: String) -> Unit,
    onConnectWifi: (WifiConfig) -> Unit,
    onSaveWifiProfile: (String) -> Unit,
    onApplyWifiProfile: (WifiProfile) -> Unit,
    onDeleteWifiProfile: (String) -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableStateOf(TransportType.BLUETOOTH) }
    var hostInput by rememberSaveable(uiState.wifiConfig.host) { mutableStateOf(uiState.wifiConfig.host) }
    var portInput by rememberSaveable(uiState.wifiConfig.port) { mutableStateOf(uiState.wifiConfig.port.toString()) }
    var httpPathInput by rememberSaveable(uiState.wifiConfig.httpPathTemplate) { mutableStateOf(uiState.wifiConfig.httpPathTemplate) }
    var profileNameInput by rememberSaveable { mutableStateOf("") }

    val btPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        onRefreshHardware()
    }
    val enableBtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        onRefreshHardware()
    }

    LaunchedEffect(Unit) { onRefreshHardware() }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "hero_banner") {
            RoverHardwareHeroBanner(uiState.connectionState, onDisconnect)
        }
        item(key = "transport_switcher") {
            TransportSegmentedSelector(
                selected = selectedTab,
                onSelect = {
                    selectedTab = it
                    onRefreshHardware()
                }
            )
        }

        if (selectedTab == TransportType.BLUETOOTH) {
            bluetoothConnectionItems(
                uiState = uiState,
                onRequestPermissions = { btPermissionLauncher.launch(requiredBtPermissions) },
                onRequestEnableBluetooth = { enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) },
                onRefreshHardware = onRefreshHardware,
                onToggleBluetoothScan = onToggleBluetoothScan,
                onConnectBluetooth = onConnectBluetooth,
                onDisconnect = onDisconnect
            )
        } else {
            item(key = "wifi_config_card") {
                WifiConfigCard(
                    uiState = uiState,
                    hostInput = hostInput,
                    portInput = portInput,
                    httpPathInput = httpPathInput,
                    profileNameInput = profileNameInput,
                    onHostChange = {
                        hostInput = it
                        onUpdateWifiDraft(it, portInput.toIntOrNull() ?: uiState.wifiConfig.port, httpPathInput)
                    },
                    onPortChange = { value ->
                        val digits = value.filter { it.isDigit() }.take(5)
                        portInput = digits
                        digits.toIntOrNull()?.let { parsed -> onUpdateWifiDraft(hostInput, parsed, httpPathInput) }
                    },
                    onHttpPathChange = {
                        httpPathInput = it
                        onUpdateWifiDraft(hostInput, portInput.toIntOrNull() ?: uiState.wifiConfig.port, it)
                    },
                    onProfileNameChange = { profileNameInput = it },
                    onSelectWifiProtocol = onSelectWifiProtocol,
                    onConnectWifi = onConnectWifi,
                    onSaveWifiProfile = { cfg, name ->
                        onUpdateWifiDraft(cfg.host, cfg.port, cfg.httpPathTemplate)
                        onSaveWifiProfile(name)
                        profileNameInput = ""
                    },
                    onDisconnect = onDisconnect
                )
            }

            if (uiState.wifiProfiles.isNotEmpty()) {
                item(key = "wifi_profiles_header") {
                    Text(
                        text = stringResource(R.string.conn_wifi_saved_profiles),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(items = uiState.wifiProfiles, key = { it.id }) { profile ->
                    WifiProfileCard(
                        profile = profile,
                        onSelectAndConnect = {
                            onApplyWifiProfile(profile)
                            onConnectWifi(WifiConfig(profile.host, profile.port, profile.protocol, profile.httpPathTemplate))
                        },
                        onDelete = { onDeleteWifiProfile(profile.id) }
                    )
                }
            }
        }
    }
}
