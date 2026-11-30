package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CockpitVisibilityConfig
import com.example.model.ControllerSettings
import com.example.model.LineTerminator

@Composable
internal fun SettingsVisibilityCard(
    settings: ControllerSettings,
    onUpdateVisibility: ((CockpitVisibilityConfig) -> CockpitVisibilityConfig) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.settings_visibility_section), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)

            SettingToggleWithHintRow(
                label = stringResource(R.string.settings_show_hazard),
                hint = "Muestra el botón de balizas (${settings.commandMap.hazardOn}/${settings.commandMap.hazardOff}) arriba a la izquierda.",
                checked = settings.visibility.showHazardButton,
                onCheckedChange = { enabled -> onUpdateVisibility { it.copy(showHazardButton = enabled) } },
                testTag = "switch_show_hazard"
            )

            SettingToggleWithHintRow(
                label = stringResource(R.string.settings_show_terminal_shortcut),
                hint = "Muestra la cápsula de comando activo (⇄ S) y el icono de Terminal (</>) en cabina. Siempre accesible en (^).",
                checked = settings.visibility.showCommandAndTerminal,
                onCheckedChange = { enabled -> onUpdateVisibility { it.copy(showCommandAndTerminal = enabled) } },
                testTag = "switch_show_terminal_shortcut"
            )
        }
    }
}

@Composable
internal fun SettingsBehaviorCard(
    settings: ControllerSettings,
    onUpdateSettings: ((ControllerSettings) -> ControllerSettings) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.settings_behavior_section), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.settings_repeat_label), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0L to "Off", 50L to "50 ms", 100L to "100 ms", 200L to "200 ms").forEach { (interval, label) ->
                        FilterChip(
                            selected = settings.repeatIntervalMs == interval,
                            onClick = { onUpdateSettings { it.copy(repeatIntervalMs = interval) } },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.settings_terminator_label), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LineTerminator.entries.forEach { term ->
                        FilterChip(
                            selected = settings.lineTerminator == term,
                            onClick = { onUpdateSettings { it.copy(lineTerminator = term) } },
                            label = { Text(term.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            SettingToggleRow(
                label = stringResource(R.string.settings_haptic_label),
                checked = settings.hapticFeedbackEnabled,
                onCheckedChange = { enabled -> onUpdateSettings { it.copy(hapticFeedbackEnabled = enabled) } },
                testTag = "switch_haptic"
            )
            SettingToggleRow(
                label = stringResource(R.string.settings_keep_screen_on),
                checked = settings.keepScreenOn,
                onCheckedChange = { enabled -> onUpdateSettings { it.copy(keepScreenOn = enabled) } },
                testTag = "switch_keep_screen_on"
            )
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, testTag: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(testTag))
    }
}

@Composable
private fun SettingToggleWithHintRow(label: String, hint: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, testTag: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange, modifier = Modifier.testTag(testTag))
    }
}
