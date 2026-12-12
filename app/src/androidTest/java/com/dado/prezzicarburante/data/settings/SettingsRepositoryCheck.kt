package com.dado.prezzicarburante.data.settings

import android.app.Activity
import android.app.Instrumentation
import android.os.Bundle
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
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
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/** Reopens a private test file without touching the application's settings or Room database. */
class SettingsRepositoryCheck : Instrumentation() {
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        val result = runCatching { runBlocking { withTimeout(15_000) { verifySettings() } } }
        val message = result.exceptionOrNull()?.stackTraceToString() ?: "Settings repository check passed."
        val code = if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED
        finish(code, Bundle().apply { putString("stream", message) })
    }

    private suspend fun verifySettings() {
        check(PreferredFuel.entries.associate { it.name to it.portalId } ==
            SearchFuel.entries.associate { it.name to it.portalId })
        check(PreferredServiceMode.entries.associate { it.name to it.code } ==
            ServiceMode.entries.associate { it.name to it.code })

        val directory = Files.createTempDirectory(targetContext.cacheDir.toPath(), "settings-").toFile()
        val file = directory.resolve("test.preferences_pb")
        try {
            val saved = AppSettings(ThemePreference.Dark, PreferredFuel.Methane, 50, PreferredServiceMode.Self)
            withStore(file) { store ->
                val repository = SettingsRepository(store)
                val defaults = AppSettings(ThemePreference.System, PreferredFuel.Petrol, 10, PreferredServiceMode.Both)
                val initial = SettingsRead.Loaded(defaults)
                val updates = repository.settings.take(2).onEach { state ->
                    if (state == initial) check(repository.setTheme(saved.theme) == SettingsWrite.Saved)
                }.toList()
                check(updates == listOf(initial, SettingsRead.Loaded(defaults.copy(theme = saved.theme))))
                check(repository.setFuel(saved.fuel) == SettingsWrite.Saved)
                repository.expect(defaults.copy(theme = saved.theme, fuel = saved.fuel))
                check(repository.setRadiusKm(saved.radiusKm) == SettingsWrite.Saved)
                repository.expect(saved.copy(mode = defaults.mode))
                check(repository.setMode(saved.mode) == SettingsWrite.Saved)
                repository.expect(saved)
                check(store.data.first().asMap().size == 4)
            }
            withStore(file) { store ->
                val repository = SettingsRepository(store)
                repository.expect(saved)
                val invalid = runCatching { repository.setRadiusKm(0) }.exceptionOrNull()
                check(invalid is IllegalArgumentException)
                val failing = object : DataStore<Preferences> by store {
                    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                        throw IOException("Simulated write failure")
                    }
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
                repository.expect(AppSettings(mode = PreferredServiceMode.Served))
            }

            // An invalid protobuf tag must surface a read error without resetting the file.
            val malformed = byteArrayOf(0)
            file.writeBytes(malformed)
            withStore(file) { store ->
                check(SettingsRepository(store).settings.first() == SettingsRead.ReadError)
            }
            check(file.readBytes().contentEquals(malformed))
        } finally {
            file.delete()
            directory.delete()
        }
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

    private suspend fun SettingsRepository.expect(expected: AppSettings) {
        val actual = settings.first()
        check(actual == SettingsRead.Loaded(expected)) { "Expected $expected, got $actual" }
    }
}
