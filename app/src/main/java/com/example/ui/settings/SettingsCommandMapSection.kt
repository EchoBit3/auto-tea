package com.example.ui.settings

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.config.RoverDefaults
import com.example.model.CommandMap

@Composable
internal fun SettingsCommandMapCard(
    commandMap: CommandMap,
    onUpdateCommandMap: ((CommandMap) -> CommandMap) -> Unit,
    onRestoreDefaults: () -> Unit
) {
    val maxLen = RoverDefaults.MAX_COMMAND_TOKEN_LENGTH
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.settings_mapping_section), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            CommandPairRow("Adelante", commandMap.forward, { v -> onUpdateCommandMap { it.copy(forward = v) } }, "Atrás", commandMap.backward, { v -> onUpdateCommandMap { it.copy(backward = v) } }, maxLen)
            CommandPairRow("Izquierda", commandMap.left, { v -> onUpdateCommandMap { it.copy(left = v) } }, "Derecha", commandMap.right, { v -> onUpdateCommandMap { it.copy(right = v) } }, maxLen)
            CommandPairRow("Adelante-Izq", commandMap.forwardLeft, { v -> onUpdateCommandMap { it.copy(forwardLeft = v) } }, "Adelante-Der", commandMap.forwardRight, { v -> onUpdateCommandMap { it.copy(forwardRight = v) } }, maxLen)
            CommandPairRow("Atrás-Izq", commandMap.backwardLeft, { v -> onUpdateCommandMap { it.copy(backwardLeft = v) } }, "Atrás-Der", commandMap.backwardRight, { v -> onUpdateCommandMap { it.copy(backwardRight = v) } }, maxLen)

            OutlinedTextField(
                value = commandMap.stop,
                onValueChange = { v -> onUpdateCommandMap { it.copy(stop = v.take(maxLen)) } },
                label = { Text("Parar automático al soltar") },
                singleLine = true,
                textStyle = MaterialTheme.typography.labelMedium,
                modifier = Modifier.fillMaxWidth()
            )

            CommandPairRow("Claxon ON", commandMap.hornOn, { v -> onUpdateCommandMap { it.copy(hornOn = v) } }, "Claxon OFF", commandMap.hornOff, { v -> onUpdateCommandMap { it.copy(hornOff = v) } }, maxLen)
            CommandPairRow("Balizas ON", commandMap.hazardOn, { v -> onUpdateCommandMap { it.copy(hazardOn = v) } }, "Balizas OFF", commandMap.hazardOff, { v -> onUpdateCommandMap { it.copy(hazardOff = v) } }, maxLen)
            CommandPairRow("Ultrasónicos ON", commandMap.ultrasonicOn, { v -> onUpdateCommandMap { it.copy(ultrasonicOn = v) } }, "Ultrasónicos OFF", commandMap.ultrasonicOff, { v -> onUpdateCommandMap { it.copy(ultrasonicOff = v) } }, maxLen)

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedButton(
                onClick = onRestoreDefaults,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("restore_defaults_btn")
            ) {
                Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_restore_defaults))
            }
        }
    }
}

@Composable
private fun CommandPairRow(
    leftLabel: String,
    leftValue: String,
    onLeftChange: (String) -> Unit,
    rightLabel: String,
    rightValue: String,
    onRightChange: (String) -> Unit,
    maxLength: Int
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = leftValue,
            onValueChange = { onLeftChange(it.take(maxLength)) },
            label = { Text(leftLabel) },
            singleLine = true,
            textStyle = MaterialTheme.typography.labelMedium,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = rightValue,
            onValueChange = { onRightChange(it.take(maxLength)) },
            label = { Text(rightLabel) },
            singleLine = true,
            textStyle = MaterialTheme.typography.labelMedium,
            modifier = Modifier.weight(1f)
        )
    }
}
