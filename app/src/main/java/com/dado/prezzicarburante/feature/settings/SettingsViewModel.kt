package com.dado.prezzicarburante.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dado.prezzicarburante.data.municipality.Municipality
import com.dado.prezzicarburante.data.municipality.MunicipalityCatalogue
import com.dado.prezzicarburante.data.nearby.nearbyRadiiKm
import com.dado.prezzicarburante.data.settings.AppSettings
import com.dado.prezzicarburante.data.settings.PreferredFuel
import com.dado.prezzicarburante.data.settings.PreferredServiceMode
import com.dado.prezzicarburante.data.settings.SettingsRead
import com.dado.prezzicarburante.data.settings.SettingsRepository
import com.dado.prezzicarburante.data.settings.SettingsWrite
import com.dado.prezzicarburante.data.settings.ThemePreference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal enum class SettingsStatus { Loading, Ready, ReadError, Resetting, ResetError }

internal enum class SettingsField { Theme, DeviceColors, Fuel, Radius, Mode, LpgMode, Municipality, FillUp }

internal enum class CatalogueStatus { Loading, Ready, Unavailable }

internal data class MunicipalityPickerState(
    val status: CatalogueStatus = CatalogueStatus.Loading,
    val selected: Municipality? = null,
    val query: String = "",
    val matches: List<Municipality> = emptyList(),
) {
    val options: List<String?>
        get() = when {
            status == CatalogueStatus.Loading -> emptyList()
            query.isBlank() -> listOf<String?>(null) + listOfNotNull(selected?.istatCode)
            else -> matches.map { it.istatCode }
        }

    fun municipalityFor(code: String?): Municipality? =
        selected?.takeIf { it.istatCode == code } ?: matches.firstOrNull { it.istatCode == code }
}

internal data class SettingsState(
    val status: SettingsStatus = SettingsStatus.Loading,
    val settings: AppSettings? = null,
    val writeErrors: Set<SettingsField> = emptySet(),
    // Keep a known reset across a failed read and its retry until DataStore confirms completion.
    val resetPending: Boolean = false,
    val municipality: MunicipalityPickerState = MunicipalityPickerState(),
)

internal class SettingsViewModel(
    private val repository: SettingsRepository,
    private val loadCatalogue: () -> MunicipalityCatalogue,
) : ViewModel() {
    private val current = MutableStateFlow(SettingsState())
    val state = current.asStateFlow()
    private val writes = Mutex()
    private var catalogue: MunicipalityCatalogue? = null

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
                            municipality = previous.municipality.copy(selected = resolveMunicipality(result.settings)),
                            resetPending = result.resetPending,
                        )
                        SettingsRead.ReadError -> previous.copy(
                            status = SettingsStatus.ReadError,
                            municipality = previous.municipality.copy(query = "", matches = emptyList()),
                        )
                    }
                }
            }
        }
    }

    private fun resolveMunicipality(settings: AppSettings?): Municipality? =
        settings?.defaultMunicipalityIstatCode?.let { catalogue?.findByIstatCode(it) }

    suspend fun prepareMunicipalities() {
        if (catalogue != null) return
        catalogue = try {
            withContext(Dispatchers.IO) { loadCatalogue() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        current.update {
            it.copy(municipality = MunicipalityPickerState(
                status = if (catalogue == null) CatalogueStatus.Unavailable else CatalogueStatus.Ready,
                selected = resolveMunicipality(it.settings),
            ))
        }
    }

    fun changeMunicipalityQuery(query: String) {
        val matches = if (query.isBlank()) emptyList() else catalogue?.suggestions(query).orEmpty()
        current.update { it.copy(municipality = it.municipality.copy(query = query, matches = matches)) }
    }

    fun changeDefaultMunicipality(code: String?) {
        if (code !in current.value.municipality.options) return
        changeMunicipalityQuery("")
        save(SettingsField.Municipality) { repository.setDefaultMunicipality(code) }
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

    fun changeFillUp(amount: Int?) = save(SettingsField.FillUp) { repository.setFillUpTenths(amount) }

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
