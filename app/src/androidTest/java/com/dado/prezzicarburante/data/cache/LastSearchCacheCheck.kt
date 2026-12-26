package com.dado.prezzicarburante.data.cache

import android.app.Activity
import android.app.Instrumentation
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.municipality.MunicipalityBoundaryReader
import com.dado.prezzicarburante.data.municipality.MunicipalityCatalogue
import com.dado.prezzicarburante.data.nearby.NearbyAreaSelector
import com.dado.prezzicarburante.data.settings.SettingsRepositoryCheck
import com.dado.prezzicarburante.feature.settings.verifySearchSettingsRecovery
import com.dado.prezzicarburante.feature.settings.verifySettingsViewModel
import java.io.File
import kotlinx.coroutines.runBlocking
import org.json.JSONObject

/** The original command runs Room checks. Pass -e suite settings for the isolated DataStore check. */
class LastSearchCacheCheck : Instrumentation() {
    private var suite: String? = null

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        suite = arguments?.getString("suite")
        start()
    }

    override fun onStart() {
        val result = runCatching {
            runBlocking {
                when (suite) {
                    null, "room" -> {
                        verifyMigrations()
                        withDatabase { verifyTransactions(it) }
                        "Last search cache check passed."
                    }
                    "settings" -> {
                        // Check the shared external destination without launching a browser.
                        check(targetContext.getString(R.string.map_policy_url) == "https://openfreemap.org/privacy/")
                        SettingsRepositoryCheck.run(targetContext.cacheDir)
                        verifySettingsViewModel { MunicipalityCatalogue.load(targetContext.assets) }
                        "Settings repository check passed.\nSettings ViewModel check passed."
                    }
                    else -> error("Unknown suite. Use room or settings.")
                }
            }
        }
        val message = result.getOrElse { it.stackTraceToString() }
        val code = if (result.isSuccess) Activity.RESULT_OK else Activity.RESULT_CANCELED
        finish(code, Bundle().apply { putString("stream", message) })
    }

    private suspend fun withDatabase(check: suspend (File) -> Unit) {
        val file = File.createTempFile("last-search-", ".db", targetContext.cacheDir)
        try {
            check(file)
        } finally {
            targetContext.deleteDatabase(file.absolutePath)
        }
    }

    private fun open(file: File) = LastSearchDatabase.create(targetContext, file.absolutePath)

    private fun seed(file: File, version: Int, snapshot: LastSearchSnapshot?) {
        val path = "com.dado.prezzicarburante.data.cache.LastSearchDatabase/$version.json"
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
            db.version = version
            if (snapshot == null) return
            val search = snapshot.search
            db.execSQL(
                "INSERT INTO last_search (id,regionId,province,town,fuelId,modeCode,fetchedAt) VALUES (1,?,?,?,?,?,?)",
                arrayOf<Any?>(search.regionId, search.province, search.town, search.fuelId, search.modeCode, search.fetchedAt),
            )
            if (version == 2) db.execSQL("UPDATE last_search SET istatCode = ?", arrayOf(search.istatCode))
            for (s in snapshot.stations) {
                db.execSQL(
                    """INSERT INTO last_search_station (stationId,position,name,brand,address,latitude,longitude,insertDate,searchId)
                       VALUES (?,?,?,?,?,?,?,?,1)""",
                    arrayOf<Any?>(s.stationId, s.position, s.name, s.brand, s.address, s.latitude, s.longitude, s.insertDate),
                )
            }
            for (o in snapshot.offers) {
                db.execSQL(
                    "INSERT INTO last_search_offer (stationId,position,fuelId,fuelName,isSelf,priceInThousandths) VALUES (?,?,?,?,?,?)",
                    arrayOf<Any?>(o.stationId, o.position, o.fuelId, o.fuelName, o.isSelf, o.priceInThousandths),
                )
            }
        }
    }

    private suspend fun verifyMigrations() {
        val station = LastSearchStation(42, 0, "Test station", "Brand", "Address", 45.56, 9.05, 900)
        val offer = LastSearchOffer(42, 0, 1, "Benzina", true, 1750)
        for (version in 1..2) {
            val criteria = LastSearch(19, "MI", "Arese", 1, "x", 1000, istatCode = if (version == 2) "015009" else null)
            val full = LastSearchSnapshot(
                criteria,
                listOf(station, station.copy(stationId = 24, position = 1, latitude = null, longitude = null, insertDate = null)),
                listOf(offer, offer.copy(position = 1, isSelf = false), offer.copy(stationId = 24, isSelf = null, priceInThousandths = null)),
            )
            val empty = LastSearchSnapshot(criteria, emptyList(), emptyList())
            for (expected in listOf(null, empty, full)) {
                withDatabase { file ->
                    seed(file, version, expected)
                    repeat(2) {
                        val db = open(file)
                        try {
                            check(db.lastSearchDao().read() == expected) {
                                "Migration from v$version changed the snapshot (stations=${expected?.stations?.size}, open=$it)"
                            }
                        } finally {
                            db.close()
                        }
                    }
                }
            }
        }
    }

    private suspend fun verifyTransactions(file: File) {
        val criteria = LastSearch(19, "MI", "Arese", 1, "x", 1000)
        val station = LastSearchStation(42, 0, "Test station", null, null, null, null, null)
        val offer = LastSearchOffer(station.stationId, 0, 1, "Benzina", null, null)
        val first = LastSearchSnapshot(criteria, listOf(station), listOf(offer))
        val nextStation = station.copy(stationId = 24)
        val nextOffer = offer.copy(stationId = nextStation.stationId, isSelf = true, priceInThousandths = 1750)
        val next = LastSearchSnapshot(criteria.copy(town = "Milano", fetchedAt = 2000), listOf(nextStation), listOf(nextOffer))
        val nearby = LastSearchSnapshot(
            LastSearch(null, null, null, 1, "x", 2000, radiusKm = 5),
            listOf(station.copy(distanceKm = 1.23456789)), listOf(offer),
        )
        val db = open(file)
        try {
            val dao = db.lastSearchDao()
            check(dao.read() == null)
            dao.replace(first)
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
            dao.replace(nearby)
            check(dao.read() == nearby)
        } finally {
            db.close()
        }

        val reopened = open(file)
        try {
            val dao = reopened.lastSearchDao()
            check(dao.read() == nearby)
            val catalogue = MunicipalityCatalogue.load(targetContext.assets)
            verifySearchSettingsRecovery(dao, catalogue)
            check(dao.read() == null)
            val nearbyEmpty = nearby.copy(stations = emptyList(), offers = emptyList())
            dao.replace(nearbyEmpty)
            check(dao.read() == nearbyEmpty)
            val empty = first.copy(stations = emptyList(), offers = emptyList())
            dao.replace(empty)
            check(dao.read() == empty)
            val loadBoundary = { code: String -> MunicipalityBoundaryReader.load(targetContext.assets, code) }
            verifySearchCache(dao, catalogue, loadBoundary)
            verifyPairedSearch(dao, catalogue, loadBoundary)
            verifyNearbySearchCache(dao, catalogue, NearbyAreaSelector.load(targetContext.assets))
        } finally {
            reopened.close()
        }
        val afterReset = open(file)
        try {
            check(afterReset.lastSearchDao().read() == null)
        } finally {
            afterReset.close()
        }
    }
}
