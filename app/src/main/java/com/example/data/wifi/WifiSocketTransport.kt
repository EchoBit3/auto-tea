package com.example.data.wifi

import com.example.config.RoverDefaults
import com.example.security.SecurityValidators
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException

/**
 * Owns raw TCP and UDP socket lifecycle, asynchronous RX read loops, and packet writes.
 * Incoming frames are sanitized line-by-line before leaving the transport boundary.
 */
internal class WifiSocketTransport(
    private val scope: CoroutineScope,
    private val onIncomingMessage: (String) -> Unit,
    private val onConnectionLost: (String) -> Unit
) {

    private var tcpSocket: Socket? = null
    private var udpSocket: DatagramSocket? = null
    private var udpTargetAddress: InetAddress? = null
    private var readJob: Job? = null

    fun openTcp(host: String, port: Int) {
        val sock = Socket()
        sock.connect(InetSocketAddress(host, port), RoverDefaults.TCP_CONNECT_TIMEOUT_MS)
        // Disable Nagle's algorithm so joystick packets reach the rover with minimal latency
        sock.tcpNoDelay = true
        tcpSocket = sock
        startTcpReadLoop(sock)
    }

    fun openUdp(host: String) {
        val address = InetAddress.getByName(host)
        val socket = DatagramSocket().apply {
            soTimeout = RoverDefaults.UDP_SOCKET_TIMEOUT_MS
        }
        udpSocket = socket
        udpTargetAddress = address
        startUdpReadLoop(socket)
    }

    fun sendTcp(payload: String): Result<Unit> {
        val sock = tcpSocket ?: return Result.failure(IOException("Socket TCP cerrado"))
        if (sock.isClosed || !sock.isConnected) {
            return Result.failure(IOException("Socket TCP desconectado"))
        }
        val out = sock.getOutputStream()
        out.write(payload.toByteArray(Charsets.UTF_8))
        out.flush()
        return Result.success(Unit)
    }

    fun sendUdp(payload: String, port: Int): Result<Unit> {
        val socket = udpSocket ?: return Result.failure(IOException("Socket UDP cerrado"))
        val address = udpTargetAddress ?: return Result.failure(IOException("Host UDP no resuelto"))
        val bytes = payload.toByteArray(Charsets.UTF_8)
        socket.send(DatagramPacket(bytes, bytes.size, address, port))
        return Result.success(Unit)
    }

    fun closeAll() {
        readJob?.cancel()
        readJob = null
        runCatching { tcpSocket?.close() }
        tcpSocket = null
        runCatching { udpSocket?.close() }
        udpSocket = null
        udpTargetAddress = null
    }

    private fun startTcpReadLoop(sock: Socket) {
        readJob?.cancel()
        readJob = scope.launch {
            val buffer = ByteArray(RoverDefaults.SOCKET_READ_BUFFER_BYTES)
            val input = runCatching { sock.getInputStream() }.getOrNull() ?: return@launch
            try {
                while (isActive && !sock.isClosed && sock.isConnected) {
                    val read = input.read(buffer)
                    if (read == -1) {
                        onConnectionLost("El host TCP cerró la sesión")
                        break
                    }
                    if (read > 0) emitSanitizedLines(String(buffer, 0, read, Charsets.UTF_8))
                }
            } catch (_: IOException) {
                if (isActive && tcpSocket == sock) {
                    onConnectionLost("Sesión TCP perdida")
                }
            }
        }
    }

    private fun startUdpReadLoop(socket: DatagramSocket) {
        readJob?.cancel()
        readJob = scope.launch {
            val buffer = ByteArray(RoverDefaults.SOCKET_READ_BUFFER_BYTES)
            while (isActive && !socket.isClosed) {
                try {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    emitSanitizedLines(String(packet.data, 0, packet.length, Charsets.UTF_8))
                } catch (_: SocketTimeoutException) {
                    // Expected periodic poll timeout to allow prompt coroutine cancellation
                } catch (_: IOException) {
                    break
                }
            }
        }
    }

    private fun emitSanitizedLines(raw: String) {
        raw.lines().forEach { line ->
            val clean = SecurityValidators.sanitizeLogMessage(line)
            if (clean.isNotEmpty()) onIncomingMessage(clean)
        }
    }
}
