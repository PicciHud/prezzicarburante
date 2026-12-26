package com.dado.prezzicarburante.feature.search

import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzFuelPrice
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.settings.AppSettings

internal data class SearchDefaults(
    val fuel: SearchFuel,
    val mode: ServiceMode,
    val radiusKm: Int,
    val lpgMode: ServiceMode,
    val defaultMunicipalityIstatCode: String?,
) {
    val initialMode: ServiceMode get() = modeFor(fuel)

    fun modeFor(selected: SearchFuel): ServiceMode = if (selected == SearchFuel.Lpg) lpgMode else mode

    // A confirmed change wins only for its own field. Crossing the LPG boundary switches presets.
    fun changedMode(previous: SearchDefaults, from: SearchFuel, to: SearchFuel): ServiceMode? =
        modeFor(to).takeIf { (from == SearchFuel.Lpg) != (to == SearchFuel.Lpg) || previous.modeFor(to) != it }

    fun modeAfterSwitch(from: SearchFuel, to: SearchFuel, current: ServiceMode): ServiceMode =
        if (from == SearchFuel.Lpg || to == SearchFuel.Lpg) modeFor(to) else current
}

internal fun AppSettings.searchDefaults() = SearchDefaults(
    fuel = SearchFuel.entries.single { it.portalId == fuel.portalId },
    mode = ServiceMode.entries.single { it.code == mode.code },
    radiusKm = radiusKm,
    defaultMunicipalityIstatCode = defaultMunicipalityIstatCode,
    lpgMode = ServiceMode.entries.single { it.code == lpgMode.code },
)

private class StationMatch(val station: OspzStation, val minimum: Long?)

internal enum class SearchFuel(val portalId: Long, val label: Int, val priceFormat: Int) {
    Petrol(1, R.string.fuel_petrol, R.string.price_per_litre),
    Diesel(2, R.string.fuel_diesel, R.string.price_per_litre),
    Lpg(4, R.string.fuel_lpg, R.string.price_per_litre),
    Methane(3, R.string.fuel_methane, R.string.price_per_kg);

    fun queryCode(mode: ServiceMode): String = "${portalId}-${mode.code}"

    fun matchingStations(stations: List<OspzStation>, mode: ServiceMode): List<OspzStation> {
        val matches = mutableListOf<StationMatch>()
        for (station in stations) {
            var offers: ArrayList<OspzFuelPrice>? = null
            var minimum: Long? = null
            for (offer in station.fuels) {
                if (offer.fuelId != portalId || !mode.matches(offer.isSelf)) continue
                if (offers == null) offers = ArrayList(2)
                offers.add(offer)
                val price = offer.price?.value ?: continue
                if (minimum == null || price < minimum) minimum = price
            }
            if (offers != null) matches.add(StationMatch(station.copy(fuels = offers), minimum))
        }
        // Stable sort preserves input order for ties, including stations with no known price.
        matches.sortWith(compareBy(nullsLast()) { match: StationMatch -> match.minimum })
        return matches.map { it.station }
    }
}

internal enum class ServiceMode(val code: String, val label: Int) {
    Both("x", R.string.mode_both),
    Self("1", R.string.mode_self),
    Served("0", R.string.mode_served);

    fun matches(isSelf: Boolean?): Boolean = when (this) {
        Both -> true
        Self -> isSelf == true
        Served -> isSelf == false
    }
}
