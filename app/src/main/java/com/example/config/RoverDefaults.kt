package com.example.config

import java.util.UUID

/**
 * Centralized technical constants, protocol defaults, and safety thresholds for RoverLink.
 * Keeping defaults here eliminates scattered magic literals across transport, UI, and persistence layers.
 */
object RoverDefaults {

    // App & Persistence Identifiers
    const val DATASTORE_NAME = "roverlink_settings"
    const val APP_VERSION_LABEL = "1.7"
    const val SHARE_SUBJECT = "RoverLink — Controlador RC"

    // Navigation Routes
    const val ROUTE_COCKPIT = "cockpit"
    const val ROUTE_CONNECTION = "connection"
    const val ROUTE_TERMINAL = "terminal"
    const val ROUTE_SETTINGS = "settings"

    // Bluetooth Classic (SPP / RFCOMM)
    val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    const val FALLBACK_BT_MAC = "00:00:00:00:00:00"
    const val DEFAULT_BT_DEVICE_NAME = "Módulo BT"
    const val DISCOVERED_BT_DEVICE_NAME = "Dispositivo BT"
    const val SOCKET_READ_BUFFER_BYTES = 1024

    // Wi-Fi Defaults & Timeouts
    const val DEFAULT_WIFI_HOST = "192.168.4.1"
    const val DEFAULT_TCP_PORT = 8080
    const val DEFAULT_UDP_PORT = 4210
    const val DEFAULT_HTTP_PORT = 80
    const val DEFAULT_HTTP_PATH_TEMPLATE = "/cmd?c={cmd}"
    const val HTTP_CMD_PLACEHOLDER = "{cmd}"
    const val HTTP_TIMEOUT_SECONDS = 3L
    const val TCP_CONNECT_TIMEOUT_MS = 4000
    const val HTTP_PROBE_TIMEOUT_MS = 3500
    const val UDP_SOCKET_TIMEOUT_MS = 1500
    const val MIN_PORT = 1
    const val MAX_PORT = 65535
    const val MAX_HOSTNAME_LENGTH = 253

    // Security & Payload Bounds
    const val MAX_COMMAND_TOKEN_LENGTH = 16
    const val MAX_MANUAL_PAYLOAD_LENGTH = 256
    const val MAX_PROFILE_NAME_LENGTH = 40
    const val MAX_DEVICE_NAME_LENGTH = 48
    const val MAX_HTTP_PATH_LENGTH = 128
    const val MAX_LOG_LINE_LENGTH = 240
    const val MAX_HTTP_RESPONSE_BYTES = 2048L
    const val MAX_TELEMETRY_LOG_ENTRIES = 250
    const val INCOMING_FLOW_BUFFER_CAPACITY = 64
    const val CONNECTION_LOST_BUFFER_CAPACITY = 4

    // Drive Axis & Haptics
    const val DEFAULT_REPEAT_INTERVAL_MS = 100L
    const val AXIS_DEADZONE = 0.20f
    const val AXIS_EDGE_DETENT_THRESHOLD = 0.90f
    const val AXIS_LIMIT_MIN = 10
    const val AXIS_LIMIT_MAX = 100
    const val CONTROLLER_SCALE_SMALL = 0.84f
    const val CONTROLLER_SCALE_MEDIUM = 1.0f
    const val CONTROLLER_SCALE_LARGE = 1.14f

    // Dual Front Ultrasonic Sensor Thresholds (cm)
    const val ULTRASONIC_MIN_CM = 0
    const val ULTRASONIC_MAX_CM = 400
    const val ULTRASONIC_DANGER_CM = 20
    const val ULTRASONIC_CAUTION_CM = 40
    const val ULTRASONIC_FAR_CM = 120

    // Default Hardware Command Tokens (Arduino / ESP32)
    const val CMD_FORWARD = "F"
    const val CMD_BACKWARD = "B"
    const val CMD_LEFT = "L"
    const val CMD_RIGHT = "R"
    const val CMD_FORWARD_LEFT = "G"
    const val CMD_FORWARD_RIGHT = "I"
    const val CMD_BACKWARD_LEFT = "H"
    const val CMD_BACKWARD_RIGHT = "J"
    const val CMD_STOP = "S"
    const val CMD_HORN_ON = "V"
    const val CMD_HORN_OFF = "v"
    const val CMD_HAZARD_ON = "X"
    const val CMD_HAZARD_OFF = "x"
    const val CMD_ULTRASONIC_ON = "M"
    const val CMD_ULTRASONIC_OFF = "m"
}
