package com.dado.prezzicarburante.feature.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.viewModelScope
import com.dado.prezzicarburante.applySearchSettings
import com.dado.prezzicarburante.data.cache.LastSearchDao
import com.dado.prezzicarburante.data.cache.LastSearchRepository
import com.dado.prezzicarburante.data.municipality.MunicipalityCatalogue
import com.dado.prezzicarburante.data.settings.AppSettings
import com.dado.prezzicarburante.data.settings.PreferredFuel
import com.dado.prezzicarburante.data.settings.PreferredServiceMode
import com.dado.prezzicarburante.data.settings.SettingsRepository
import com.dado.prezzicarburante.data.settings.SettingsWrite
import com.dado.prezzicarburante.data.settings.ThemePreference
import com.dado.prezzicarburante.feature.map.mapSearchResults
import com.dado.prezzicarburante.feature.search.MunicipalitySearchViewModel
import com.dado.prezzicarburante.feature.search.NearbySearchViewModel
import com.dado.prezzicarburante.feature.search.NearbyStatus
import com.dado.prezzicarburante.feature.search.SearchForm
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.SearchStatus
import com.dado.prezzicarburante.feature.search.ServiceMode
import com.dado.prezzicarburante.feature.search.searchDefaults
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/** Exercise the real repository with controlled I/O failures and a suspended first write. */
internal suspend fun verifySettingsViewModel(loadCatalogue: () -> MunicipalityCatalogue) = withContext(Dispatchers.Main) {
    val store = ControlledSettingsStore()
    val repository = SettingsRepository(store)
    var failCatalogue = true
    val model = SettingsViewModel(repository) {
        if (failCatalogue) throw IOException("Simulated catalogue failure")
        loadCatalogue()
    }
    try {
        withTimeout(15_000) {
            check(model.state.value == SettingsState())
            model.changeTheme(ThemePreference.Dark)
            store.allowRead.complete(Unit)
            model.state.first { it.status == SettingsStatus.ReadError }
            model.changeFuel(PreferredFuel.Diesel)
            check(store.writes == 0)

            store.values.value = emptyPreferences()
            model.retryRead()
            val initial = SettingsState(SettingsStatus.Ready, AppSettings())
            check(model.state.first { it.status == SettingsStatus.Ready } == initial)
            model.changeRadius(0)
            check(store.writes == 0)

            model.changeTheme(ThemePreference.Dark)
            store.writeStarted.await()
            model.changeTheme(ThemePreference.System)
            model.changeFuel(PreferredFuel.Lpg)
            model.changeRadius(20)
            model.changeMode(PreferredServiceMode.Self)
            check(model.state.value == initial && store.writes == 1)
            store.allowWrite.complete(Unit)
            val saved = AppSettings(ThemePreference.System, PreferredFuel.Lpg, 20, PreferredServiceMode.Self)
            check(model.state.first { it.settings == saved }.writeErrors.isEmpty())
            check(store.writes == 5)
            var clears = 0
            suspend fun completeReset() {
                model.state.first { it.status == SettingsStatus.Resetting }
                model.finishSearchReset { confirmed ->
                    check(confirmed == model.state.value.settings)
                    clears++
                }
                model.state.first { it.status == SettingsStatus.Ready }
            }
            completeReset()
            check(clears == 1)
            model.changeFuel(saved.fuel)
            model.changeTheme(ThemePreference.Light)
            model.state.first { it.settings?.theme == ThemePreference.Light }
            check(model.state.value.status == SettingsStatus.Ready)
            model.changeTheme(ThemePreference.System)
            model.state.first { it.settings == saved }
            val lpg = checkNotNull(model.state.value.settings).searchDefaults()
            check(lpg.initialMode == ServiceMode.Served && lpg.mode == ServiceMode.Self)
            for (mode in PreferredServiceMode.entries) {
                check(saved.copy(mode = mode).searchDefaults().initialMode == ServiceMode.Served)
            }

            store.failNextWrite = true
            model.changeTheme(ThemePreference.Light)
            val failed = model.state.first { it.writeErrors == setOf(SettingsField.Theme) }
            check(failed.status == SettingsStatus.Ready && failed.settings == saved)
            model.changeRadius(15)
            val updated = saved.copy(radiusKm = 15)
            check(model.state.first { it.settings == updated }.writeErrors == failed.writeErrors)
            model.finishSearchReset { throw IOException("Simulated Room failure") }
            check(model.state.value.status == SettingsStatus.ResetError)
            model.retryReset()
            store.failNextWrite = true
            model.finishSearchReset { clears++ }
            check(model.state.value.status == SettingsStatus.ResetError)
            model.retryReset()
            completeReset()
            check(clears == 3)
            model.changeTheme(ThemePreference.Light)
            val recovered = updated.copy(theme = ThemePreference.Light)
            model.state.first { it.settings == recovered && it.writeErrors.isEmpty() }

            // A failed refresh preserves the last confirmed settings until collection resumes.
            val snapshot = checkNotNull(store.values.value)
            store.values.value = null
            check(model.state.first { it.status == SettingsStatus.ReadError }.settings == recovered)
            store.values.value = snapshot
            model.retryRead()
            check(model.state.first { it.status == SettingsStatus.Ready }.settings == recovered)
            val writesBefore = store.writes
            check(repository.setFuel(PreferredFuel.Methane) == SettingsWrite.Saved)
            val external = model.state.first { it.settings?.fuel == PreferredFuel.Methane }
            check(external == initial.copy(
                status = SettingsStatus.Resetting, settings = recovered.copy(fuel = PreferredFuel.Methane), resetPending = true,
            ))
            check(checkNotNull(external.settings).searchDefaults().initialMode == ServiceMode.Self)
            check(store.writes == writesBefore + 1)
            // A read failure must not unlock navigation after a reset has already been observed.
            val pending = checkNotNull(store.values.value)
            store.values.value = null
            check(model.state.first { it.status == SettingsStatus.ReadError }.resetPending)
            store.values.value = pending
            model.retryRead()
            check(model.state.first { it.status == SettingsStatus.Resetting }.resetPending)
            completeReset()
            check(!model.state.value.resetPending)

            model.changeFuel(PreferredFuel.Lpg)
            model.state.first { it.settings == recovered }
            completeReset()
            store.failNextWrite = true
            model.changeLpgMode(PreferredServiceMode.Both)
            val lpgError = model.state.first { SettingsField.LpgMode in it.writeErrors }
            check(lpgError.settings == recovered && SettingsField.Mode !in lpgError.writeErrors)
            check(lpgError.status == SettingsStatus.Ready)
            model.changeLpgMode(PreferredServiceMode.Both)
            val custom = recovered.copy(lpgMode = PreferredServiceMode.Both)
            model.state.first { it.settings == custom && it.writeErrors.isEmpty() }
            check(custom.searchDefaults().initialMode == ServiceMode.Both)
            completeReset()
            model.changeFuel(PreferredFuel.Petrol)
            val petrol = model.state.first { it.settings == custom.copy(fuel = PreferredFuel.Petrol) }
            check(checkNotNull(petrol.settings).searchDefaults().initialMode == ServiceMode.Self)
            completeReset()
            model.changeFuel(PreferredFuel.Lpg)
            model.state.first { it.settings == custom }
            completeReset()

            store.failNextWrite = true
            model.changeDeviceColors(true)
            val paletteError = model.state.first { it.writeErrors == setOf(SettingsField.DeviceColors) }
            check(paletteError.settings == custom && !paletteError.resetPending)
            model.changeDeviceColors(true)
            val dynamic = custom.copy(useDeviceColors = true)
            val enabled = model.state.first { it.settings == dynamic && it.writeErrors.isEmpty() }
            check(enabled.status == SettingsStatus.Ready && !enabled.resetPending)
            check(dynamic.searchDefaults() == custom.searchDefaults())
            model.changeTheme(ThemePreference.System)
            val system = dynamic.copy(theme = ThemePreference.System)
            check(!model.state.first { it.settings == system }.resetPending)
            model.changeDeviceColors(false)
            check(!model.state.first { it.settings == system.copy(useDeviceColors = false) }.resetPending)

            check(repository.setDefaultMunicipality("999999") == SettingsWrite.Saved)
            completeReset()
            val beforeLookup = store.writes
            model.prepareMunicipalities()
            check(model.state.value.municipality.status == CatalogueStatus.Unavailable)
            failCatalogue = false
            model.prepareMunicipalities()
            val picker = model.state.value.municipality
            check(picker.status == CatalogueStatus.Ready && picker.selected == null)
            check(model.state.value.settings?.defaultMunicipalityIstatCode == "999999")
            check(picker.options == listOf<String?>(null))
            model.changeMunicipalityQuery("Arese")
            check("015009" in model.state.value.municipality.options)
            model.changeMunicipalityQuery("zzzzzzzz")
            check(model.state.value.municipality.options.isEmpty())
            model.changeDefaultMunicipality("015009")
            model.changeMunicipalityQuery("")
            check(store.writes == beforeLookup && model.state.value.municipality == picker)

            model.changeDefaultMunicipality(null)
            completeReset()
            check(model.state.value.settings?.defaultMunicipalityIstatCode == null)
            model.changeMunicipalityQuery("Arese")
            model.changeDefaultMunicipality("015009")
            completeReset()
            val arese = model.state.value.municipality
            check(arese.selected?.istatCode == "015009" && arese.query.isEmpty())
            model.changeDefaultMunicipality("015009")
            model.changeTheme(ThemePreference.Dark)
            check(!model.state.first { it.settings?.theme == ThemePreference.Dark }.resetPending)

            store.failNextWrite = true
            model.changeMunicipalityQuery("Milano")
            model.changeDefaultMunicipality("015146")
            val error = model.state.first { SettingsField.Municipality in it.writeErrors }
            check(error.municipality == arese && !error.resetPending)
            model.changeMunicipalityQuery("Milano")
            model.changeDefaultMunicipality("015146")
            completeReset()
            check(model.state.value.municipality.selected?.istatCode == "015146")
            check(model.state.value.writeErrors.isEmpty())
            model.changeDefaultMunicipality(null)
            completeReset()
            check(model.state.value.municipality == picker)
        }
    } finally {
        model.viewModelScope.cancel()
    }
}

private enum class RecoveryCase { FuelOnly, MunicipalityDraft, NearbyDraft, InterruptedReset }

/** Reuse the populated Room snapshot until the final retry confirms an interrupted reset. */
internal suspend fun verifySearchSettingsRecovery(dao: LastSearchDao, catalogue: MunicipalityCatalogue) =
    withContext(Dispatchers.Main) {
        verifyRetry(dao, catalogue, RecoveryCase.FuelOnly)
        verifyRetry(dao, catalogue, RecoveryCase.MunicipalityDraft)
        verifyRetry(dao, catalogue, RecoveryCase.NearbyDraft)
        verifyRetry(dao, catalogue, RecoveryCase.InterruptedReset)
    }

private suspend fun verifyRetry(dao: LastSearchDao, catalogue: MunicipalityCatalogue, scenario: RecoveryCase) =
    withTimeout(15_000) {
        val snapshot = checkNotNull(dao.read())
        check(snapshot.search.radiusKm != null && snapshot.stations.isNotEmpty())
        val store = ControlledSettingsStore()
        store.allowRead.complete(Unit)
        store.allowWrite.complete(Unit)
        store.values.value = emptyPreferences()
        val repository = SettingsRepository(store)
        check(repository.setFuel(PreferredFuel.Diesel) == SettingsWrite.Saved)
        check(repository.setMode(PreferredServiceMode.Served) == SettingsWrite.Saved)
        check(repository.setRadiusKm(20) == SettingsWrite.Saved)
        repository.acknowledgeSearchReset()
        // Only the default municipality change should leave a reset pending.
        check(repository.setDefaultMunicipality("015146") == SettingsWrite.Saved)
        if (scenario != RecoveryCase.InterruptedReset) repository.acknowledgeSearchReset()
        val saved = checkNotNull(store.values.value)
        val writes = store.writes
        store.values.value = null
        val model = SettingsViewModel(repository) { catalogue }
        val cache = LastSearchRepository(dao)
        val town = MunicipalitySearchViewModel(cache, { catalogue }, { error("Unexpected boundary lookup") })
        val nearby = NearbySearchViewModel(cache, { error("Unexpected location lookup") }) {
            error("Unexpected nearby search")
        }
        try {
            model.state.first { it.status == SettingsStatus.ReadError }
            applySearchSettings(model, town, nearby)
            val blank = town.state.first { it.status != SearchStatus.Restoring }
            check(blank == SearchForm(status = SearchStatus.HistoryUnavailable))
            check(nearby.state.value.status == NearbyStatus.Hidden)
            check(mapSearchResults(blank, nearby.state.value) == null && dao.read() == snapshot)

            when (scenario) {
                RecoveryCase.FuelOnly -> town.changeFuel(SearchFuel.Methane)
                RecoveryCase.NearbyDraft -> {
                    nearby.open(blank)
                    nearby.changeFuel(SearchFuel.Lpg)
                    nearby.changeMode(ServiceMode.Self)
                    nearby.changeRadius(5)
                }
                RecoveryCase.MunicipalityDraft, RecoveryCase.InterruptedReset -> {
                    town.changeTown("Arese")
                    town.selectMunicipality("015009")
                    town.changeFuel(SearchFuel.Methane)
                    town.changeMode(ServiceMode.Self)
                    check(town.state.value.canSearch)
                }
            }
            val townDraft = town.state.value
            val nearbyDraft = nearby.state.value
            store.values.value = saved
            model.retryRead()
            if (scenario == RecoveryCase.InterruptedReset) {
                check(model.state.first { it.status == SettingsStatus.Resetting }.resetPending)
                applySearchSettings(model, town, nearby)
            }
            check(!model.state.first { it.status == SettingsStatus.Ready }.resetPending)
            applySearchSettings(model, town, nearby)
            if (scenario == RecoveryCase.InterruptedReset) {
                check(dao.read() == null)
            } else {
                check(dao.read() == snapshot && store.writes == writes)
            }
            check(mapSearchResults(town.state.value, nearby.state.value) == null)
            val defaults = SearchForm(fuel = SearchFuel.Diesel, mode = ServiceMode.Served)
            val expectedTown = when (scenario) {
                RecoveryCase.FuelOnly -> townDraft.copy(mode = ServiceMode.Served)
                RecoveryCase.MunicipalityDraft -> townDraft
                RecoveryCase.NearbyDraft -> defaults
                RecoveryCase.InterruptedReset -> defaults.copy(
                    town = "Milano", selected = checkNotNull(catalogue.findByIstatCode("015146")),
                )
            }
            check(town.state.value == expectedTown)
            check(town.defaultMunicipality.value?.istatCode == "015146")
            if (scenario == RecoveryCase.InterruptedReset) {
                val fresh = MunicipalitySearchViewModel(cache, { catalogue }, { error("Unexpected boundary lookup") })
                try {
                    applySearchSettings(model, fresh, nearby)
                    check(fresh.state.first { it.status != SearchStatus.Restoring } == expectedTown)
                    fresh.changeTown("")
                    applySearchSettings(model, fresh, nearby)
                    check(!fresh.state.value.canSearch && fresh.state.value.town.isEmpty())
                    fresh.useDefaultMunicipality()
                    check(fresh.state.value == expectedTown && dao.read() == null)
                    check(repository.setDefaultMunicipality(null) == SettingsWrite.Saved)
                    model.state.first { it.status == SettingsStatus.Resetting }
                    applySearchSettings(model, fresh, nearby)
                    model.state.first { it.status == SettingsStatus.Ready }
                    check(fresh.defaultMunicipality.value == null && fresh.state.value == defaults)
                } finally {
                    fresh.viewModelScope.cancel()
                }
            }
            if (scenario == RecoveryCase.NearbyDraft) {
                check(nearby.state.value == nearbyDraft)
                for (amount in listOf(450, 455, null)) {
                    model.changeFillUp(amount)
                    val updated = model.state.first { it.settings?.fillUpTenths == amount }
                    check(updated.status == SettingsStatus.Ready && !updated.resetPending)
                    applySearchSettings(model, town, nearby)
                    check(town.state.value == expectedTown && nearby.state.value == nearbyDraft)
                    check(dao.read() == snapshot)
                }
                // Appearance edits must preserve both the current draft and the previous Room search.
                model.changeDeviceColors(true)
                model.changeTheme(ThemePreference.Dark)
                val appearance = model.state.first { it.settings?.theme == ThemePreference.Dark }
                check(appearance.settings?.useDeviceColors == true && !appearance.resetPending)
                applySearchSettings(model, town, nearby)
                check(town.state.value == expectedTown && nearby.state.value == nearbyDraft)
                check(dao.read() == snapshot)
                nearby.leave()
            }
            val hidden = nearby.state.value
            check(hidden.status == NearbyStatus.Hidden && hidden.radiusKm == 20)
            check(hidden.fuel == defaults.fuel && hidden.mode == defaults.mode)
        } finally {
            model.viewModelScope.cancel()
            town.viewModelScope.cancel()
            nearby.viewModelScope.cancel()
        }
    }

private class ControlledSettingsStore : DataStore<Preferences> {
    val values = MutableStateFlow<Preferences?>(null)
    val allowRead = CompletableDeferred<Unit>()
    val writeStarted = CompletableDeferred<Unit>()
    val allowWrite = CompletableDeferred<Unit>()
    var failNextWrite = false
    var writes = 0
        private set

    override val data = values.map { value ->
        allowRead.await()
        value ?: throw IOException("Simulated read failure")
    }

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        writes++
        writeStarted.complete(Unit)
        allowWrite.await()
        if (failNextWrite) {
            failNextWrite = false
            throw IOException("Simulated write failure")
        }
        return transform(checkNotNull(values.value)).also { values.value = it }
    }
}
