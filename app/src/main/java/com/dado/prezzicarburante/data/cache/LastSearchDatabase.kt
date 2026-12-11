package com.dado.prezzicarburante.data.cache

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [LastSearch::class, LastSearchStation::class, LastSearchOffer::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true,
)
internal abstract class LastSearchDatabase : RoomDatabase() {
    abstract fun lastSearchDao(): LastSearchDao

    companion object {
        private var instance: LastSearchDatabase? = null

        @Synchronized
        fun open(context: Context): LastSearchDatabase {
            val app = context.applicationContext
            return instance ?: Room.databaseBuilder(
                app, LastSearchDatabase::class.java, app.noBackupFilesDir.resolve("last-search.db").absolutePath,
            ).build().also { instance = it }
        }
    }
}
