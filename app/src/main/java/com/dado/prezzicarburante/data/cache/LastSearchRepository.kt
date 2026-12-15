package com.dado.prezzicarburante.data.cache

import com.dado.prezzicarburante.data.mimit.OspzFuelPrice
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.PriceInThousandths
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import java.math.BigDecimal
import java.time.Instant
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal data class SavedSearch(
    val criteria: LastSearch,
    val stations: List<OspzStation>,
    val distancesKm: Map<Long, Double>,
)

internal class LastSearchRepository(private val dao: LastSearchDao) {
    private val lastWrite = MutableStateFlow<LastSearch?>(null)
    val savedCriteria = lastWrite.asStateFlow()

    suspend fun read(): SavedSearch? {
        val snapshot = dao.read() ?: return null
        val offers = snapshot.offers.groupBy { it.stationId }
        val stations = snapshot.stations.map { row ->
            val location = if (row.latitude != null && row.longitude != null) {
                try {
                    StationCoordinates(row.latitude, row.longitude)
                } catch (invalid: IllegalArgumentException) {
                    if (snapshot.search.radiusKm != null) throw invalid
                    null
                }
            } else null
            OspzStation(
                id = row.stationId, name = row.name, address = row.address, brand = row.brand,
                location = location, insertDate = row.insertDate?.let(Instant::ofEpochMilli),
                fuels = offers[row.stationId].orEmpty().map { offer ->
                    OspzFuelPrice(
                        fuelId = offer.fuelId, name = offer.fuelName, isSelf = offer.isSelf,
                        price = offer.priceInThousandths?.let { PriceInThousandths.fromEuros(BigDecimal.valueOf(it, 3)) },
                        insertDate = null, validityDate = null,
                    )
                },
            )
        }
        val distances: Map<Long, Double> = if (snapshot.search.radiusKm == null) emptyMap() else {
            snapshot.stations.associate { it.stationId to requireNotNull(it.distanceKm) }
        }
        return SavedSearch(snapshot.search, stations, distances)
    }

    suspend fun clear() {
        dao.clearSearch()
        lastWrite.value = null
    }

    suspend fun save(
        criteria: LastSearch,
        stations: List<OspzStation>,
        distancesKm: Map<Long, Double> = emptyMap(),
    ) {
        val rows = stations.mapIndexed { position, station ->
            LastSearchStation(
                stationId = station.id, position = position, name = station.name, brand = station.brand,
                address = station.address, latitude = station.location?.latitude, longitude = station.location?.longitude,
                insertDate = station.insertDate?.toEpochMilli(), distanceKm = distancesKm[station.id],
            )
        }
        val offers = stations.flatMap { station ->
            station.fuels.mapIndexed { position, fuel ->
                LastSearchOffer(station.id, position, fuel.fuelId, fuel.name, fuel.isSelf, fuel.price?.value)
            }
        }
        dao.replace(LastSearchSnapshot(criteria, rows, offers))
        lastWrite.value = criteria
    }
}
