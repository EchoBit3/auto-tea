package com.example.data.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import com.example.config.RoverDefaults
import com.example.security.SecurityValidators
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Manages an active Bluetooth Classic RFCOMM / SPP serial socket, synchronized TX writes,
 * and a sanitized background RX read loop.
 */
internal class BluetoothRfcommSession(
    private val scope: CoroutineScope,
    private val onIncomingMessage: (String) -> Unit,
    private val onSessionLost: (String) -> Unit
) {

    private val writeMutex = Mutex()

    @Volatile
    private var activeSocket: BluetoothSocket? = null

    @Volatile
    var connectedAddress: String? = null
        private set

    private var readJob: Job? = null

    fun isConnected(): Boolean = activeSocket != null

    @SuppressLint("MissingPermission")
    fun open(device: BluetoothDevice): Result<Unit> {
        val socket = connectRfcommSocket(device).getOrElse { return Result.failure(it) }
        activeSocket = socket
        connectedAddress = device.address
        startReadLoop(socket)
        return Result.success(Unit)
    }

    suspend fun sendBytes(bytes: ByteArray): Result<Unit> = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            val socket = activeSocket
                ?: return@withContext Result.failure(IllegalStateException("Sin conexión Bluetooth activa"))
            if (!socket.isConnected) {
                return@withContext Result.failure(IOException("Socket Bluetooth desconectado"))
            }
            try {
                socket.outputStream.apply {
                    write(bytes)
                    flush()
                }
                Result.success(Unit)
            } catch (_: IOException) {
                close()
                onSessionLost("Error de escritura en el enlace Bluetooth")
                Result.failure(IOException("No se pudo enviar el dato por Bluetooth"))
            }
        }
    }

    fun close() {
        readJob?.cancel()
        readJob = null
        val socketToClose = activeSocket
        activeSocket = null
        connectedAddress = null
        runCatching { socketToClose?.close() }
    }

    @SuppressLint("MissingPermission")
    private fun connectRfcommSocket(device: BluetoothDevice): Result<BluetoothSocket> {
        var secureSocket: BluetoothSocket? = null
        try {
            secureSocket = device.createRfcommSocketToServiceRecord(RoverDefaults.SPP_UUID)
            secureSocket.connect()
            return Result.success(secureSocket)
        } catch (_: IOException) {
            runCatching { secureSocket?.close() }
        }

        // Fallback to insecure RFCOMM for legacy HC-05 / HC-06 / JDY-31 serial modules
        var insecureSocket: BluetoothSocket? = null
        return try {
            insecureSocket = device.createInsecureRfcommSocketToServiceRecord(RoverDefaults.SPP_UUID)
            insecureSocket.connect()
            Result.success(insecureSocket)
        } catch (e: IOException) {
            runCatching { insecureSocket?.close() }
            val safeName = SecurityValidators.sanitizeDeviceName(device.name, fallback = device.address)
            Result.failure(IOException("No se pudo abrir canal SPP con $safeName", e))
        }
    }

    private fun startReadLoop(socket: BluetoothSocket) {
        readJob?.cancel()
        readJob = scope.launch {
            val buffer = ByteArray(RoverDefaults.SOCKET_READ_BUFFER_BYTES)
            val input = runCatching { socket.inputStream }.getOrNull() ?: return@launch
            try {
                while (isActive && socket.isConnected) {
                    val bytesRead = input.read(buffer)
                    if (bytesRead == -1) {
                        if (activeSocket === socket) {
                            close()
                            onSessionLost("El dispositivo Bluetooth cerró la conexión")
                        }
                        break
                    }
                    if (bytesRead > 0) {
                        String(buffer, 0, bytesRead, Charsets.UTF_8).lines().forEach { line ->
                            val clean = SecurityValidators.sanitizeLogMessage(line)
                            if (clean.isNotEmpty()) onIncomingMessage(clean)
                        }
                    }
                }
            } catch (_: IOException) {
                if (isActive && activeSocket === socket) {
                    close()
                    onSessionLost("Conexión Bluetooth interrumpida")
                }
            }
        }
    }
}
