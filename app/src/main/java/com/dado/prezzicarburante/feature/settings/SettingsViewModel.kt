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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal enum class SettingsStatus { Loading, Ready, ReadError, Resetting, ResetError }

internal enum class SettingsField { Theme, DeviceColors, Fuel, Radius, Mode, LpgMode }

internal data class SettingsState(
    val status: SettingsStatus = SettingsStatus.Loading,
    val settings: AppSettings? = null,
    val writeErrors: Set<SettingsField> = emptySet(),
    // Keep a known reset across a failed read and its retry until DataStore confirms completion.
    val resetPending: Boolean = false,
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
                        is SettingsRead.Loaded -> previous.copy(
                            status = when {
                                !result.resetPending -> SettingsStatus.Ready
                                previous.status == SettingsStatus.ResetError -> SettingsStatus.ResetError
                                else -> SettingsStatus.Resetting
                            },
                            settings = result.settings,
                            resetPending = result.resetPending,
                        )
                        SettingsRead.ReadError -> previous.copy(status = SettingsStatus.ReadError)
                    }
                }
            }
        }
    }

    suspend fun finishSearchReset(clear: suspend (AppSettings) -> Unit) {
        writes.withLock {
            if (current.value.status != SettingsStatus.Resetting) return
            try {
                // Earlier queued writes can finish before their values reach the UI.
                val saved = checkNotNull(repository.settings.first() as? SettingsRead.Loaded)
                if (!saved.resetPending) return
                clear(saved.settings)
                repository.acknowledgeSearchReset()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                current.update { it.copy(status = SettingsStatus.ResetError) }
            }
        }
    }

    fun retryReset() {
        if (current.value.status == SettingsStatus.ResetError) {
            current.update { it.copy(status = SettingsStatus.Resetting) }
        }
    }

    fun changeTheme(theme: ThemePreference) = save(SettingsField.Theme) { repository.setTheme(theme) }

    fun changeDeviceColors(enabled: Boolean) = save(SettingsField.DeviceColors) { repository.setDeviceColors(enabled) }

    fun changeFuel(fuel: PreferredFuel) = save(SettingsField.Fuel) { repository.setFuel(fuel) }

    fun changeRadius(radiusKm: Int) {
        if (radiusKm in nearbyRadiiKm) save(SettingsField.Radius) { repository.setRadiusKm(radiusKm) }
    }

    fun changeMode(mode: PreferredServiceMode) = save(SettingsField.Mode) { repository.setMode(mode) }

    fun changeLpgMode(mode: PreferredServiceMode) = save(SettingsField.LpgMode) { repository.setLpgMode(mode) }

    private fun save(field: SettingsField, write: suspend () -> SettingsWrite) {
        val status = current.value.status
        if (status != SettingsStatus.Ready && status != SettingsStatus.Resetting) return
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
