package com.example.model

import com.example.config.RoverDefaults

/**
 * Real-time readings from the two front ultrasonic sensors (Left & Right) in centimeters.
 * Values remain null when disconnected or before real hardware telemetry arrives.
 */
data class UltrasonicState(
    val frontLeftCm: Int? = null,
    val frontRightCm: Int? = null,
    val sensorsEnabled: Boolean = true
)

/**
 * Parses live RX telemetry lines sent by Arduino / ESP32 dual front ultrasonic sensors.
 * Supported formats (case-insensitive):
 *  - "US:25,40" or "U:25,40"
 *  - "L:25,R:40" or "FL:25,FR:40"
 *  - "25,40"
 */
object UltrasonicTelemetryParser {

    private val prefixPairRegex = Regex(
        pattern = """^(?:US|U|DIST|S)\s*[:=]\s*(\d{1,3})\s*(?:cm)?\s*[,;|/ ]\s*(\d{1,3})\s*(?:cm)?$""",
        option = RegexOption.IGNORE_CASE
    )
    private val labeledPairRegex = Regex(
        pattern = """^(?:FL|L|IZQ)\s*[:=]\s*(\d{1,3})\s*(?:cm)?\s*[,;|/ ]\s*(?:FR|R|DER)\s*[:=]\s*(\d{1,3})\s*(?:cm)?$""",
        option = RegexOption.IGNORE_CASE
    )
    private val plainPairRegex = Regex(
        pattern = """^(\d{1,3})\s*,\s*(\d{1,3})$"""
    )

    fun parse(rawMessage: String): Pair<Int, Int>? {
        val lines = rawMessage.lines()
        for (line in lines.asReversed()) {
            val cleaned = line.trim()
            if (cleaned.isEmpty()) continue

            val match = prefixPairRegex.matchEntire(cleaned)
                ?: labeledPairRegex.matchEntire(cleaned)
                ?: plainPairRegex.matchEntire(cleaned)
                ?: continue

            val left = match.groupValues[1].toIntOrNull() ?: continue
            val right = match.groupValues[2].toIntOrNull() ?: continue
            val validRange = RoverDefaults.ULTRASONIC_MIN_CM..RoverDefaults.ULTRASONIC_MAX_CM
            if (left in validRange && right in validRange) {
                return left to right
            }
        }
        return null
    }
}
