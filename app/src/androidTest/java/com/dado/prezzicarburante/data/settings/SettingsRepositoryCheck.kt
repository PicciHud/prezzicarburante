package com.dado.prezzicarburante.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.dado.prezzicarburante.data.map.MapNoticeRepository
import com.dado.prezzicarburante.feature.map.MapDecision
import com.dado.prezzicarburante.feature.map.MapNoticeViewModel
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.ServiceMode
import java.io.File
import java.io.IOException
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/** Reopens a private test file without touching the application's settings or Room database. */
internal object SettingsRepositoryCheck {
    suspend fun run(cacheDir: File) = withTimeout(15_000) {
        check(PreferredFuel.entries.associate { it.name to it.portalId } ==
            SearchFuel.entries.associate { it.name to it.portalId })
        check(PreferredServiceMode.entries.associate { it.name to it.code } ==
            ServiceMode.entries.associate { it.name to it.code })

        val directory = Files.createTempDirectory(cacheDir.toPath(), "settings-").toFile()
        val file = directory.resolve("test.preferences_pb")
        try {
            // The revised notice must still honour and revoke choices from earlier installations.
            val originalMapKey = booleanPreferencesKey("openfreemap_notice_v1")
            val saved = AppSettings(ThemePreference.Dark, PreferredFuel.Methane, 50, PreferredServiceMode.Self)
            withStore(file) { store ->
                val repository = SettingsRepository(store)
                val defaults = AppSettings(ThemePreference.System, PreferredFuel.Petrol, 10, PreferredServiceMode.Both)
                val initial = SettingsRead.Loaded(defaults)
                val updates = repository.settings.take(2).onEach { state ->
                    if (state == initial) check(repository.setTheme(saved.theme) == SettingsWrite.Saved)
                }.toList()
                check(updates == listOf(initial, SettingsRead.Loaded(defaults.copy(theme = saved.theme))))
                check(repository.setFuel(defaults.fuel) == SettingsWrite.Saved)
                repository.expect(defaults.copy(theme = saved.theme))
                check(repository.setFuel(saved.fuel) == SettingsWrite.Saved)
                repository.expect(defaults.copy(theme = saved.theme, fuel = saved.fuel), pending = true)
                repository.acknowledgeSearchReset()
                check(repository.setRadiusKm(saved.radiusKm) == SettingsWrite.Saved)
                repository.expect(saved.copy(mode = defaults.mode), pending = true)
                repository.acknowledgeSearchReset()
                check(repository.setMode(saved.mode) == SettingsWrite.Saved)
                repository.expect(saved, pending = true)
                check(repository.setFillUpTenths(450) == SettingsWrite.Saved)
                repository.expect(saved.copy(fillUpTenths = 450), pending = true)
                repository.acknowledgeSearchReset()
                check(repository.setFillUpTenths(null) == SettingsWrite.Saved)
                check(store.data.first().asMap().size == 4)
                val notice = MapNoticeRepository(store)
                withContext(Dispatchers.Main) {
                    val vm = MapNoticeViewModel(notice)
                    check(vm.state.first { !it.busy } == MapDecision.Ask)
                    vm.acceptSession()
                    check(vm.state.value.accepted && !notice.remembered())
                    check(store.data.first()[originalMapKey] == null)
                    vm.reset()
                    check(vm.state.first { !it.busy } == MapDecision.Ask)
                    vm.remember()
                    check(vm.state.first { !it.busy } == MapDecision.Remembered)
                }
                check(store.data.first().asMap().size == 5)
                check(store.data.first()[originalMapKey] == true)
                repository.expect(saved)
                check(repository.setFillUpTenths(455) == SettingsWrite.Saved)
            }
            withStore(file) { store ->
                val repository = SettingsRepository(store)
                repository.expect(saved.copy(fillUpTenths = 455))
                for (amount in listOf(0, 10000)) {
                    check(runCatching { repository.setFillUpTenths(amount) }.exceptionOrNull() is IllegalArgumentException)
                }
                check(SettingsRepository(failingWrites(store)).setFillUpTenths(null) == SettingsWrite.WriteError)
                repository.expect(saved.copy(fillUpTenths = 455))
                store.edit { it[intPreferencesKey("fill_up_tenths")] = -1 }
                repository.expect(saved)
                check(repository.setFillUpTenths(null) == SettingsWrite.Saved)
                repository.expect(saved)
                val notice = MapNoticeRepository(store)
                check(notice.remembered())
                withContext(Dispatchers.Main) {
                    val reopened = MapNoticeViewModel(notice)
                    check(reopened.state.first { !it.busy } == MapDecision.Remembered)
                    reopened.reset()
                    check(reopened.state.first { !it.busy } == MapDecision.Ask)
                }
                check(!notice.remembered() && store.data.first().asMap().size == 4)
                check(store.data.first()[originalMapKey] == null)
                val invalid = runCatching { repository.setRadiusKm(0) }.exceptionOrNull()
                check(invalid is IllegalArgumentException)
                val failing = failingWrites(store)
                withContext(Dispatchers.Main) {
                    val vm = MapNoticeViewModel(MapNoticeRepository(failing))
                    check(vm.state.first { !it.busy } == MapDecision.Ask)
                    vm.remember()
                    check(vm.state.first { !it.busy } == MapDecision.WriteError && !vm.state.value.accepted)
                    notice.remember(true)
                    val reopened = MapNoticeViewModel(MapNoticeRepository(failing))
                    check(reopened.state.first { !it.busy } == MapDecision.Remembered)
                    reopened.reset()
                    check(reopened.state.first { !it.busy } == MapDecision.ResetError && !reopened.state.value.accepted)
                    notice.remember(false)
                }
                check(SettingsRepository(failing).setTheme(ThemePreference.Light) == SettingsWrite.WriteError)
                repository.expect(saved)

                store.edit {
                    it[stringPreferencesKey("theme")] = "unknown"
                    it[longPreferencesKey("fuel_id")] = -1L
                    it[intPreferencesKey("radius_km")] = 0
                }
                repository.expect(AppSettings(mode = saved.mode))
                store.edit { it[intPreferencesKey("service_mode")] = 1 }
                repository.expect(AppSettings())
                check(repository.setMode(PreferredServiceMode.Served) == SettingsWrite.Saved)
                repository.expect(AppSettings(mode = PreferredServiceMode.Served), pending = true)
                repository.acknowledgeSearchReset()
            }

            withStore(file) { store ->
                checkResetAfterReadError(store, failFirstReset = false)
                checkResetAfterReadError(store, failFirstReset = true)
                checkResetAfterReadError(store, failFirstReset = true, failRemember = true)
            }

            // Older installations have only the general mode. Saving an LPG override must not change it.
            val general = AppSettings(mode = PreferredServiceMode.Served)
            val independent = general.copy(lpgMode = PreferredServiceMode.Both)
            withStore(file) { store ->
                val repository = SettingsRepository(store)
                check(!MapNoticeRepository(store).remembered())
                repository.expect(general)
                check(repository.setLpgMode(PreferredServiceMode.Both) == SettingsWrite.Saved)
                repository.expect(independent, pending = true)
            }
            withStore(file) { store ->
                val repository = SettingsRepository(store)
                // Interrupted before clearing Room. A fresh reader must resume the same reset.
                repository.expect(independent, pending = true)
                repository.acknowledgeSearchReset()
                repository.expect(independent)
                check(repository.setMode(PreferredServiceMode.Self) == SettingsWrite.Saved)
                repository.expect(independent.copy(mode = PreferredServiceMode.Self), pending = true)
                repository.acknowledgeSearchReset()
                store.edit { it[stringPreferencesKey("lpg_service_mode")] = "unknown" }
                repository.expect(AppSettings(mode = PreferredServiceMode.Self))
                store.edit { it[intPreferencesKey("lpg_service_mode")] = 1 }
                repository.expect(AppSettings(mode = PreferredServiceMode.Self))
            }

            // An existing store has no palette key. Changing appearance must leave search defaults intact.
            val original = AppSettings(mode = PreferredServiceMode.Self)
            val dynamic = original.copy(theme = ThemePreference.Dark, useDeviceColors = true)
            withStore(file) { store ->
                val repository = SettingsRepository(store)
                repository.expect(original)
                check(!original.useDeviceColors)
                check(repository.setDeviceColors(true) == SettingsWrite.Saved)
                repository.expect(original.copy(useDeviceColors = true))
                check(repository.setTheme(ThemePreference.Dark) == SettingsWrite.Saved)
                repository.expect(dynamic)
            }
            withStore(file) { store ->
                val repository = SettingsRepository(store)
                repository.expect(dynamic)
                check(repository.setRadiusKm(20) == SettingsWrite.Saved)
                val pending = dynamic.copy(radiusKm = 20)
                repository.expect(pending, pending = true)
                check(repository.setDeviceColors(false) == SettingsWrite.Saved)
                repository.expect(pending.copy(useDeviceColors = false), pending = true)
                repository.acknowledgeSearchReset()
                store.edit { it[stringPreferencesKey("use_device_colors")] = "true" }
                repository.expect(pending.copy(useDeviceColors = false))
                check(repository.setDeviceColors(true) == SettingsWrite.Saved)
                repository.expect(pending)
            }

            checkDefaultMunicipality(file, dynamic.copy(radiusKm = 20))

            // An invalid protobuf tag must surface a read error without resetting the file.
            val malformed = byteArrayOf(0)
            file.writeBytes(malformed)
            withStore(file) { store ->
                check(SettingsRepository(store).settings.first() == SettingsRead.ReadError)
                withContext(Dispatchers.Main) {
                    val vm = MapNoticeViewModel(MapNoticeRepository(store))
                    check(vm.state.first { !it.busy } == MapDecision.ReadError && !vm.state.value.accepted)
                }
            }
            check(file.readBytes().contentEquals(malformed))
        } finally {
            file.delete()
            directory.delete()
        }
    }

    private fun failingWrites(store: DataStore<Preferences>) = object : DataStore<Preferences> by store {
        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
            throw IOException("Simulated write failure")
        }
    }

    private suspend fun checkDefaultMunicipality(file: File, original: AppSettings) {
        val key = stringPreferencesKey("default_municipality_istat_code")
        val arese = original.copy(defaultMunicipalityIstatCode = "015009")
        val milan = original.copy(defaultMunicipalityIstatCode = "015146")
        withStore(file) { store ->
            val repository = SettingsRepository(store)
            repository.expect(original)
            check(repository.setDefaultMunicipality(null) == SettingsWrite.Saved)
            repository.expect(original)
            check(repository.setDefaultMunicipality("015009") == SettingsWrite.Saved)
            repository.expect(arese, pending = true)
            check(store.data.first()[key] == "015009")
        }
        withStore(file) { store ->
            val repository = SettingsRepository(store)
            repository.expect(arese, pending = true)
            check(repository.setDefaultMunicipality("015009") == SettingsWrite.Saved)
            repository.expect(arese, pending = true)
            repository.acknowledgeSearchReset()
            check(repository.setDefaultMunicipality("015009") == SettingsWrite.Saved)
            repository.expect(arese)
            for (invalid in listOf("", "15009", "0150090", "01500A", " 15009", "０１５００９")) {
                val error = runCatching { repository.setDefaultMunicipality(invalid) }.exceptionOrNull()
                check(error is IllegalArgumentException)
            }
            repository.expect(arese)
            check(repository.setDefaultMunicipality("015146") == SettingsWrite.Saved)
            repository.expect(milan, pending = true)
            repository.acknowledgeSearchReset()
            val failing = SettingsRepository(failingWrites(store))
            check(failing.setDefaultMunicipality("015009") == SettingsWrite.WriteError)
            check(failing.setDefaultMunicipality(null) == SettingsWrite.WriteError)
            repository.expect(milan)
            check(repository.setDefaultMunicipality(null) == SettingsWrite.Saved)
            check(key !in store.data.first().asMap())
            repository.expect(original, pending = true)
        }
        withStore(file) { store ->
            val repository = SettingsRepository(store)
            repository.expect(original, pending = true)
            repository.acknowledgeSearchReset()
            store.edit { it[key] = "invalid" }
            repository.expect(original)
            check(store.data.first()[key] == "invalid")
            store.edit { it[intPreferencesKey(key.name)] = 15009 }
            repository.expect(original)
            check(store.data.first().asMap()[key] == 15009)
        }
    }

    private suspend fun checkResetAfterReadError(
        store: DataStore<Preferences>,
        failFirstReset: Boolean,
        failRemember: Boolean = false,
    ) = withContext(Dispatchers.Main) {
        val original = store.data.first()
        val notice = MapNoticeRepository(store)
        notice.remember(true)
        val unreliable = object : DataStore<Preferences> by store {
            override val data = flow<Preferences> { throw IOException("Simulated notice read failure") }
            var failNextWrite = failRemember

            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                if (failNextWrite) {
                    failNextWrite = false
                    throw IOException("Simulated notice write failure")
                }
                return store.updateData(transform)
            }
        }
        val vm = MapNoticeViewModel(MapNoticeRepository(unreliable))
        check(vm.state.first { !it.busy } == MapDecision.ReadError)
        if (failRemember) {
            vm.remember()
            check(vm.state.first { !it.busy } == MapDecision.WriteError)
            check(!vm.state.value.accepted && notice.remembered())
        } else {
            vm.acceptSession()
            check(vm.state.value == MapDecision.Session && notice.remembered())
        }
        unreliable.failNextWrite = failFirstReset
        vm.reset()
        if (failFirstReset) {
            check(vm.state.first { !it.busy } == MapDecision.ResetError && notice.remembered())
            vm.acceptSession()
            vm.remember()
            check(vm.state.value == MapDecision.ResetError && !vm.state.value.accepted)
            vm.reset()
        }
        check(vm.state.first { !it.busy } == MapDecision.Ask)
        check(store.data.first().asMap() == original.asMap())
        val reopened = MapNoticeViewModel(notice)
        check(reopened.state.first { !it.busy } == MapDecision.Ask)
    }

    private suspend fun withStore(file: File, checkStore: suspend (DataStore<Preferences>) -> Unit) {
        val job = SupervisorJob()
        try {
            val scope = CoroutineScope(Dispatchers.IO + job)
            checkStore(PreferenceDataStoreFactory.create(scope = scope) { file })
        } finally {
            withContext(NonCancellable) { job.cancelAndJoin() }
        }
    }

    private suspend fun SettingsRepository.expect(expected: AppSettings, pending: Boolean = false) {
        val actual = settings.first()
        check(actual == SettingsRead.Loaded(expected, pending)) { "Expected $expected, got $actual" }
    }
}
