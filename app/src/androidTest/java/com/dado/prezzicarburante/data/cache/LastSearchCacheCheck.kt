package com.dado.prezzicarburante.data.cache

import android.app.Activity
import android.app.Instrumentation
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import androidx.room.Room
import com.dado.prezzicarburante.data.municipality.MunicipalityCatalogue
import java.io.File
import kotlinx.coroutines.runBlocking
import org.json.JSONObject

/** Runs against a private, disposable database using Android SQLite and the generated DAO. */
class LastSearchCacheCheck : Instrumentation() {
    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        start()
    }

    override fun onStart() {
        val file = File.createTempFile("last-search-", ".db", targetContext.cacheDir)
        val result = runCatching { runBlocking { verify(file) } }
        targetContext.deleteDatabase(file.absolutePath)
        val message = result.exceptionOrNull()?.stackTraceToString() ?: "Last search cache check passed."
        val code = if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED
        finish(code, Bundle().apply { putString("stream", message) })
    }

    private fun open(file: File): LastSearchDatabase =
        Room.databaseBuilder(targetContext, LastSearchDatabase::class.java, file.absolutePath).build()

    private fun seedVersionOne(file: File) {
        val path = "com.dado.prezzicarburante.data.cache.LastSearchDatabase/1.json"
        val schema = context.assets.open(path).bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            val entities = schema.getJSONArray("entities")
            for (i in 0 until entities.length()) {
                val entity = entities.getJSONObject(i)
                val table = entity.getString("tableName")
                db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices") ?: continue
                for (j in 0 until indices.length()) {
                    db.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
            db.execSQL("INSERT INTO last_search (id,regionId,province,town,fuelId,modeCode,fetchedAt) VALUES (1,19,'MI','Arese',1,'x',1000)")
            db.execSQL("INSERT INTO last_search_station (stationId,position,name,searchId) VALUES (42,0,'Test station',1)")
            db.execSQL("INSERT INTO last_search_offer (stationId,position,fuelId,fuelName,isSelf,priceInThousandths) VALUES (42,0,1,'Benzina',NULL,NULL)")
            db.version = 1
        }
    }

    private suspend fun verify(file: File) {
        val criteria = LastSearch(19, "MI", "Arese", 1, "x", 1000)
        val station = LastSearchStation(42, 0, "Test station", null, null, null, null, null)
        val offer = LastSearchOffer(station.stationId, 0, 1, "Benzina", null, null)
        val first = LastSearchSnapshot(criteria, listOf(station), listOf(offer))
        val nextStation = station.copy(stationId = 24)
        val nextOffer = offer.copy(stationId = nextStation.stationId, isSelf = true, priceInThousandths = 1750)
        val next = LastSearchSnapshot(criteria.copy(town = "Milano", fetchedAt = 2000), listOf(nextStation), listOf(nextOffer))
        seedVersionOne(file)
        val db = open(file)
        try {
            val dao = db.lastSearchDao()
            check(dao.read() == first)
            dao.replace(next)
            check(dao.read() == next)
            // The second offer repeats a primary key after the old snapshot has already been cleared.
            try {
                dao.replace(first.copy(offers = listOf(offer, offer)))
                error("Expected the duplicate offer to abort the transaction")
            } catch (_: SQLiteConstraintException) {
                check(dao.read() == next)
            }
        } finally {
            db.close()
        }

        val reopened = open(file)
        try {
            val dao = reopened.lastSearchDao()
            check(dao.read() == next)
            val empty = first.copy(stations = emptyList(), offers = emptyList())
            dao.replace(empty)
            check(dao.read() == empty)
            val catalogue = MunicipalityCatalogue.load(targetContext.assets)
            verifySearchCache(dao, catalogue)
            verifyPairedSearch(dao, catalogue)
        } finally {
            reopened.close()
        }
    }
}
