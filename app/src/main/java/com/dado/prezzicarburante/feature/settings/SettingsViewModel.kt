package com.dado.prezzicarburante.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dado.prezzicarburante.data.nearby.nearbyRadiiKm
import com.dado.prezzicarburante.data.settings.AppSettings
import com.dado.prezzicarburante.data.settings.PreferredFuel
import com.dado.prezzicarburante.data.settings.PreferredServiceMode
import com.dado.prezzicarburante.data.settings.SettingsRead
import com.dado.prezzicarburante.data.settings.SettingsRepository
import com.dado.prezzicarburante.data.settings.SettingsWrite
import com.dado.prezzicarburante.data.settings.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal enum class SettingsStatus { Loading, Ready, ReadError }

internal enum class SettingsField { Theme, Fuel, Radius, Mode, LpgMode }

internal data class SettingsState(
    val status: SettingsStatus = SettingsStatus.Loading,
    val settings: AppSettings? = null,
    val writeErrors: Set<SettingsField> = emptySet(),
)

internal class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {
    private val current = MutableStateFlow(SettingsState())
    val state = current.asStateFlow()
    private val writes = Mutex()

    init {
        observeSettings()
    }

    fun retryRead() {
        if (current.value.status != SettingsStatus.ReadError) return
        current.update { it.copy(status = SettingsStatus.Loading) }
        observeSettings()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            repository.settings.collect { result ->
                current.update { previous ->
                    when (result) {
                        is SettingsRead.Loaded -> previous.copy(status = SettingsStatus.Ready, settings = result.settings)
                        SettingsRead.ReadError -> previous.copy(status = SettingsStatus.ReadError)
                    }
                }
            }
        }
    }

    fun changeTheme(theme: ThemePreference) = save(SettingsField.Theme) { repository.setTheme(theme) }

    fun changeFuel(fuel: PreferredFuel) = save(SettingsField.Fuel) { repository.setFuel(fuel) }

    fun changeRadius(radiusKm: Int) {
        if (radiusKm in nearbyRadiiKm) save(SettingsField.Radius) { repository.setRadiusKm(radiusKm) }
    }

    fun changeMode(mode: PreferredServiceMode) = save(SettingsField.Mode) { repository.setMode(mode) }

    fun changeLpgMode(mode: PreferredServiceMode) = save(SettingsField.LpgMode) { repository.setLpgMode(mode) }

    private fun save(field: SettingsField, write: suspend () -> SettingsWrite) {
        if (current.value.status != SettingsStatus.Ready) return
        viewModelScope.launch {
            // Preserve selection order even when the user switches back before the first write finishes.
            writes.withLock {
                val result = write()
                current.update { previous ->
                    val errors = when (result) {
                        SettingsWrite.Saved -> previous.writeErrors - field
                        SettingsWrite.WriteError -> previous.writeErrors + field
                    }
                    previous.copy(writeErrors = errors)
                }
            }
        }
    }
}
