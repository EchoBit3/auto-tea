package com.example.ui.terminal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CommandMap
import com.example.model.LineTerminator

/**
 * Right command panel of the landscape Terminal screen containing RX/TX counters,
 * incoming reception toggle, raw command input, line terminator chips, and hardware macros.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TerminalControlPane(
    rxPacketCount: Int,
    txPacketCount: Int,
    receiveIncomingData: Boolean,
    commandInput: String,
    manualTerminator: LineTerminator,
    commandMap: CommandMap,
    onToggleReceiveIncoming: (Boolean) -> Unit,
    onCommandInputChange: (String) -> Unit,
    onSelectTerminator: (LineTerminator) -> Unit,
    onSendCommand: () -> Unit,
    onSendQuickMacro: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "RX: $rxPacketCount  ·  TX: $txPacketCount",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (receiveIncomingData) "Escuchando RX" else "RX pausado",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { onToggleReceiveIncoming(!receiveIncomingData) },
                    modifier = Modifier.testTag("terminal_rx_pause_toggle")
                ) {
                    Icon(
                        imageVector = if (receiveIncomingData) Icons.Filled.PauseCircleOutline else Icons.Filled.PlayCircleOutline,
                        contentDescription = "Pausar o reanudar datos entrantes",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = commandInput,
                    onValueChange = onCommandInputChange,
                    placeholder = { Text("Cmd (ej. F, M, AT)", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f).testTag("terminal_command_input")
                )
                Button(
                    onClick = onSendCommand,
                    enabled = commandInput.isNotEmpty(),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(50.dp).testTag("terminal_send_btn")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.terminal_send), modifier = Modifier.size(18.dp))
                }
            }

            Text("Terminador", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LineTerminator.entries.forEach { term ->
                    FilterChip(
                        selected = manualTerminator == term,
                        onClick = { onSelectTerminator(term) },
                        label = { Text(term.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Text("Envío rápido", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val quickMacros = listOf(
                commandMap.forward,
                commandMap.backward,
                commandMap.left,
                commandMap.right,
                commandMap.stop,
                commandMap.hornOn,
                commandMap.ultrasonicOn,
                "AT"
            ).distinct()

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                quickMacros.forEach { cmd ->
                    SuggestionChip(
                        onClick = { onSendQuickMacro(cmd) },
                        label = { Text(cmd, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }
        }
    }
}
