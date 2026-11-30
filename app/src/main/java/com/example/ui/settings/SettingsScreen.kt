package com.example.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CockpitVisibilityConfig
import com.example.model.CommandMap
import com.example.model.ControllerSettings

/**
 * Full settings and command-mapping screen organized into modular cards:
 * cockpit visibility, transmission behavior, hardware command tokens, and protocol guide.
 */
@Composable
fun SettingsScreen(
    settings: ControllerSettings,
    onUpdateSettings: ((ControllerSettings) -> ControllerSettings) -> Unit,
    onUpdateVisibility: ((CockpitVisibilityConfig) -> CockpitVisibilityConfig) -> Unit,
    onUpdateCommandMap: ((CommandMap) -> CommandMap) -> Unit,
    onRestoreDefaults: () -> Unit,
    modifier: Modifier = Modifier
) {
    var guideExpanded by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "settings_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            }
        }
        item(key = "visibility_card") { SettingsVisibilityCard(settings, onUpdateVisibility) }
        item(key = "behavior_card") { SettingsBehaviorCard(settings, onUpdateSettings) }
        item(key = "command_mapping_card") {
            SettingsCommandMapCard(settings.commandMap, onUpdateCommandMap, onRestoreDefaults)
        }
        item(key = "protocol_guide") {
            SettingsProtocolGuideCard(expanded = guideExpanded, onToggleExpanded = { guideExpanded = !guideExpanded })
        }
    }
}
