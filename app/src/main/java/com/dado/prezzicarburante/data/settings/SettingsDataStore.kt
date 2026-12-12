package com.dado.prezzicarburante.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences

internal object SettingsDataStore {
    private var instance: DataStore<Preferences>? = null

    @Synchronized
    fun open(context: Context): DataStore<Preferences> {
        val app = context.applicationContext
        return instance ?: PreferenceDataStoreFactory.create {
            app.noBackupFilesDir.resolve("settings.preferences_pb")
        }.also { instance = it }
    }
}
