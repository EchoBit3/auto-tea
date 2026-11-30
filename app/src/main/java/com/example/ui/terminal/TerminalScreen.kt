package com.example.ui.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.example.model.LineTerminator
import com.example.model.LogDirection
import com.example.viewmodel.RoverUiState

/**
 * Two-pane landscape Serial / Wi-Fi monitor pairing a spacious live log stream on the left
 * with raw TX input, framing options, and quick hardware macros on the right.
 */
@Composable
fun TerminalScreen(
    uiState: RoverUiState,
    onSendRawCommand: (String, LineTerminator) -> Unit,
    onToggleReceiveIncoming: (Boolean) -> Unit,
    onClearLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var selectedFilter by rememberSaveable { mutableStateOf(TerminalLogFilter.ALL) }
    var hexMode by rememberSaveable { mutableStateOf(false) }
    var autoScroll by rememberSaveable { mutableStateOf(true) }
    var copiedNotice by remember { mutableStateOf(false) }
    var commandInput by rememberSaveable { mutableStateOf("") }
    var manualTerminator by rememberSaveable { mutableStateOf(uiState.settings.lineTerminator) }

    val rxLogsCount by remember(uiState.logs) { derivedStateOf { uiState.logs.count { it.direction == LogDirection.RX } } }
    val txLogsCount by remember(uiState.logs) { derivedStateOf { uiState.logs.count { it.direction == LogDirection.TX } } }
    val filteredLogs by remember(uiState.logs, selectedFilter) {
        derivedStateOf {
            when (selectedFilter) {
                TerminalLogFilter.ALL -> uiState.logs
                TerminalLogFilter.RX -> uiState.logs.filter { it.direction == LogDirection.RX }
                TerminalLogFilter.TX -> uiState.logs.filter { it.direction == LogDirection.TX }
                TerminalLogFilter.SYS -> uiState.logs.filter { it.direction == LogDirection.SYS || it.direction == LogDirection.ERR }
            }
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(filteredLogs.size, autoScroll) {
        if (autoScroll && filteredLogs.isNotEmpty()) listState.animateScrollToItem(filteredLogs.lastIndex)
    }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TerminalConsolePane(
            totalLogsCount = uiState.logs.size,
            rxLogsCount = rxLogsCount,
            txLogsCount = txLogsCount,
            filteredLogs = filteredLogs,
            selectedFilter = selectedFilter,
            hexMode = hexMode,
            autoScroll = autoScroll,
            copiedNotice = copiedNotice,
            receiveIncomingData = uiState.settings.receiveIncomingData,
            listState = listState,
            onSelectFilter = { selectedFilter = it },
            onToggleHex = { hexMode = !hexMode },
            onToggleAutoScroll = { autoScroll = !autoScroll },
            onCopyLogs = {
                val export = filteredLogs.joinToString("\n") { "[${it.timestamp}] ${it.direction.name}: ${it.payload}" }
                if (export.isNotEmpty()) {
                    clipboard.setText(AnnotatedString(export))
                    copiedNotice = true
                }
            },
            onClearLogs = {
                copiedNotice = false
                onClearLogs()
            },
            onResumeRx = { onToggleReceiveIncoming(true) },
            modifier = Modifier.weight(0.68f).fillMaxHeight()
        )

        TerminalControlPane(
            rxPacketCount = uiState.rxPacketCount,
            txPacketCount = uiState.txPacketCount,
            receiveIncomingData = uiState.settings.receiveIncomingData,
            commandInput = commandInput,
            manualTerminator = manualTerminator,
            commandMap = uiState.settings.commandMap,
            onToggleReceiveIncoming = onToggleReceiveIncoming,
            onCommandInputChange = { commandInput = it },
            onSelectTerminator = { manualTerminator = it },
            onSendCommand = {
                if (commandInput.isNotEmpty()) {
                    onSendRawCommand(commandInput, manualTerminator)
                    commandInput = ""
                }
            },
            onSendQuickMacro = { onSendRawCommand(it, manualTerminator) },
            modifier = Modifier.weight(0.32f).fillMaxHeight()
        )
    }
}
