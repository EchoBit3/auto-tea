package com.example.ui.cockpit.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.config.RoverDefaults
import com.example.model.AppLanguage
import com.example.model.CockpitVisibilityConfig
import com.example.model.ControlMode
import com.example.model.ControllerSettings

/**
 * Left slide-out cockpit settings drawer composing general preferences, expandable advanced
 * options, live terminal shortcut, sharing, controls guide, command mapping, and version info.
 */
@Composable
fun CockpitSettingsDrawer(
    settings: ControllerSettings,
    userDisplayName: String,
    userEmail: String?,
    rxPacketCount: Int,
    totalLogCount: Int,
    drawerWidth: Dp,
    onSignOut: () -> Unit,
    onSelectControlMode: (ControlMode) -> Unit,
    onUpdateSettings: ((ControllerSettings) -> ControllerSettings) -> Unit,
    onUpdateVisibility: ((CockpitVisibilityConfig) -> CockpitVisibilityConfig) -> Unit,
    onRestoreAllDefaults: () -> Unit,
    onOpenTerminal: () -> Unit,
    onOpenControlsGuide: () -> Unit,
    onOpenCommandMapping: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isEnglish = settings.language == AppLanguage.ENGLISH
    var moreExpanded by rememberSaveable { mutableStateOf(false) }
    var languageMenuExpanded by remember { mutableStateOf(false) }

    val appVersion = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
                ?: RoverDefaults.APP_VERSION_LABEL
        }.getOrDefault(RoverDefaults.APP_VERSION_LABEL)
    }

    Row(
        modifier = modifier
            .fillMaxHeight()
            .width(drawerWidth + 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier
                .width(drawerWidth)
                .fillMaxHeight()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .testTag("cockpit_settings_drawer")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .displayCutoutPadding()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
            ) {
                DrawerCloseHeader(isEnglish = isEnglish, onDismiss = onDismiss)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DrawerGeneralSection(
                        settings = settings,
                        isEnglish = isEnglish,
                        languageMenuExpanded = languageMenuExpanded,
                        onLanguageMenuExpandedChange = { languageMenuExpanded = it },
                        onSelectControlMode = onSelectControlMode,
                        onUpdateSettings = onUpdateSettings
                    )

                    DrawerMoreSettingsSection(
                        settings = settings,
                        isEnglish = isEnglish,
                        expanded = moreExpanded,
                        onToggleExpanded = { moreExpanded = !moreExpanded },
                        onUpdateSettings = onUpdateSettings,
                        onUpdateVisibility = onUpdateVisibility,
                        onRestoreAllDefaults = onRestoreAllDefaults
                    )

                    DrawerFooterSections(
                        context = context,
                        isEnglish = isEnglish,
                        rxPacketCount = rxPacketCount,
                        totalLogCount = totalLogCount,
                        appVersion = appVersion,
                        onOpenTerminal = onOpenTerminal,
                        onOpenControlsGuide = onOpenControlsGuide,
                        onOpenCommandMapping = onOpenCommandMapping,
                        onDismiss = onDismiss
                    )

                    DrawerAccountCard(
                        displayName = userDisplayName,
                        email = userEmail,
                        isEnglish = isEnglish,
                        onSignOut = {
                            onDismiss()
                            onSignOut()
                        }
                    )
                }
            }
        }

        // Curved edge pull-tab matching reference drawer silhouette
        Box(
            modifier = Modifier
                .statusBarsPadding()
                .padding(top = 14.dp)
                .width(12.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                .background(MaterialTheme.colorScheme.surface)
                .clickable(onClick = onDismiss)
        )
    }
}
