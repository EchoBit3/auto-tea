package com.example.data.settings

import com.example.config.RoverDefaults
import com.example.model.WifiProfile
import com.example.model.WifiProtocol
import com.example.security.SecurityValidators
import org.json.JSONArray
import org.json.JSONObject

/**
 * Serializes and deserializes saved Wi-Fi hardware profiles to JSON for DataStore.
 * Validates persisted entries on read so corrupted or tampered local data falls back safely.
 */
internal object WifiProfileSerializer {

    private const val KEY_ID = "id"
    private const val KEY_NAME = "name"
    private const val KEY_HOST = "host"
    private const val KEY_PORT = "port"
    private const val KEY_PROTOCOL = "protocol"
    private const val KEY_HTTP_PATH = "httpPathTemplate"
    private const val FALLBACK_PROFILE_NAME = "Perfil Wi-Fi"

    fun toJson(profiles: List<WifiProfile>): String {
        val array = JSONArray()
        profiles.forEach { profile ->
            val obj = JSONObject().apply {
                put(KEY_ID, profile.id)
                put(KEY_NAME, SecurityValidators.sanitizeProfileName(profile.name).ifEmpty { FALLBACK_PROFILE_NAME })
                put(KEY_HOST, profile.host)
                put(KEY_PORT, profile.port)
                put(KEY_PROTOCOL, profile.protocol.name)
                put(KEY_HTTP_PATH, profile.httpPathTemplate)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun fromJson(json: String): List<WifiProfile> {
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (index in 0 until array.length()) {
                    val obj = array.getJSONObject(index)
                    val protocol = WifiProtocol.entries.firstOrNull {
                        it.name == obj.optString(KEY_PROTOCOL)
                    } ?: WifiProtocol.TCP
                    val rawHost = obj.optString(KEY_HOST, RoverDefaults.DEFAULT_WIFI_HOST)
                    val rawPort = obj.optInt(KEY_PORT, protocol.defaultPort)
                    val rawPath = obj.optString(KEY_HTTP_PATH, RoverDefaults.DEFAULT_HTTP_PATH_TEMPLATE)
                    val validated = SecurityValidators.validateWifiTarget(rawHost, rawPort, rawPath).getOrNull()
                    val safeName = SecurityValidators.sanitizeProfileName(
                        obj.optString(KEY_NAME, FALLBACK_PROFILE_NAME)
                    ).ifEmpty { FALLBACK_PROFILE_NAME }
                    add(
                        WifiProfile(
                            id = obj.optString(KEY_ID, index.toString()),
                            name = safeName,
                            host = validated?.host ?: RoverDefaults.DEFAULT_WIFI_HOST,
                            port = validated?.port ?: protocol.defaultPort,
                            protocol = protocol,
                            httpPathTemplate = validated?.httpPathTemplate ?: RoverDefaults.DEFAULT_HTTP_PATH_TEMPLATE
                        )
                    )
                }
            }
        }.getOrElse { defaultProfiles() }
    }

    fun defaultProfiles(): List<WifiProfile> = listOf(
        WifiProfile(
            id = "preset_esp32_ap_tcp",
            name = "ESP32 AP (TCP)",
            host = RoverDefaults.DEFAULT_WIFI_HOST,
            port = RoverDefaults.DEFAULT_TCP_PORT,
            protocol = WifiProtocol.TCP,
            httpPathTemplate = RoverDefaults.DEFAULT_HTTP_PATH_TEMPLATE
        ),
        WifiProfile(
            id = "preset_nodemcu_http",
            name = "ESP8266 Car (HTTP)",
            host = RoverDefaults.DEFAULT_WIFI_HOST,
            port = RoverDefaults.DEFAULT_HTTP_PORT,
            protocol = WifiProtocol.HTTP,
            httpPathTemplate = RoverDefaults.DEFAULT_HTTP_PATH_TEMPLATE
        ),
        WifiProfile(
            id = "preset_rover_udp",
            name = "Rover Baja Latencia (UDP)",
            host = RoverDefaults.DEFAULT_WIFI_HOST,
            port = RoverDefaults.DEFAULT_UDP_PORT,
            protocol = WifiProtocol.UDP,
            httpPathTemplate = RoverDefaults.DEFAULT_HTTP_PATH_TEMPLATE
        )
    )
}
