package com.example.ui.cockpit.drawer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.config.RoverDefaults
import com.example.model.CockpitVisibilityConfig
import com.example.model.ControllerSettings
import com.example.model.LineTerminator

/**
 * Expandable "Más configuraciones" section inside the left settings drawer.
 * Exposes cockpit visibility toggles, RX/TX framing options, joystick sizing, axis limits, and reset.
 */
@Composable
internal fun DrawerMoreSettingsSection(
    settings: ControllerSettings,
    isEnglish: Boolean,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onUpdateSettings: ((ControllerSettings) -> ControllerSettings) -> Unit,
    onUpdateVisibility: ((CockpitVisibilityConfig) -> CockpitVisibilityConfig) -> Unit,
    onRestoreAllDefaults: () -> Unit
) {
    var sizeMenuExpanded by remember { mutableStateOf(false) }

    DrawerCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .testTag("drawer_more_settings_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isEnglish) "More settings" else "Más configuraciones",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DrawerCheckboxSubCard(
                        label = if (isEnglish) "Show command layout" else "Mostrar diseño de comandos",
                        checked = settings.visibility.showCommandAndTerminal,
                        onCheckedChange = { c -> onUpdateVisibility { it.copy(showCommandAndTerminal = c) } },
                        testTag = "drawer_check_commands"
                    )
                    DrawerCheckboxSubCard(
                        label = if (isEnglish) "Show hazard lights" else "Mostrar balizas de emergencia",
                        checked = settings.visibility.showHazardButton,
                        onCheckedChange = { c -> onUpdateVisibility { it.copy(showHazardButton = c) } },
                        testTag = "drawer_check_hazard"
                    )
                    DrawerCheckboxSubCard(
                        label = if (isEnglish) "Show ultrasonic sensors" else "Mostrar sensores ultrasónicos",
                        checked = settings.visibility.showUltrasonicHud,
                        onCheckedChange = { c -> onUpdateVisibility { it.copy(showUltrasonicHud = c) } },
                        testTag = "drawer_check_ultrasonic"
                    )
                    DrawerCheckboxSubCard(
                        label = if (isEnglish) "Receive incoming data" else "Recibir datos entrantes",
                        checked = settings.receiveIncomingData,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(receiveIncomingData = c) } },
                        testTag = "drawer_check_rx"
                    )
                    DrawerCheckboxSubCard(
                        label = if (isEnglish) "Show live logs in cockpit" else "Mostrar logs en vivo en cabina",
                        checked = settings.visibility.showLiveLogOverlay,
                        onCheckedChange = { c -> onUpdateVisibility { it.copy(showLiveLogOverlay = c) } },
                        testTag = "drawer_check_live_logs"
                    )
                    DrawerCheckboxSubCard(
                        label = if (isEnglish) "Append new line (\\n)" else "Agregar nueva línea (\\n)",
                        checked = settings.lineTerminator != LineTerminator.NONE,
                        onCheckedChange = { c ->
                            onUpdateSettings { it.copy(lineTerminator = if (c) LineTerminator.LF else LineTerminator.NONE) }
                        },
                        testTag = "drawer_check_newline"
                    )
                    DrawerCheckboxSubCard(
                        label = if (isEnglish) "Continuous send on hold" else "Envío continuo al mantener",
                        checked = settings.repeatIntervalMs > 0L,
                        onCheckedChange = { c ->
                            onUpdateSettings {
                                it.copy(repeatIntervalMs = if (c) RoverDefaults.DEFAULT_REPEAT_INTERVAL_MS else 0L)
                            }
                        },
                        testTag = "drawer_check_repeat"
                    )

                    ControllerSizeSelector(
                        currentSize = settings.controllerSize,
                        isEnglish = isEnglish,
                        expanded = sizeMenuExpanded,
                        onExpandedChange = { sizeMenuExpanded = it },
                        onSelectSize = { size -> onUpdateSettings { it.copy(controllerSize = size) } }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AxisLimitWheelCard(
                            title = if (isEnglish) "Max F/B" else "Máx F/B",
                            value = settings.maxForwardBackward,
                            onValueChange = { v -> onUpdateSettings { it.copy(maxForwardBackward = v) } },
                            modifier = Modifier.weight(1f).testTag("drawer_max_fb_wheel")
                        )
                        AxisLimitWheelCard(
                            title = if (isEnglish) "Max L/R" else "Máx L/R",
                            value = settings.maxLeftRight,
                            onValueChange = { v -> onUpdateSettings { it.copy(maxLeftRight = v) } },
                            modifier = Modifier.weight(1f).testTag("drawer_max_lr_wheel")
                        )
                    }

                    Surface(
                        onClick = onRestoreAllDefaults,
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth().testTag("drawer_reset_defaults_btn")
                    ) {
                        Text(
                            text = if (isEnglish) "RESET TO DEFAULT VALUES" else "RESTABLECER A VALORES\nPREDETERMINADOS",
                            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp, lineHeight = 16.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}
