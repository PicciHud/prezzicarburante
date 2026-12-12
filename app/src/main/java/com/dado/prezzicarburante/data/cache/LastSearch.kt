package com.dado.prezzicarburante.data.cache

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dado.prezzicarburante.data.nearby.nearbyRadiiKm

@Entity(tableName = "last_search")
internal data class LastSearch(
    val regionId: Int?,
    val province: String?,
    val town: String?,
    val fuelId: Long,
    val modeCode: String,
    val fetchedAt: Long,
    @PrimaryKey val id: Int = 1,
    val istatCode: String? = null,
    val radiusKm: Int? = null,
) {
    init {
        require(id == 1) { "Only one search can be cached" }
        if (radiusKm == null) {
            require(regionId != null && province != null && town != null)
        } else {
            require(radiusKm in nearbyRadiiKm)
            require(regionId == null && province == null && town == null && istatCode == null)
        }
    }
}

@Entity(
    tableName = "last_search_station",
    foreignKeys = [ForeignKey(
        entity = LastSearch::class,
        parentColumns = ["id"],
        childColumns = ["searchId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["searchId", "position"], unique = true)],
)
internal data class LastSearchStation(
    @PrimaryKey val stationId: Long,
    val position: Int,
    val name: String?,
    val brand: String?,
    val address: String?,
    val latitude: Double?,
    val longitude: Double?,
    val insertDate: Long?,
    val searchId: Int = 1,
    val distanceKm: Double? = null,
)

@Entity(
    tableName = "last_search_offer",
    primaryKeys = ["stationId", "position"],
    foreignKeys = [ForeignKey(
        entity = LastSearchStation::class,
        parentColumns = ["stationId"],
        childColumns = ["stationId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
internal data class LastSearchOffer(
    val stationId: Long,
    val position: Int,
    val fuelId: Long,
    val fuelName: String,
    val isSelf: Boolean?,
    val priceInThousandths: Long?,
)

internal data class LastSearchSnapshot(
    val search: LastSearch,
    val stations: List<LastSearchStation>,
    val offers: List<LastSearchOffer>,
) {
    init {
        val radius = search.radiusKm
        for (station in stations) {
            val distance = station.distanceKm
            if (radius == null) {
                require(distance == null)
            } else {
                require(distance != null && distance in 0.0..radius.toDouble())
            }
        }
    }
}
