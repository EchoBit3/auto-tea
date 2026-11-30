package com.example

import com.example.model.LogDirection
import com.example.model.TelemetryLogEntry
import com.example.viewmodel.TelemetryLogManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TelemetryLogManagerTest {

    @Test
    fun append_dropsBlankOrControlOnlyMessages() {
        val manager = TelemetryLogManager(maxEntries = 10)
        val initial = emptyList<TelemetryLogEntry>()

        val result = manager.append(initial, LogDirection.RX, "\u0000\r\n   ")
        assertTrue(result.isEmpty())
    }

    @Test
    fun append_redactsSecretsAndNeutralizesInjection() {
        val manager = TelemetryLogManager(maxEntries = 10)
        val logs = manager.append(
            emptyList(),
            LogDirection.RX,
            "OK token=secret123\r\nFORGED_LINE"
        )

        assertEquals(1, logs.size)
        val payload = logs.first().payload
        assertFalse(payload.contains("secret123"))
        assertFalse(payload.contains("\n"))
        assertFalse(payload.contains("\r"))
        assertTrue(payload.contains("token=[REDACTADO]"))
    }

    @Test
    fun append_enforcesBoundedRingBuffer() {
        val manager = TelemetryLogManager(maxEntries = 5)
        var logs = emptyList<TelemetryLogEntry>()
        for (i in 1..12) {
            logs = manager.append(logs, LogDirection.TX, "CMD_$i")
        }

        assertEquals(5, logs.size)
        assertEquals("CMD_8", logs.first().payload)
        assertEquals("CMD_12", logs.last().payload)
    }
}
