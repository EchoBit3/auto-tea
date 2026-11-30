package com.example.ui.cockpit

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ConnectionState
import com.example.viewmodel.RoverUiState

/**
 * Quick-access telemetry bottom sheet triggered by the bottom-center (^) handle.
 * Displays active link details, front ultrasonic readings, recent logs, and Terminal/Link shortcuts.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CockpitTelemetrySheet(
    uiState: RoverUiState,
    onDismiss: () -> Unit,
    onNavigateToConnection: () -> Unit,
    onNavigateToTerminal: () -> Unit,
    onDisconnect: () -> Unit
) {
    val isConnected = uiState.connectionState is ConnectionState.Connected
    val recentLogs = remember(uiState.logs) { uiState.logs.takeLast(5) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "TELEMETRÍA Y ENLACE",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = when (val conn = uiState.connectionState) {
                            is ConnectionState.Connected -> "${conn.protocolBadge} · ${conn.deviceName} (${conn.endpointDetail})"
                            is ConnectionState.Connecting -> "Conectando con ${conn.targetLabel}…"
                            is ConnectionState.Error -> "Error: ${conn.message}"
                            ConnectionState.Disconnected -> "Sin enlace activo (Bluetooth SPP / Wi-Fi)"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val usLeft = uiState.ultrasonicState.frontLeftCm?.let { "$it cm" } ?: "— cm"
                    val usRight = uiState.ultrasonicState.frontRightCm?.let { "$it cm" } ?: "— cm"
                    Text(
                        text = "Sensores frontales → IZQ: $usLeft  |  DER: $usRight",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "TX (${uiState.txPacketCount}): ${uiState.lastTxPayload}   |   RX (${uiState.rxPacketCount}): ${uiState.lastRxPayload}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "ÚLTIMOS LOGS DE TERMINAL (${uiState.logs.size})",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (recentLogs.isEmpty()) {
                        Text(
                            text = "Sin datos recibidos todavía.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    } else {
                        recentLogs.forEach { entry -> MiniLogLine(entry = entry) }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        onDismiss()
                        onNavigateToConnection()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(if (isConnected) "Cambiar enlace" else "Conectar BT / Wi-Fi")
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onNavigateToTerminal()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Ver logs / Terminal")
                }

                if (isConnected) {
                    OutlinedButton(
                        onClick = {
                            onDisconnect()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(stringResource(R.string.action_disconnect))
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
