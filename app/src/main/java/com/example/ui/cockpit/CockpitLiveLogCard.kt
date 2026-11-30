package com.example.ui.cockpit

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LogDirection
import com.example.model.TelemetryLogEntry

/**
 * Compact optional live log card rendered in the cockpit center when enabled in settings.
 * Tapping opens the full-screen 2-pane Serial Terminal.
 */
@Composable
internal fun CockpitLiveLogCard(
    logs: List<TelemetryLogEntry>,
    rxCount: Int,
    onOpenFullTerminal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val recent = remember(logs) { logs.takeLast(4) }
    Surface(
        onClick = onOpenFullTerminal,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .widthIn(min = 210.dp, max = 280.dp)
            .testTag("cockpit_live_log_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LOGS EN VIVO",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "RX: $rxCount · Abrir ↗",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (recent.isEmpty()) {
                Text(
                    text = "Esperando datos del hardware…",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            } else {
                recent.forEach { entry -> MiniLogLine(entry = entry) }
            }
        }
    }
}

@Composable
internal fun MiniLogLine(entry: TelemetryLogEntry) {
    val badgeColor = when (entry.direction) {
        LogDirection.TX -> MaterialTheme.colorScheme.primary
        LogDirection.RX -> MaterialTheme.colorScheme.secondary
        LogDirection.SYS -> MaterialTheme.colorScheme.tertiary
        LogDirection.ERR -> MaterialTheme.colorScheme.error
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = entry.direction.name,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = badgeColor
        )
        Text(
            text = entry.payload,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
