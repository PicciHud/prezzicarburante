package com.dado.prezzicarburante.data.cache

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

@Database(
    entities = [LastSearch::class, LastSearchStation::class, LastSearchOffer::class],
    version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true,
)
internal abstract class LastSearchDatabase : RoomDatabase() {
    abstract fun lastSearchDao(): LastSearchDao

    companion object {
        private var instance: LastSearchDatabase? = null

        fun create(context: Context, path: String): LastSearchDatabase =
            Room.databaseBuilder(context, LastSearchDatabase::class.java, path)
                .addMigrations(migration2To3)
                .build()

        @Synchronized
        fun open(context: Context): LastSearchDatabase {
            val app = context.applicationContext
            return instance ?: create(app, app.noBackupFilesDir.resolve("last-search.db").absolutePath)
                .also { instance = it }
        }
    }
}

private val migration2To3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        // SQLite needs a new table to make the municipality columns nullable.
        connection.execSQL("""
            CREATE TABLE last_search_v3 (
                regionId INTEGER, province TEXT, town TEXT,
                fuelId INTEGER NOT NULL, modeCode TEXT NOT NULL, fetchedAt INTEGER NOT NULL,
                id INTEGER NOT NULL PRIMARY KEY, istatCode TEXT, radiusKm INTEGER
            )
        """)
        connection.execSQL("""
            INSERT INTO last_search_v3 (regionId, province, town, fuelId, modeCode, fetchedAt, id, istatCode)
            SELECT regionId, province, town, fuelId, modeCode, fetchedAt, id, istatCode FROM last_search
        """)

        // Protect both levels of cascading children even when foreign keys are enabled.
        connection.execSQL("CREATE TEMP TABLE saved_stations AS SELECT * FROM last_search_station")
        connection.execSQL("CREATE TEMP TABLE saved_offers AS SELECT * FROM last_search_offer")
        connection.execSQL("DELETE FROM last_search_offer")
        connection.execSQL("DELETE FROM last_search_station")
        connection.execSQL("DROP TABLE last_search")
        connection.execSQL("ALTER TABLE last_search_v3 RENAME TO last_search")
        connection.execSQL("INSERT INTO last_search_station SELECT * FROM saved_stations")
        connection.execSQL("INSERT INTO last_search_offer SELECT * FROM saved_offers")
        connection.execSQL("DROP TABLE saved_offers")
        connection.execSQL("DROP TABLE saved_stations")
        connection.execSQL("ALTER TABLE last_search_station ADD COLUMN distanceKm REAL")
    }
}
