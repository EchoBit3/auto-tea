package com.example.ui.connection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.config.RoverDefaults
import com.example.model.ConnectionState
import com.example.model.TransportType
import com.example.model.WifiConfig
import com.example.model.WifiProtocol
import com.example.security.SecurityValidators
import com.example.viewmodel.RoverUiState

/**
 * Wi-Fi configuration form supporting TCP, UDP, and HTTP links with real-time target validation
 * via [SecurityValidators] before enabling connect or profile save actions.
 */
@Composable
internal fun WifiConfigCard(
    uiState: RoverUiState,
    hostInput: String,
    portInput: String,
    httpPathInput: String,
    profileNameInput: String,
    onHostChange: (String) -> Unit,
    onPortChange: (String) -> Unit,
    onHttpPathChange: (String) -> Unit,
    onProfileNameChange: (String) -> Unit,
    onSelectWifiProtocol: (WifiProtocol) -> Unit,
    onConnectWifi: (WifiConfig) -> Unit,
    onSaveWifiProfile: (WifiConfig, String) -> Unit,
    onDisconnect: () -> Unit
) {
    val parsedPort = portInput.toIntOrNull() ?: -1
    val wifiValidation = SecurityValidators.validateWifiTarget(hostInput, parsedPort, httpPathInput)
    val validationError = wifiValidation.exceptionOrNull()?.message
    val isConnectingWifi = uiState.connectionState is ConnectionState.Connecting &&
        uiState.connectionState.transport == TransportType.WIFI
    val isConnectedWifi = uiState.connectionState is ConnectionState.Connected &&
        uiState.connectionState.transport == TransportType.WIFI

    fun buildConfig(): WifiConfig = WifiConfig(
        host = hostInput.trim(),
        port = portInput.toIntOrNull() ?: uiState.wifiConfig.protocol.defaultPort,
        protocol = uiState.wifiConfig.protocol,
        httpPathTemplate = httpPathInput.trim().ifEmpty { RoverDefaults.DEFAULT_HTTP_PATH_TEMPLATE }
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            WifiProtocolHeader(isWifiActive = uiState.isWifiActive)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WifiProtocol.entries.forEach { proto ->
                    FilterChip(
                        selected = uiState.wifiConfig.protocol == proto,
                        onClick = { onSelectWifiProtocol(proto) },
                        label = { Text(proto.label, style = MaterialTheme.typography.labelLarge) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.weight(1f).testTag("wifi_proto_${proto.name.lowercase()}")
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = hostInput,
                    onValueChange = onHostChange,
                    label = { Text(stringResource(R.string.conn_wifi_host_label)) },
                    isError = hostInput.isNotBlank() && validationError != null && parsedPort in RoverDefaults.MIN_PORT..RoverDefaults.MAX_PORT,
                    singleLine = true,
                    modifier = Modifier.weight(1.7f).testTag("wifi_host_input")
                )
                OutlinedTextField(
                    value = portInput,
                    onValueChange = onPortChange,
                    label = { Text(stringResource(R.string.conn_wifi_port_label)) },
                    isError = portInput.isNotBlank() && parsedPort !in RoverDefaults.MIN_PORT..RoverDefaults.MAX_PORT,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f).testTag("wifi_port_input")
                )
            }

            if (uiState.wifiConfig.protocol == WifiProtocol.HTTP) {
                OutlinedTextField(
                    value = httpPathInput,
                    onValueChange = onHttpPathChange,
                    label = { Text(stringResource(R.string.conn_wifi_path_label)) },
                    isError = SecurityValidators.validateHttpPathTemplate(httpPathInput).isFailure,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wifi_http_path_input")
                )
            }

            if (validationError != null && hostInput.isNotBlank()) {
                Text(
                    text = validationError,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("wifi_validation_error")
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { onConnectWifi(buildConfig()) },
                    enabled = !isConnectingWifi && wifiValidation.isSuccess,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("wifi_connect_btn")
                ) {
                    if (isConnectingWifi) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (isConnectedWifi) "Reconectar Wi-Fi" else "Conectar Wi-Fi", style = MaterialTheme.typography.labelLarge)
                }

                if (isConnectedWifi) {
                    OutlinedButton(
                        onClick = onDisconnect,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.height(48.dp).testTag("wifi_disconnect_btn")
                    ) {
                        Icon(Icons.Filled.LinkOff, contentDescription = stringResource(R.string.action_disconnect), modifier = Modifier.size(18.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = profileNameInput,
                    onValueChange = onProfileNameChange,
                    label = { Text(stringResource(R.string.conn_wifi_profile_name_label)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("wifi_profile_name_input")
                )
                OutlinedButton(
                    onClick = { onSaveWifiProfile(buildConfig(), profileNameInput) },
                    enabled = profileNameInput.isNotBlank() && wifiValidation.isSuccess,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(54.dp).testTag("wifi_save_profile_btn")
                ) {
                    Icon(Icons.Filled.BookmarkAdd, contentDescription = stringResource(R.string.conn_wifi_save_profile), modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}
