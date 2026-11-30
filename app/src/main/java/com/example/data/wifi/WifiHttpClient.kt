package com.example.data.wifi

import com.example.config.RoverDefaults
import com.example.model.WifiConfig
import com.example.security.SecurityValidators
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Handles hardened HTTP command delivery to ESP32 / ESP8266 web endpoints.
 * Redirects are disabled and response reads are bounded to prevent SSRF or memory abuse.
 */
internal class WifiHttpClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(RoverDefaults.HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(RoverDefaults.HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(RoverDefaults.HTTP_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    /** Verifies TCP-level reachability so the operator receives real feedback before driving. */
    fun probeReachability(host: String, port: Int) {
        Socket().use { probe ->
            probe.connect(InetSocketAddress(host, port), RoverDefaults.HTTP_PROBE_TIMEOUT_MS)
        }
    }

    fun sendCommand(
        config: WifiConfig,
        boundedPayload: String,
        onIncomingMessage: (String) -> Unit
    ): Result<Unit> {
        val safeUrl = buildValidatedHttpUrl(config, boundedPayload)
            ?: return Result.failure(IllegalArgumentException("URL de destino inválida"))
        val request = Request.Builder().url(safeUrl).get().build()
        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.let { body ->
                val source = body.source()
                source.request(SecurityValidators.MAX_HTTP_RESPONSE_BYTES)
                val bufferCopy = source.buffer.clone()
                val toRead = minOf(bufferCopy.size, SecurityValidators.MAX_HTTP_RESPONSE_BYTES)
                bufferCopy.readUtf8(toRead)
            }.orEmpty()

            val cleanBody = SecurityValidators.sanitizeLogMessage(rawBody)
            if (cleanBody.isNotEmpty()) {
                onIncomingMessage("HTTP ${response.code}: $cleanBody")
            }
            if (!response.isSuccessful) {
                return Result.failure(IOException("El dispositivo respondió HTTP ${response.code}"))
            }
        }
        return Result.success(Unit)
    }

    private fun buildValidatedHttpUrl(config: WifiConfig, payload: String): HttpUrl? {
        val encoded = URLEncoder.encode(payload.trim(), Charsets.UTF_8.name())
        val template = config.httpPathTemplate
        val resolvedPath = if (template.contains(RoverDefaults.HTTP_CMD_PLACEHOLDER)) {
            template.replace(RoverDefaults.HTTP_CMD_PLACEHOLDER, encoded)
        } else if (template.endsWith("/")) {
            "$template$encoded"
        } else {
            "$template/$encoded"
        }

        val queryIdx = resolvedPath.indexOf('?')
        val pathPart = if (queryIdx >= 0) resolvedPath.substring(0, queryIdx) else resolvedPath
        val queryPart = if (queryIdx >= 0) resolvedPath.substring(queryIdx + 1) else null

        val builder = HttpUrl.Builder()
            .scheme("http")
            .host(config.host)
            .port(config.port)
            .encodedPath(if (pathPart.startsWith("/")) pathPart else "/$pathPart")

        if (!queryPart.isNullOrEmpty()) {
            builder.encodedQuery(queryPart)
        }
        return runCatching { builder.build() }.getOrNull()
    }
}
