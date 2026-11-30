package com.example.viewmodel

import com.example.data.settings.SettingsRepository
import com.example.model.LogDirection
import com.example.model.WifiConfig
import com.example.model.WifiProfile
import com.example.security.SecurityValidators
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Validates and persists named Wi-Fi hardware profiles via [SettingsRepository].
 */
internal class WifiProfileCoordinator(
    private val scope: CoroutineScope,
    private val uiState: MutableStateFlow<RoverUiState>,
    private val settingsRepository: SettingsRepository,
    private val onLog: (LogDirection, String) -> Unit
) {

    fun saveProfile(rawName: String, config: WifiConfig) {
        val cleanName = SecurityValidators.sanitizeProfileName(rawName)
        if (cleanName.isEmpty()) return
        val validated = SecurityValidators.validateWifiTarget(
            rawHost = config.host,
            port = config.port,
            rawHttpPathTemplate = config.httpPathTemplate
        ).getOrElse { err ->
            onLog(LogDirection.ERR, err.message ?: "Configuración Wi-Fi inválida")
            return
        }
        val profile = WifiProfile(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            host = validated.host,
            port = validated.port,
            protocol = config.protocol,
            httpPathTemplate = validated.httpPathTemplate
        )
        val updated = listOf(profile) + uiState.value.wifiProfiles
        scope.launch {
            settingsRepository.saveWifiProfiles(updated)
            onLog(LogDirection.SYS, "Perfil Wi-Fi guardado: $cleanName (${validated.host}:${validated.port})")
        }
    }

    fun deleteProfile(profileId: String) {
        val updated = uiState.value.wifiProfiles.filterNot { it.id == profileId }
        scope.launch { settingsRepository.saveWifiProfiles(updated) }
    }
}
