package com.example.viewmodel

import com.example.config.RoverDefaults
import com.example.model.LogDirection
import com.example.model.TelemetryLogEntry
import com.example.security.SecurityValidators
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

/**
 * Produces sanitized, timestamped telemetry log entries and enforces a bounded ring buffer
 * so continuous high-frequency RX/TX traffic never exhausts memory.
 */
class TelemetryLogManager(
    private val maxEntries: Int = RoverDefaults.MAX_TELEMETRY_LOG_ENTRIES
) {

    private val idGenerator = AtomicLong(1L)

    fun append(
        currentLogs: List<TelemetryLogEntry>,
        direction: LogDirection,
        rawPayload: String
    ): List<TelemetryLogEntry> {
        val cleanPayload = SecurityValidators.sanitizeLogMessage(rawPayload)
        if (cleanPayload.isEmpty()) return currentLogs
        val entry = TelemetryLogEntry(
            id = idGenerator.getAndIncrement(),
            timestamp = formatCurrentTimestamp(),
            direction = direction,
            payload = cleanPayload
        )
        return (currentLogs + entry).takeLast(maxEntries)
    }

    private fun formatCurrentTimestamp(): String {
        // SimpleDateFormat is not thread-safe; instantiate per call to avoid race conditions
        return SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
    }
}
