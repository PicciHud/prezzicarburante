package com.dado.prezzicarburante.data.mimit

import java.math.BigDecimal
import java.time.Instant

internal data class OspzStation(
    val id: Long,
    val name: String?,
    val address: String?,
    val brand: String?,
    val location: StationCoordinates?,
    val insertDate: Instant?,
    val fuels: List<OspzFuelPrice>,
)

/** Preserve the first station record and add complementary fuel/service offers from repeated IDs. */
internal fun mergeStationsById(rows: Iterable<OspzStation>): List<OspzStation> {
    val stations = linkedMapOf<Long, OspzStation>()
    for (station in rows) {
        val existing = stations[station.id]
        stations[station.id] = if (existing == null) station else {
            val offers = (existing.fuels + station.fuels).distinctBy { it.fuelId to it.isSelf }
            existing.copy(fuels = offers)
        }
    }
    return stations.values.toList()
}

internal data class StationCoordinates(val latitude: Double, val longitude: Double) {
    init {
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0) {
            "Invalid station coordinates"
        }
    }
}

internal data class OspzFuelPrice(
    val fuelId: Long,
    val name: String,
    val isSelf: Boolean?,
    val price: PriceInThousandths?,
    val insertDate: Instant?,
    val validityDate: Instant?,
)

@JvmInline
internal value class PriceInThousandths private constructor(val value: Long) {
    companion object {
        private val maxEuros = BigDecimal.valueOf(Long.MAX_VALUE, 3)

        fun fromEuros(amount: BigDecimal): PriceInThousandths {
            val normalized = amount.stripTrailingZeros()
            require(normalized.signum() > 0) { "Expected a positive fuel price" }
            require(normalized.scale() <= 3) { "Price exceeds thousandth precision" }
            require(normalized <= maxEuros) {
                "Price exceeds the supported range"
            }
            return PriceInThousandths(normalized.movePointRight(3).longValueExact())
        }
    }
}
