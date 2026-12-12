package com.dado.prezzicarburante.data.cache

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction

@Dao
internal abstract class LastSearchDao {
    @Transaction
    open suspend fun read(): LastSearchSnapshot? {
        val search = readSearch() ?: return null
        return LastSearchSnapshot(search, readStations(), readOffers())
    }

    @Transaction
    open suspend fun replace(snapshot: LastSearchSnapshot) {
        clearSearch()
        insertSearch(snapshot.search)
        insertStations(snapshot.stations)
        insertOffers(snapshot.offers)
    }

    @Query("SELECT * FROM last_search WHERE id = 1")
    protected abstract suspend fun readSearch(): LastSearch?

    @Query("SELECT * FROM last_search_station WHERE searchId = 1 ORDER BY position")
    protected abstract suspend fun readStations(): List<LastSearchStation>

    @Query("""
        SELECT offer.* FROM last_search_offer AS offer
        JOIN last_search_station AS station ON station.stationId = offer.stationId
        WHERE station.searchId = 1 ORDER BY station.position, offer.position
    """)
    protected abstract suspend fun readOffers(): List<LastSearchOffer>

    @Query("DELETE FROM last_search WHERE id = 1")
    protected abstract suspend fun clearSearch()

    @Insert
    protected abstract suspend fun insertSearch(search: LastSearch)

    @Insert
    protected abstract suspend fun insertStations(stations: List<LastSearchStation>)

    @Insert
    protected abstract suspend fun insertOffers(offers: List<LastSearchOffer>)
}
