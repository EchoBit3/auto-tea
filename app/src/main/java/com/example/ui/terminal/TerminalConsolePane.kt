package com.example.ui.terminal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.TelemetryLogEntry

/**
 * Left console pane of the landscape Terminal screen showing filter chips, HEX/Auto toggles,
 * clipboard export, clear button, RX-paused warning banner, and live scrolling log stream.
 */
@Composable
internal fun TerminalConsolePane(
    totalLogsCount: Int,
    rxLogsCount: Int,
    txLogsCount: Int,
    filteredLogs: List<TelemetryLogEntry>,
    selectedFilter: TerminalLogFilter,
    hexMode: Boolean,
    autoScroll: Boolean,
    copiedNotice: Boolean,
    receiveIncomingData: Boolean,
    listState: LazyListState,
    onSelectFilter: (TerminalLogFilter) -> Unit,
    onToggleHex: () -> Unit,
    onToggleAutoScroll: () -> Unit,
    onCopyLogs: () -> Unit,
    onClearLogs: () -> Unit,
    onResumeRx: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    TerminalLogFilter.ALL to "${stringResource(R.string.terminal_filter_all)} ($totalLogsCount)",
                    TerminalLogFilter.RX to "RX ($rxLogsCount)",
                    TerminalLogFilter.TX to "TX ($txLogsCount)",
                    TerminalLogFilter.SYS to stringResource(R.string.terminal_filter_sys)
                ).forEach { (filter, label) ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { onSelectFilter(filter) },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("terminal_filter_${filter.name.lowercase()}")
                    )
                }
                FilterChip(
                    selected = hexMode,
                    onClick = onToggleHex,
                    label = { Text("HEX", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.secondary
                    ),
                    modifier = Modifier.testTag("terminal_hex_toggle")
                )
                FilterChip(
                    selected = autoScroll,
                    onClick = onToggleAutoScroll,
                    label = { Text("Auto", style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.tertiary
                    )
                )
            }

            IconButton(onClick = onCopyLogs, enabled = filteredLogs.isNotEmpty(), modifier = Modifier.testTag("terminal_copy_btn")) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = "Copiar logs",
                    tint = if (copiedNotice) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onClearLogs, modifier = Modifier.testTag("terminal_clear_btn")) {
                Icon(
                    imageVector = Icons.Filled.DeleteSweep,
                    contentDescription = stringResource(R.string.terminal_clear),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        if (!receiveIncomingData) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Recepción de datos entrantes (RX) pausada",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onResumeRx) { Text("Reanudar RX", color = MaterialTheme.colorScheme.primary) }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth().weight(1f).testTag("terminal_log_console")
        ) {
            if (filteredLogs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (selectedFilter == TerminalLogFilter.RX) {
                            "Sin datos entrantes (RX) todavía. Cuando tu Arduino/ESP32 envíe lecturas o texto por Serial/Wi-Fi, aparecerán aquí al instante."
                        } else {
                            stringResource(R.string.terminal_empty)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(items = filteredLogs, key = { it.id }) { entry ->
                        TerminalLogRow(entry = entry, hexMode = hexMode)
                    }
                }
            }
        }
    }
}
