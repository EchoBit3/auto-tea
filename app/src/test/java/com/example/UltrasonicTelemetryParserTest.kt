package com.example

import com.example.model.UltrasonicTelemetryParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UltrasonicTelemetryParserTest {

    @Test
    fun parse_supportsPrefixedLabeledAndCsvFormats() {
        assertEquals(25 to 40, UltrasonicTelemetryParser.parse("US:25,40"))
        assertEquals(15 to 90, UltrasonicTelemetryParser.parse("L:15,R:90"))
        assertEquals(18 to 62, UltrasonicTelemetryParser.parse("FL:18,FR:62"))
        assertEquals(33 to 77, UltrasonicTelemetryParser.parse("33,77"))
    }

    @Test
    fun parse_returnsLatestReadingFromMultiLineChunk() {
        val chunk = "US:120,140\nUS:45,50\nUS:18,22"
        assertEquals(18 to 22, UltrasonicTelemetryParser.parse(chunk))
    }

    @Test
    fun parse_rejectsOutOfRangeOrMalformedValues() {
        assertNull(UltrasonicTelemetryParser.parse("US:401,50"))
        assertNull(UltrasonicTelemetryParser.parse("US:-1,50"))
        assertNull(UltrasonicTelemetryParser.parse("STATUS:OK"))
        assertNull(UltrasonicTelemetryParser.parse(""))
    }
}
