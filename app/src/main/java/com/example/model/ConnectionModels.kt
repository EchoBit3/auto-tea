package com.example.model

import com.example.config.RoverDefaults

enum class TransportType {
    BLUETOOTH,
    WIFI
}

enum class WifiProtocol(val label: String, val defaultPort: Int) {
    TCP("TCP", RoverDefaults.DEFAULT_TCP_PORT),
    UDP("UDP", RoverDefaults.DEFAULT_UDP_PORT),
    HTTP("HTTP", RoverDefaults.DEFAULT_HTTP_PORT)
}

enum class LineTerminator(val label: String, val suffix: String) {
    NONE("Ninguno", ""),
    LF("\\n (LF)", "\n"),
    CRLF("\\r\\n (CRLF)", "\r\n")
}

enum class DriveDirection(val label: String) {
    STOP("STOP"),
    FORWARD("FWD"),
    BACKWARD("REV"),
    LEFT("LEFT"),
    RIGHT("RIGHT"),
    FORWARD_LEFT("FWD-L"),
    FORWARD_RIGHT("FWD-R"),
    BACKWARD_LEFT("REV-L"),
    BACKWARD_RIGHT("REV-R")
}

sealed class ConnectionState {
    data object Disconnected : ConnectionState()
    data class Connecting(
        val transport: TransportType,
        val targetLabel: String
    ) : ConnectionState()

    data class Connected(
        val transport: TransportType,
        val deviceName: String,
        val endpointDetail: String,
        val protocolBadge: String
    ) : ConnectionState()

    data class Error(
        val message: String
    ) : ConnectionState()
}

data class BluetoothDeviceItem(
    val name: String,
    val address: String,
    val isBonded: Boolean
)

data class WifiConfig(
    val host: String = RoverDefaults.DEFAULT_WIFI_HOST,
    val port: Int = RoverDefaults.DEFAULT_TCP_PORT,
    val protocol: WifiProtocol = WifiProtocol.TCP,
    val httpPathTemplate: String = RoverDefaults.DEFAULT_HTTP_PATH_TEMPLATE
)

data class WifiProfile(
    val id: String,
    val name: String,
    val host: String,
    val port: Int,
    val protocol: WifiProtocol,
    val httpPathTemplate: String
)
