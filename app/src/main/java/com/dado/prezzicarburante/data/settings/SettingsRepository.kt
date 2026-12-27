package com.dado.prezzicarburante.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.dado.prezzicarburante.data.nearby.nearbyRadiiKm
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

internal sealed interface SettingsRead {
    data class Loaded(val settings: AppSettings, val resetPending: Boolean = false) : SettingsRead
    data object ReadError : SettingsRead
}

internal enum class SettingsWrite { Saved, WriteError }

private val themeKey = stringPreferencesKey("theme")
private val deviceColorsKey = booleanPreferencesKey("use_device_colors")
private val fuelKey = longPreferencesKey("fuel_id")
private val fillUpKey = intPreferencesKey("fill_up_tenths")
private val radiusKey = intPreferencesKey("radius_km")
private val modeKey = stringPreferencesKey("service_mode")
private val lpgModeKey = stringPreferencesKey("lpg_service_mode")
private val municipalityKey = stringPreferencesKey("default_municipality_istat_code")
private val istatCodePattern = Regex("[0-9]{6}")
private val searchKeys = setOf<Preferences.Key<*>>(fuelKey, radiusKey, modeKey, lpgModeKey, municipalityKey)
private val resetKey = booleanPreferencesKey("search_reset_pending")
private val defaults = AppSettings()

private fun Preferences.decode(): AppSettings {
    // A key can have the right name but an unexpected type. Recover each field independently.
    val values = asMap()
    val themeCode = values[themeKey] as? String
    val fuelId = values[fuelKey] as? Long
    val modeCode = values[modeKey] as? String
    val lpgModeCode = values[lpgModeKey] as? String
    return AppSettings(
        theme = ThemePreference.entries.firstOrNull { it.code == themeCode } ?: defaults.theme,
        useDeviceColors = values[deviceColorsKey] as? Boolean ?: defaults.useDeviceColors,
        fuel = PreferredFuel.entries.firstOrNull { it.portalId == fuelId } ?: defaults.fuel,
        fillUpTenths = (values[fillUpKey] as? Int)?.takeIf { it in fillUpTenthsRange },
        radiusKm = (values[radiusKey] as? Int)?.takeIf { it in nearbyRadiiKm } ?: defaults.radiusKm,
        mode = PreferredServiceMode.entries.firstOrNull { it.code == modeCode } ?: defaults.mode,
        lpgMode = PreferredServiceMode.entries.firstOrNull { it.code == lpgModeCode } ?: defaults.lpgMode,
        defaultMunicipalityIstatCode = (values[municipalityKey] as? String)?.takeIf(istatCodePattern::matches),
    )
}

internal class SettingsRepository(private val store: DataStore<Preferences>) {
    val settings: Flow<SettingsRead> = store.data
        .map<Preferences, SettingsRead> {
            SettingsRead.Loaded(it.decode(), it.asMap()[resetKey] == true)
        }
        .catch { error ->
            if (error !is IOException) throw error
            emit(SettingsRead.ReadError)
        }

    suspend fun setTheme(theme: ThemePreference) = save(themeKey, theme.code)

    suspend fun setDeviceColors(enabled: Boolean) = save(deviceColorsKey, enabled)

    suspend fun setFuel(fuel: PreferredFuel) = save(fuelKey, fuel.portalId)

    suspend fun setFillUpTenths(amount: Int?): SettingsWrite {
        require(amount == null || amount in fillUpTenthsRange)
        return save(fillUpKey, amount)
    }

    suspend fun setRadiusKm(radiusKm: Int): SettingsWrite {
        require(radiusKm in nearbyRadiiKm)
        return save(radiusKey, radiusKm)
    }

    suspend fun setMode(mode: PreferredServiceMode) = save(modeKey, mode.code)

    suspend fun setLpgMode(mode: PreferredServiceMode) = save(lpgModeKey, mode.code)

    suspend fun setDefaultMunicipality(istatCode: String?): SettingsWrite {
        require(istatCode == null || istatCodePattern.matches(istatCode))
        return save(municipalityKey, istatCode)
    }

    suspend fun acknowledgeSearchReset() {
        store.edit { it.remove(resetKey) }
    }

    private suspend fun <T : Any> save(key: Preferences.Key<T>, value: T?): SettingsWrite = try {
        store.edit { values ->
            val previous = values.decode()
            if (value == null) values.remove(key) else values[key] = value
            // Commit the reset request with the preference so an interrupted Room clear can resume.
            if (key in searchKeys && previous != values.decode()) values[resetKey] = true
        }
        SettingsWrite.Saved
    } catch (_: IOException) {
        SettingsWrite.WriteError
    }
}
