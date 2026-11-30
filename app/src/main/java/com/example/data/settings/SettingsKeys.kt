package com.example.data.settings

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * Strongly-typed DataStore preference keys for persisted controller, command-map,
 * and Wi-Fi connection settings.
 */
internal object SettingsKeys {
    val CONTROL_MODE = stringPreferencesKey("control_mode")
    val REPEAT_INTERVAL_MS = longPreferencesKey("repeat_interval_ms")
    val LINE_TERMINATOR = stringPreferencesKey("line_terminator")
    val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
    val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
    val DARK_MODE_ENABLED = booleanPreferencesKey("dark_mode_enabled")
    val APP_LANGUAGE = stringPreferencesKey("app_language")
    val RECEIVE_INCOMING_DATA = booleanPreferencesKey("receive_incoming_data")
    val CONTROLLER_SIZE = stringPreferencesKey("controller_size")
    val MAX_FORWARD_BACKWARD = intPreferencesKey("max_forward_backward")
    val MAX_LEFT_RIGHT = intPreferencesKey("max_left_right")
    val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")

    // Cockpit optional visibility flags
    val SHOW_HAZARD_BUTTON = booleanPreferencesKey("show_hazard_button")
    val SHOW_COMMAND_AND_TERMINAL = booleanPreferencesKey("show_command_and_terminal")
    val SHOW_ULTRASONIC_HUD = booleanPreferencesKey("show_ultrasonic_hud")
    val SHOW_LIVE_LOG_OVERLAY = booleanPreferencesKey("show_live_log_overlay")

    // Vehicle hardware command tokens
    val CMD_FORWARD = stringPreferencesKey("cmd_forward")
    val CMD_BACKWARD = stringPreferencesKey("cmd_backward")
    val CMD_LEFT = stringPreferencesKey("cmd_left")
    val CMD_RIGHT = stringPreferencesKey("cmd_right")
    val CMD_FWD_LEFT = stringPreferencesKey("cmd_fwd_left")
    val CMD_FWD_RIGHT = stringPreferencesKey("cmd_fwd_right")
    val CMD_BWD_LEFT = stringPreferencesKey("cmd_bwd_left")
    val CMD_BWD_RIGHT = stringPreferencesKey("cmd_bwd_right")
    val CMD_STOP = stringPreferencesKey("cmd_stop")
    val CMD_HORN_ON = stringPreferencesKey("cmd_horn_on")
    val CMD_HORN_OFF = stringPreferencesKey("cmd_horn_off")
    val CMD_HAZARD_ON = stringPreferencesKey("cmd_hazard_on")
    val CMD_HAZARD_OFF = stringPreferencesKey("cmd_hazard_off")
    val CMD_ULTRASONIC_ON = stringPreferencesKey("cmd_ultrasonic_on")
    val CMD_ULTRASONIC_OFF = stringPreferencesKey("cmd_ultrasonic_off")

    // Last Wi-Fi configuration & saved profiles
    val WIFI_HOST = stringPreferencesKey("wifi_host")
    val WIFI_PORT = intPreferencesKey("wifi_port")
    val WIFI_PROTOCOL = stringPreferencesKey("wifi_protocol")
    val WIFI_HTTP_PATH = stringPreferencesKey("wifi_http_path")
    val WIFI_PROFILES_JSON = stringPreferencesKey("wifi_profiles_json")
}
