package com.example.ui.terminal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.LogDirection
import com.example.model.TelemetryLogEntry

internal enum class TerminalLogFilter { ALL, RX, TX, SYS }

/**
 * Single formatted row inside the Serial/Wi-Fi terminal stream with optional HEX representation.
 */
@Composable
internal fun TerminalLogRow(entry: TelemetryLogEntry, hexMode: Boolean) {
    val badgeColor = when (entry.direction) {
        LogDirection.TX -> MaterialTheme.colorScheme.primary
        LogDirection.RX -> MaterialTheme.colorScheme.secondary
        LogDirection.SYS -> MaterialTheme.colorScheme.tertiary
        LogDirection.ERR -> MaterialTheme.colorScheme.error
    }
    val displayText = if (hexMode && (entry.direction == LogDirection.TX || entry.direction == LogDirection.RX)) {
        val hex = entry.payload.toByteArray(Charsets.UTF_8).joinToString(" ") { b -> String.format("%02X", b) }
        "${entry.payload}  [$hex]"
    } else {
        entry.payload
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = entry.timestamp,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
        )
        Surface(shape = RoundedCornerShape(4.dp), color = badgeColor.copy(alpha = 0.16f)) {
            Text(
                text = entry.direction.name,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = badgeColor,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
        Text(
            text = displayText,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
