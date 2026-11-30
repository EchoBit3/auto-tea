package com.example.security

import com.example.config.RoverDefaults

/**
 * Centralized input validation, output bounds, and log sanitization utilities.
 * Treats all user-entered network parameters, Bluetooth metadata, and incoming hardware
 * RX frames as untrusted input before crossing transport or UI boundaries.
 */
object SecurityValidators {

    const val MAX_COMMAND_TOKEN_LENGTH = RoverDefaults.MAX_COMMAND_TOKEN_LENGTH
    const val MAX_MANUAL_PAYLOAD_LENGTH = RoverDefaults.MAX_MANUAL_PAYLOAD_LENGTH
    const val MAX_PROFILE_NAME_LENGTH = RoverDefaults.MAX_PROFILE_NAME_LENGTH
    const val MAX_DEVICE_NAME_LENGTH = RoverDefaults.MAX_DEVICE_NAME_LENGTH
    const val MAX_HTTP_PATH_LENGTH = RoverDefaults.MAX_HTTP_PATH_LENGTH
    const val MAX_LOG_LINE_LENGTH = RoverDefaults.MAX_LOG_LINE_LENGTH
    const val MAX_HTTP_RESPONSE_BYTES = RoverDefaults.MAX_HTTP_RESPONSE_BYTES

    private val blockedHosts = setOf("0.0.0.0", "169.254.169.254")
    private val forbiddenHostChars = setOf('/', '\\', '@', '?', '#', ':')
    private val ipv4Regex = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""")
    private val hostnameRegex = Regex(
        """^[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(?:\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*$"""
    )
    private val btMacRegex = Regex("""^[0-9A-Fa-f]{2}(:[0-9A-Fa-f]{2}){5}$""")
    private val sensitiveKeyValueRegex = Regex(
        pattern = """(?i)\b(password|passwd|pass|pwd|secret|token|api[_-]?key|auth(?:orization)?)\s*([:=])\s*([^\s,;]+)"""
    )
    private val bearerRegex = Regex("""(?i)\bBearer\s+[A-Za-z0-9._~+/=-]+""")

    data class ValidatedWifiTarget(
        val host: String,
        val port: Int,
        val httpPathTemplate: String
    )

    fun validateWifiTarget(
        rawHost: String,
        port: Int,
        rawHttpPathTemplate: String
    ): Result<ValidatedWifiTarget> {
        val host = rawHost.trim()
        if (host.isEmpty() || host.length > RoverDefaults.MAX_HOSTNAME_LENGTH) {
            return Result.failure(IllegalArgumentException("Ingresa una dirección IP o host válida"))
        }
        if (host.any { it.isWhitespace() || it.code < 0x20 || it in forbiddenHostChars }) {
            return Result.failure(IllegalArgumentException("El host contiene caracteres no permitidos"))
        }

        val ipMatch = ipv4Regex.matchEntire(host)
        if (ipMatch != null) {
            val octets = (1..4).map { ipMatch.groupValues[it].toIntOrNull() ?: -1 }
            if (octets.any { it !in 0..255 }) {
                return Result.failure(IllegalArgumentException("Dirección IPv4 fuera de rango"))
            }
            if (host in blockedHosts) {
                return Result.failure(IllegalArgumentException("Dirección de destino no permitida"))
            }
        } else if (!hostnameRegex.matches(host)) {
            return Result.failure(IllegalArgumentException("Formato de host inválido"))
        }

        if (port !in RoverDefaults.MIN_PORT..RoverDefaults.MAX_PORT) {
            return Result.failure(
                IllegalArgumentException(
                    "El puerto debe estar entre ${RoverDefaults.MIN_PORT} y ${RoverDefaults.MAX_PORT}"
                )
            )
        }

        val cleanPath = validateHttpPathTemplate(rawHttpPathTemplate)
            .getOrElse { return Result.failure(it) }

        return Result.success(ValidatedWifiTarget(host, port, cleanPath))
    }

    fun validateHttpPathTemplate(rawTemplate: String): Result<String> {
        val trimmed = rawTemplate.trim().ifEmpty { RoverDefaults.DEFAULT_HTTP_PATH_TEMPLATE }
        val normalized = if (trimmed.startsWith("/")) trimmed else "/$trimmed"
        if (normalized.length > MAX_HTTP_PATH_LENGTH) {
            return Result.failure(IllegalArgumentException("La ruta HTTP excede el límite permitido"))
        }
        if (normalized.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F }) {
            return Result.failure(IllegalArgumentException("La ruta HTTP contiene caracteres de control o espacios"))
        }
        if (normalized.contains("..") || normalized.startsWith("//") || normalized.contains("@") || normalized.contains("#")) {
            return Result.failure(IllegalArgumentException("Ruta HTTP rechazada por seguridad"))
        }
        return Result.success(normalized)
    }

    fun isValidBluetoothMac(address: String): Boolean = btMacRegex.matches(address.trim())

    fun sanitizeDeviceName(
        rawName: String?,
        fallback: String = RoverDefaults.DEFAULT_BT_DEVICE_NAME
    ): String {
        val cleaned = rawName
            .orEmpty()
            .filter { it.code >= 0x20 && it.code != 0x7F }
            .trim()
            .take(MAX_DEVICE_NAME_LENGTH)
        return cleaned.ifEmpty { fallback }
    }

    fun sanitizeProfileName(rawName: String): String =
        rawName
            .filter { it.code >= 0x20 && it.code != 0x7F }
            .trim()
            .take(MAX_PROFILE_NAME_LENGTH)

    fun sanitizeCommandToken(rawToken: String): String =
        rawToken
            .filter { it.code >= 0x20 && it.code != 0x7F }
            .take(MAX_COMMAND_TOKEN_LENGTH)

    fun sanitizeManualPayload(rawPayload: String): String =
        rawPayload
            .filter { it != '\u0000' }
            .take(MAX_MANUAL_PAYLOAD_LENGTH)

    /**
     * Neutralizes CRLF log injection, strips non-printable control bytes, redacts accidental
     * secret/credential patterns, and caps line length before displaying or exporting logs.
     */
    fun sanitizeLogMessage(raw: String): String {
        val singleLine = buildString(raw.length.coerceAtMost(MAX_LOG_LINE_LENGTH)) {
            for (ch in raw) {
                when {
                    ch == '\r' || ch == '\n' || ch == '\t' -> append(' ')
                    ch.code in 0x20..0x7E || ch.code >= 0xA0 -> append(ch)
                }
            }
        }.trim()

        val redactedKv = sensitiveKeyValueRegex.replace(singleLine) { match ->
            "${match.groupValues[1]}${match.groupValues[2]}[REDACTADO]"
        }
        val redactedBearer = bearerRegex.replace(redactedKv, "Bearer [REDACTADO]")
        return if (redactedBearer.length > MAX_LOG_LINE_LENGTH) {
            redactedBearer.take(MAX_LOG_LINE_LENGTH) + "…"
        } else {
            redactedBearer
        }
    }
}
