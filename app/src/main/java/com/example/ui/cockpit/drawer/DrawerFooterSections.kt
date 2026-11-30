package com.example.ui.cockpit.drawer

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ControlCamera
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.config.RoverDefaults

/**
 * Lower sections of the side settings drawer: Terminal & Data shortcut with live RX count,
 * Support (Share), and About (Controls guide, Command mapping, Version).
 */
@Composable
internal fun DrawerFooterSections(
    context: Context,
    isEnglish: Boolean,
    rxPacketCount: Int,
    totalLogCount: Int,
    appVersion: String,
    onOpenTerminal: () -> Unit,
    onOpenControlsGuide: () -> Unit,
    onOpenCommandMapping: () -> Unit,
    onDismiss: () -> Unit
) {
    Spacer(modifier = Modifier.height(4.dp))
    DrawerSectionHeader(text = if (isEnglish) "Terminal & Data" else "Terminal y datos")

    DrawerCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    onDismiss()
                    onOpenTerminal()
                }
                .padding(horizontal = 12.dp, vertical = 14.dp)
                .testTag("drawer_open_terminal_logs"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Terminal,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEnglish) "View logs / Terminal" else "Ver logs / Terminal",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isEnglish) "Incoming RX data & TX console" else "Datos entrantes RX y consola TX",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
            ) {
                Text(
                    text = if (rxPacketCount > 0) "RX $rxPacketCount" else "$totalLogCount",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(4.dp))
    DrawerSectionHeader(text = if (isEnglish) "Support" else "Soporte")

    DrawerActionCard(
        icon = Icons.Outlined.Share,
        label = if (isEnglish) "Share app" else "Compartir aplicación",
        onClick = { shareApp(context, isEnglish) },
        testTag = "drawer_share_app"
    )

    Spacer(modifier = Modifier.height(4.dp))
    DrawerSectionHeader(text = if (isEnglish) "About" else "Acerca de")

    DrawerActionCard(
        icon = Icons.Outlined.ControlCamera,
        label = if (isEnglish) "Controls" else "Controles",
        onClick = {
            onDismiss()
            onOpenControlsGuide()
        },
        testTag = "drawer_controls_guide"
    )

    DrawerActionCard(
        icon = Icons.Outlined.Tune,
        label = if (isEnglish) "Command mapping" else "Mapa de comandos",
        onClick = {
            onDismiss()
            onOpenCommandMapping()
        },
        testTag = "drawer_command_mapping"
    )

    DrawerCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = if (isEnglish) "Version" else "Versión",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = appVersion,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun shareApp(context: Context, isEnglish: Boolean) {
    val shareText = if (isEnglish) {
        "Control your RC rover via Bluetooth SPP or Wi-Fi with RoverLink."
    } else {
        "Controla tu vehículo RC por Bluetooth SPP o Wi-Fi con RoverLink."
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        putExtra(Intent.EXTRA_SUBJECT, RoverDefaults.SHARE_SUBJECT)
        putExtra(Intent.EXTRA_TEXT, shareText)
        type = "text/plain"
    }
    context.startActivity(Intent.createChooser(sendIntent, null))
}
