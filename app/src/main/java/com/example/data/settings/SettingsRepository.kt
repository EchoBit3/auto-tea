package com.example.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.example.config.RoverDefaults
import com.example.model.AppLanguage
import com.example.model.CockpitVisibilityConfig
import com.example.model.CommandMap
import com.example.model.ControlMode
import com.example.model.ControllerSettings
import com.example.model.ControllerSize
import com.example.model.LineTerminator
import com.example.model.WifiConfig
import com.example.model.WifiProfile
import com.example.model.WifiProtocol
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.roverDataStore: DataStore<Preferences> by preferencesDataStore(
    name = RoverDefaults.DATASTORE_NAME
)

/**
 * Persists controller preferences, hardware command tokens, and saved Wi-Fi profiles
 * in Jetpack DataStore using strict bounds and safe fallback values.
 */
class SettingsRepository(private val context: Context) {

    val settingsFlow: Flow<ControllerSettings> = context.roverDataStore.data.map { prefs ->
        val limitRange = RoverDefaults.AXIS_LIMIT_MIN..RoverDefaults.AXIS_LIMIT_MAX
        ControllerSettings(
            controlMode = parseEnum(prefs[SettingsKeys.CONTROL_MODE], ControlMode.BASIC),
            repeatIntervalMs = prefs[SettingsKeys.REPEAT_INTERVAL_MS] ?: RoverDefaults.DEFAULT_REPEAT_INTERVAL_MS,
            lineTerminator = parseEnum(prefs[SettingsKeys.LINE_TERMINATOR], LineTerminator.NONE),
            vibrationEnabled = prefs[SettingsKeys.VIBRATION_ENABLED] ?: true,
            hapticFeedbackEnabled = prefs[SettingsKeys.HAPTIC_ENABLED] ?: true,
            darkModeEnabled = prefs[SettingsKeys.DARK_MODE_ENABLED] ?: true,
            language = parseEnum(prefs[SettingsKeys.APP_LANGUAGE], AppLanguage.SPANISH),
            receiveIncomingData = prefs[SettingsKeys.RECEIVE_INCOMING_DATA] ?: true,
            controllerSize = parseEnum(prefs[SettingsKeys.CONTROLLER_SIZE], ControllerSize.MEDIUM),
            maxForwardBackward = (prefs[SettingsKeys.MAX_FORWARD_BACKWARD] ?: RoverDefaults.AXIS_LIMIT_MAX)
                .coerceIn(limitRange),
            maxLeftRight = (prefs[SettingsKeys.MAX_LEFT_RIGHT] ?: RoverDefaults.AXIS_LIMIT_MAX)
                .coerceIn(limitRange),
            keepScreenOn = prefs[SettingsKeys.KEEP_SCREEN_ON] ?: true,
            visibility = CockpitVisibilityConfig(
                showHazardButton = prefs[SettingsKeys.SHOW_HAZARD_BUTTON] ?: true,
                showCommandAndTerminal = prefs[SettingsKeys.SHOW_COMMAND_AND_TERMINAL] ?: false,
                showUltrasonicHud = prefs[SettingsKeys.SHOW_ULTRASONIC_HUD] ?: true,
                showLiveLogOverlay = prefs[SettingsKeys.SHOW_LIVE_LOG_OVERLAY] ?: false
            ),
            commandMap = readCommandMap(prefs)
        )
    }

    val wifiConfigFlow: Flow<WifiConfig> = context.roverDataStore.data.map { prefs ->
        val protocol = parseEnum(prefs[SettingsKeys.WIFI_PROTOCOL], WifiProtocol.TCP)
        WifiConfig(
            host = prefs[SettingsKeys.WIFI_HOST] ?: RoverDefaults.DEFAULT_WIFI_HOST,
            port = prefs[SettingsKeys.WIFI_PORT] ?: protocol.defaultPort,
            protocol = protocol,
            httpPathTemplate = prefs[SettingsKeys.WIFI_HTTP_PATH] ?: RoverDefaults.DEFAULT_HTTP_PATH_TEMPLATE
        )
    }

    val wifiProfilesFlow: Flow<List<WifiProfile>> = context.roverDataStore.data.map { prefs ->
        val raw = prefs[SettingsKeys.WIFI_PROFILES_JSON] ?: return@map WifiProfileSerializer.defaultProfiles()
        WifiProfileSerializer.fromJson(raw)
    }

    suspend fun updateSettings(settings: ControllerSettings) {
        val limitRange = RoverDefaults.AXIS_LIMIT_MIN..RoverDefaults.AXIS_LIMIT_MAX
        context.roverDataStore.edit { prefs ->
            prefs[SettingsKeys.CONTROL_MODE] = settings.controlMode.name
            prefs[SettingsKeys.REPEAT_INTERVAL_MS] = settings.repeatIntervalMs
            prefs[SettingsKeys.LINE_TERMINATOR] = settings.lineTerminator.name
            prefs[SettingsKeys.VIBRATION_ENABLED] = settings.vibrationEnabled
            prefs[SettingsKeys.HAPTIC_ENABLED] = settings.hapticFeedbackEnabled
            prefs[SettingsKeys.DARK_MODE_ENABLED] = settings.darkModeEnabled
            prefs[SettingsKeys.APP_LANGUAGE] = settings.language.name
            prefs[SettingsKeys.RECEIVE_INCOMING_DATA] = settings.receiveIncomingData
            prefs[SettingsKeys.CONTROLLER_SIZE] = settings.controllerSize.name
            prefs[SettingsKeys.MAX_FORWARD_BACKWARD] = settings.maxForwardBackward.coerceIn(limitRange)
            prefs[SettingsKeys.MAX_LEFT_RIGHT] = settings.maxLeftRight.coerceIn(limitRange)
            prefs[SettingsKeys.KEEP_SCREEN_ON] = settings.keepScreenOn
            prefs[SettingsKeys.SHOW_HAZARD_BUTTON] = settings.visibility.showHazardButton
            prefs[SettingsKeys.SHOW_COMMAND_AND_TERMINAL] = settings.visibility.showCommandAndTerminal
            prefs[SettingsKeys.SHOW_ULTRASONIC_HUD] = settings.visibility.showUltrasonicHud
            prefs[SettingsKeys.SHOW_LIVE_LOG_OVERLAY] = settings.visibility.showLiveLogOverlay
            writeCommandMap(prefs, settings.commandMap)
        }
    }

    suspend fun saveLastWifiConfig(config: WifiConfig) {
        context.roverDataStore.edit { prefs ->
            prefs[SettingsKeys.WIFI_HOST] = config.host
            prefs[SettingsKeys.WIFI_PORT] = config.port
            prefs[SettingsKeys.WIFI_PROTOCOL] = config.protocol.name
            prefs[SettingsKeys.WIFI_HTTP_PATH] = config.httpPathTemplate
        }
    }

    suspend fun saveWifiProfiles(profiles: List<WifiProfile>) {
        context.roverDataStore.edit { prefs ->
            prefs[SettingsKeys.WIFI_PROFILES_JSON] = WifiProfileSerializer.toJson(profiles)
        }
    }

    private fun readCommandMap(prefs: Preferences): CommandMap {
        val defaults = CommandMap()
        return CommandMap(
            forward = prefs[SettingsKeys.CMD_FORWARD] ?: defaults.forward,
            backward = prefs[SettingsKeys.CMD_BACKWARD] ?: defaults.backward,
            left = prefs[SettingsKeys.CMD_LEFT] ?: defaults.left,
            right = prefs[SettingsKeys.CMD_RIGHT] ?: defaults.right,
            forwardLeft = prefs[SettingsKeys.CMD_FWD_LEFT] ?: defaults.forwardLeft,
            forwardRight = prefs[SettingsKeys.CMD_FWD_RIGHT] ?: defaults.forwardRight,
            backwardLeft = prefs[SettingsKeys.CMD_BWD_LEFT] ?: defaults.backwardLeft,
            backwardRight = prefs[SettingsKeys.CMD_BWD_RIGHT] ?: defaults.backwardRight,
            stop = prefs[SettingsKeys.CMD_STOP] ?: defaults.stop,
            hornOn = prefs[SettingsKeys.CMD_HORN_ON] ?: defaults.hornOn,
            hornOff = prefs[SettingsKeys.CMD_HORN_OFF] ?: defaults.hornOff,
            hazardOn = prefs[SettingsKeys.CMD_HAZARD_ON] ?: defaults.hazardOn,
            hazardOff = prefs[SettingsKeys.CMD_HAZARD_OFF] ?: defaults.hazardOff,
            ultrasonicOn = prefs[SettingsKeys.CMD_ULTRASONIC_ON] ?: defaults.ultrasonicOn,
            ultrasonicOff = prefs[SettingsKeys.CMD_ULTRASONIC_OFF] ?: defaults.ultrasonicOff
        )
    }

    private fun writeCommandMap(prefs: MutablePreferences, map: CommandMap) {
        prefs[SettingsKeys.CMD_FORWARD] = map.forward
        prefs[SettingsKeys.CMD_BACKWARD] = map.backward
        prefs[SettingsKeys.CMD_LEFT] = map.left
        prefs[SettingsKeys.CMD_RIGHT] = map.right
        prefs[SettingsKeys.CMD_FWD_LEFT] = map.forwardLeft
        prefs[SettingsKeys.CMD_FWD_RIGHT] = map.forwardRight
        prefs[SettingsKeys.CMD_BWD_LEFT] = map.backwardLeft
        prefs[SettingsKeys.CMD_BWD_RIGHT] = map.backwardRight
        prefs[SettingsKeys.CMD_STOP] = map.stop
        prefs[SettingsKeys.CMD_HORN_ON] = map.hornOn
        prefs[SettingsKeys.CMD_HORN_OFF] = map.hornOff
        prefs[SettingsKeys.CMD_HAZARD_ON] = map.hazardOn
        prefs[SettingsKeys.CMD_HAZARD_OFF] = map.hazardOff
        prefs[SettingsKeys.CMD_ULTRASONIC_ON] = map.ultrasonicOn
        prefs[SettingsKeys.CMD_ULTRASONIC_OFF] = map.ultrasonicOff
    }

    private inline fun <reified T : Enum<T>> parseEnum(rawName: String?, default: T): T =
        enumValues<T>().firstOrNull { it.name == rawName } ?: default
}
