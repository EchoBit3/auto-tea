package com.example

import com.example.model.UltrasonicTelemetryParser
import com.example.security.SecurityValidators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityValidatorsTest {

    @Test
    fun validateWifiTarget_acceptsValidLanIpAndLocalHostname() {
        val ipResult = SecurityValidators.validateWifiTarget("192.168.4.1", 8080, "/cmd?c={cmd}")
        assertTrue(ipResult.isSuccess)
        assertEquals("192.168.4.1", ipResult.getOrThrow().host)
        assertEquals(8080, ipResult.getOrThrow().port)

        val hostResult = SecurityValidators.validateWifiTarget("esp32-rover.local", 80, "/api/drive/{cmd}")
        assertTrue(hostResult.isSuccess)
        assertEquals("esp32-rover.local", hostResult.getOrThrow().host)
    }

    @Test
    fun validateWifiTarget_rejectsMalformedHostAndBlockedAddresses() {
        assertTrue(SecurityValidators.validateWifiTarget("", 8080, "/cmd").isFailure)
        assertTrue(SecurityValidators.validateWifiTarget("http://192.168.4.1", 8080, "/cmd").isFailure)
        assertTrue(SecurityValidators.validateWifiTarget("user:pass@192.168.4.1", 8080, "/cmd").isFailure)
        assertTrue(SecurityValidators.validateWifiTarget("192.168.4.1/evil", 8080, "/cmd").isFailure)
        assertTrue(SecurityValidators.validateWifiTarget("169.254.169.254", 80, "/latest/meta-data").isFailure)
        assertTrue(SecurityValidators.validateWifiTarget("0.0.0.0", 8080, "/cmd").isFailure)
        assertTrue(SecurityValidators.validateWifiTarget("999.168.1.1", 8080, "/cmd").isFailure)
        assertTrue(SecurityValidators.validateWifiTarget("192.168.4.1", 0, "/cmd").isFailure)
        assertTrue(SecurityValidators.validateWifiTarget("192.168.4.1", 70000, "/cmd").isFailure)
    }

    @Test
    fun validateHttpPathTemplate_rejectsTraversalRedirectsAndCrlfInjection() {
        assertTrue(SecurityValidators.validateHttpPathTemplate("/cmd?c={cmd}").isSuccess)
        assertTrue(SecurityValidators.validateHttpPathTemplate("/../../etc/passwd").isFailure)
        assertTrue(SecurityValidators.validateHttpPathTemplate("//evil.example/steal").isFailure)
        assertTrue(SecurityValidators.validateHttpPathTemplate("/cmd?c=F\r\nX-Injected: true").isFailure)
        assertTrue(SecurityValidators.validateHttpPathTemplate("/cmd@evil").isFailure)
    }

    @Test
    fun bluetoothMacAndNameValidation_rejectsInvalidFormatsAndControlChars() {
        assertTrue(SecurityValidators.isValidBluetoothMac("AA:BB:CC:DD:EE:FF"))
        assertTrue(SecurityValidators.isValidBluetoothMac("00:1a:2b:3c:4d:5e"))
        assertFalse(SecurityValidators.isValidBluetoothMac("AA:BB:CC:DD:EE"))
        assertFalse(SecurityValidators.isValidBluetoothMac("ZZ:BB:CC:DD:EE:FF"))
        assertFalse(SecurityValidators.isValidBluetoothMac("AA:BB:CC:DD:EE:FF;rm"))

        assertEquals(
            "HC-05 Rover",
            SecurityValidators.sanitizeDeviceName("  HC-05\r\n\u0007 Rover  ")
        )
        assertEquals("Módulo BT", SecurityValidators.sanitizeDeviceName("\u0000\u0007"))
    }

    @Test
    fun sanitizeLogMessage_redactsSecretsAndNeutralizesLogInjection() {
        val raw = "AUTH password=mySecret123 token:abc987\r\nFAKE_LOG_LINE Bearer eyJhbGciOiJIUzI1NiJ9"
        val clean = SecurityValidators.sanitizeLogMessage(raw)

        assertFalse(clean.contains("mySecret123"))
        assertFalse(clean.contains("abc987"))
        assertFalse(clean.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertFalse(clean.contains("\n"))
        assertFalse(clean.contains("\r"))
        assertTrue(clean.contains("password=[REDACTADO]"))
        assertTrue(clean.contains("token:[REDACTADO]"))
        assertTrue(clean.contains("Bearer [REDACTADO]"))
    }

    @Test
    fun commandAndPayloadSanitization_enforcesSafeBounds() {
        val longToken = "F".repeat(64)
        assertEquals(
            SecurityValidators.MAX_COMMAND_TOKEN_LENGTH,
            SecurityValidators.sanitizeCommandToken(longToken).length
        )
        assertEquals("FWD", SecurityValidators.sanitizeCommandToken("F\u0000W\nD"))

        val longPayload = "A".repeat(500)
        assertEquals(
            SecurityValidators.MAX_MANUAL_PAYLOAD_LENGTH,
            SecurityValidators.sanitizeManualPayload(longPayload).length
        )
    }

    @Test
    fun ultrasonicTelemetryParser_acceptsValidRangesAndRejectsOutOfBounds() {
        assertEquals(25 to 40, UltrasonicTelemetryParser.parse("US:25,40"))
        assertEquals(18 to 62, UltrasonicTelemetryParser.parse("FL:18,FR:62"))
        assertEquals(12 to 90, UltrasonicTelemetryParser.parse("12,90"))
        assertNull(UltrasonicTelemetryParser.parse("US:999,40"))
        assertNull(UltrasonicTelemetryParser.parse("US:-5,20"))
        assertNull(UltrasonicTelemetryParser.parse("malformed payload"))
    }
}
