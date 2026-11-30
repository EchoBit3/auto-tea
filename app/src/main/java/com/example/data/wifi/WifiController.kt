package com.example.data.wifi

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.config.RoverDefaults
import com.example.model.WifiConfig
import com.example.model.WifiProtocol
import com.example.security.SecurityValidators
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Facade for real Wi-Fi hardware links over TCP, UDP, or HTTP.
 * Validates all target inputs via [SecurityValidators] before opening sockets or issuing requests.
 */
class WifiController(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sendMutex = Mutex()
    private val httpClient = WifiHttpClient()

    private var activeConfig: WifiConfig? = null

    private val _incomingMessages = MutableSharedFlow<String>(
        extraBufferCapacity = RoverDefaults.INCOMING_FLOW_BUFFER_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val incomingMessages: SharedFlow<String> = _incomingMessages.asSharedFlow()

    private val _connectionLost = MutableSharedFlow<String>(
        extraBufferCapacity = RoverDefaults.CONNECTION_LOST_BUFFER_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val connectionLost: SharedFlow<String> = _connectionLost.asSharedFlow()

    private val socketTransport = WifiSocketTransport(
        scope = scope,
        onIncomingMessage = { _incomingMessages.tryEmit(it) },
        onConnectionLost = { _connectionLost.tryEmit(it) }
    )

    fun isWifiActive(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }

    suspend fun connect(config: WifiConfig): Result<Unit> = withContext(Dispatchers.IO) {
        val validated = SecurityValidators.validateWifiTarget(
            rawHost = config.host,
            port = config.port,
            rawHttpPathTemplate = config.httpPathTemplate
        ).getOrElse { error -> return@withContext Result.failure(error) }

        disconnect()
        val normalized = config.copy(
            host = validated.host,
            port = validated.port,
            httpPathTemplate = validated.httpPathTemplate
        )

        try {
            when (normalized.protocol) {
                WifiProtocol.TCP -> socketTransport.openTcp(normalized.host, normalized.port)
                WifiProtocol.UDP -> socketTransport.openUdp(normalized.host)
                WifiProtocol.HTTP -> httpClient.probeReachability(normalized.host, normalized.port)
            }
            activeConfig = normalized
            Result.success(Unit)
        } catch (_: Exception) {
            disconnect()
            Result.failure(
                IOException(
                    "No se pudo establecer enlace ${normalized.protocol.label} con ${normalized.host}:${normalized.port}"
                )
            )
        }
    }

    suspend fun send(payload: String): Result<Unit> = withContext(Dispatchers.IO) {
        sendMutex.withLock {
            val config = activeConfig
                ?: return@withContext Result.failure(IllegalStateException("Sin conexión Wi-Fi activa"))

            val boundedPayload = SecurityValidators.sanitizeManualPayload(payload)
            if (boundedPayload.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Comando vacío o inválido"))
            }

            try {
                when (config.protocol) {
                    WifiProtocol.TCP -> socketTransport.sendTcp(boundedPayload)
                    WifiProtocol.UDP -> socketTransport.sendUdp(boundedPayload, config.port)
                    WifiProtocol.HTTP -> httpClient.sendCommand(config, boundedPayload) {
                        _incomingMessages.tryEmit(it)
                    }
                }
            } catch (_: IOException) {
                if (config.protocol == WifiProtocol.TCP) {
                    disconnect()
                    _connectionLost.tryEmit("Conexión TCP interrumpida")
                }
                Result.failure(IOException("No se pudo enviar el comando por Wi-Fi"))
            }
        }
    }

    fun disconnect() {
        socketTransport.closeAll()
        activeConfig = null
    }
}
