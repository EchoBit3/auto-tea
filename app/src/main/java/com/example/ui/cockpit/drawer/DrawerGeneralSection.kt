package com.example.ui.cockpit.drawer

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.model.ControlMode
import com.example.model.ControllerSettings

@Composable
internal fun DrawerCloseHeader(isEnglish: Boolean, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onDismiss)
                .semantics { contentDescription = if (isEnglish) "Close menu" else "Cerrar menú" }
                .testTag("drawer_close_btn"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Close, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
internal fun DrawerGeneralSection(
    settings: ControllerSettings,
    isEnglish: Boolean,
    languageMenuExpanded: Boolean,
    onLanguageMenuExpandedChange: (Boolean) -> Unit,
    onSelectControlMode: (ControlMode) -> Unit,
    onUpdateSettings: ((ControllerSettings) -> ControllerSettings) -> Unit
) {
    DrawerSectionHeader(text = if (isEnglish) "General Settings" else "Configuración general")

    DrawerCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isEnglish) "Mode" else "Modo",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                ModeSegmentOption(
                    label = if (isEnglish) "BASIC" else "BÁSICO",
                    selected = settings.controlMode == ControlMode.BASIC,
                    shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp),
                    onClick = { onSelectControlMode(ControlMode.BASIC) },
                    modifier = Modifier.weight(1f).testTag("drawer_mode_basic")
                )
                ModeSegmentOption(
                    label = if (isEnglish) "ADVANCED" else "AVANZADO",
                    selected = settings.controlMode == ControlMode.ADVANCED,
                    shape = RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp),
                    onClick = { onSelectControlMode(ControlMode.ADVANCED) },
                    modifier = Modifier.weight(1f).testTag("drawer_mode_advanced")
                )
            }
        }
    }

    DrawerSwitchCard(
        icon = Icons.Outlined.Vibration,
        label = if (isEnglish) "Vibration" else "Vibración",
        checked = settings.vibrationEnabled,
        onCheckedChange = { e -> onUpdateSettings { it.copy(vibrationEnabled = e) } },
        testTag = "drawer_switch_vibration"
    )
    DrawerSwitchCard(
        icon = Icons.Outlined.TouchApp,
        label = if (isEnglish) "Haptics" else "Háptica",
        checked = settings.hapticFeedbackEnabled,
        onCheckedChange = { e -> onUpdateSettings { it.copy(hapticFeedbackEnabled = e) } },
        testTag = "drawer_switch_haptic"
    )
    DrawerSwitchCard(
        icon = Icons.Outlined.Contrast,
        label = if (isEnglish) "Dark mode" else "Modo oscuro",
        checked = settings.darkModeEnabled,
        onCheckedChange = { e -> onUpdateSettings { it.copy(darkModeEnabled = e) } },
        testTag = "drawer_switch_dark_mode"
    )

    LanguageDropdownCard(
        isEnglish = isEnglish,
        currentLanguage = settings.language,
        expanded = languageMenuExpanded,
        onExpandedChange = onLanguageMenuExpandedChange,
        onSelectLanguage = { lang -> onUpdateSettings { it.copy(language = lang) } }
    )
}
