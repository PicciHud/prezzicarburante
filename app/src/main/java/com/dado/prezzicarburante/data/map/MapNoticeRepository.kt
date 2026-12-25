package com.dado.prezzicarburante.data.map

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.first

/** Bump the key if the provider or the scope of the disclosure changes. */
internal class MapNoticeRepository(private val store: DataStore<Preferences>) {
    private val key = booleanPreferencesKey("openfreemap_notice_v1")

    suspend fun remembered(): Boolean = store.data.first().asMap()[key] == true

    suspend fun remember(value: Boolean) {
        store.edit { preferences ->
            if (value) preferences[key] = true else preferences.remove(key)
        }
    }
}
