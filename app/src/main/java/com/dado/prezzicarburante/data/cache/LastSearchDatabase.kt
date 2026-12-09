package com.dado.prezzicarburante.data.cache

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [LastSearch::class, LastSearchStation::class, LastSearchOffer::class],
    version = 1,
    exportSchema = true,
)
internal abstract class LastSearchDatabase : RoomDatabase() {
    abstract fun lastSearchDao(): LastSearchDao
}
