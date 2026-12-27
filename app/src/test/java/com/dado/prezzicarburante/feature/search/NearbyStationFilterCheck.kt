package com.dado.prezzicarburante.feature.search

import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.OspzFuelPrice
import com.dado.prezzicarburante.data.mimit.OspzJsonReader
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.mimit.PriceInThousandths
import java.io.File

// Independent expected IDs from the 10 December province/region comparison in DATA_SOURCES.md.
internal val areseMilanIds = setOf<Long>(
    3555, 6831, 8741, 11685, 11686, 11689, 11699, 11703, 11712, 11975, 12063, 12065, 17687, 23101,
    24279, 27031, 27947, 28454, 30892, 35445, 35748, 36375, 36451, 37165, 42136, 49834, 50557,
    51333, 53471, 57362, 62694, 63157, 63490, 63980,
)
internal val areseVareseIds = setOf<Long>(30797, 39660, 44094, 47237, 60037)

// Replay a single batch for the station and map checks.
internal fun filterNearbyStations(
    stations: Iterable<OspzStation>,
    centre: StationCoordinates,
    radiusKm: Int,
    fuel: SearchFuel,
    mode: ServiceMode,
): List<NearbyStation> {
    val filter = NearbyStationFilter(centre, radiusKm)
    filter.addArea(stations)
    return filter.results(fuel, mode)
}

private fun checkFillUpCosts() {
    check(parseFillUpTenths("45") == 450 && litresText(450) == "45,0")
    check(parseFillUpTenths("45,5") == 455 && parseFillUpTenths("45.5") == 455)
    check(parseFillUpTenths("0,1") == 1 && parseFillUpTenths("999.9") == 9999)
    for (input in listOf("", "0", "0,0", "-1", "1,23", "1000", "1.", "1e2", "1,2.3")) {
        check(parseFillUpTenths(input) == null)
    }
    val price = PriceInThousandths.fromEuros("1.699".toBigDecimal())
    val offer = OspzFuelPrice(1, "Petrol", true, price, null, null)
    val estimates = FillUpEstimates(450, 1699)
    val first = checkNotNull(estimates.forOffer(offer))
    check(estimates.forOffer(offer.copy(isSelf = false)) === first)
    check(estimates.forOffer(offer.copy(fuelId = 3)) == null)
    check(estimates.forOffer(offer.copy(price = null)) == null)
    check(FillUpEstimates(455, 1699).forOffer(offer)?.total == "77,30")
    check(FillUpEstimates(450, 1669).forOffer(offer)?.extra == "1,35")
    check(estimates.forOffer(offer) === first && first.isMinimum)
    check(offer.fillUpCost(450, 1699) == FillUpCost("76,46", null, true))
    check(offer.copy(fuelId = 2).fillUpCost(450, 1669) == FillUpCost("76,46", "1,35", false))
    check(offer.copy(fuelId = 4).fillUpCost(1, 1698) == FillUpCost("0,17", null, false))
    check(offer.fillUpCost(455)?.total == "77,30")
    check(offer.fillUpCost(null) == null && offer.copy(price = null).fillUpCost(450) == null)
    check(offer.copy(fuelId = 3).fillUpCost(450) == null && offer.copy(fuelId = 99).fillUpCost(450) == null)
}

fun main(args: Array<String>) {
    checkFillUpCosts()
    val directory = File(args.single())
    val expectedByProvince = mapOf("MI" to areseMilanIds, "MB" to emptySet<Long>(), "VA" to areseVareseIds)
    val provinces = expectedByProvince.keys.associateWith { province ->
        OspzJsonReader.readArea(directory.resolve("$province.json").readText())
    }
    check(provinces.mapValues { it.value.size } == mapOf("MI" to 668, "MB" to 203, "VA" to 235))
    val origin = provinces.getValue("MI").single { it.id == 30892L }
    val centre = checkNotNull(origin.location)
    check(centre == StationCoordinates(45.56176087890731, 9.053292274475098))

    fun verify(label: String, candidates: List<OspzStation>, expected: Set<Long>) {
        val result = filterNearbyStations(candidates, centre, 5, SearchFuel.Petrol, ServiceMode.Both)
        val actual = result.map { it.station.id }.toSet()
        check(result.size == actual.size && actual == expected) {
            "$label: ${result.size} rows, missing ${expected - actual}, unexpected ${actual - expected}"
        }
        check(result.all { it.distanceKm in 0.0..5.0 })
        if (30892L in expected) check(result.single { it.station.id == 30892L }.distanceKm == 0.0)
        val byPrice = NearbySort.Price.order(result)
        val prices = byPrice.map { row -> row.station.fuels.mapNotNull { it.price?.value }.minOrNull() }
        check(prices == prices.sortedWith(nullsLast<Long>()))
        val byDistance = NearbySort.Distance.order(result)
        check(byDistance.zipWithNext().all { (a, b) -> a.distanceKm <= b.distanceKm })
        check(byDistance.toSet() == byPrice.toSet())
        check(minimumOfferPrice(byDistance.asSequence().map { it.station }) == prices.firstOrNull())
        if (30892L in expected) check(byDistance.first().station.id == 30892L)
    }
    for ((province, expected) in expectedByProvince) verify(province, provinces.getValue(province), expected)
    val allRows = provinces.values.flatten()
    verify("Province union", allRows, areseMilanIds + areseVareseIds)
    verifyPriceOrder(allRows)
    verifyStationCards(provinces)
    verifyEdgeCases()
    println("Arese 30892, petrol, both modes: exactly 39 IDs within 5 km (MI 34, MB 0, VA 5).")
}

private fun verifyPriceOrder(rows: List<OspzStation>) {
    val station = rows.single { it.id == 3503L }
    val self = station.fuels.single { it.isSelf == true }
    val missing = self.copy(price = null)
    val others = rows.asSequence().filter { it.id != station.id }.take(3).toList()
    val ties = listOf(
        others[0].copy(fuels = listOf(missing)),
        others[1].copy(fuels = listOf(missing, self, self.copy(isSelf = null))),
        others[2].copy(fuels = listOf(missing, missing)),
        station,
    )
    for (input in listOf(rows, ties, ties.reversed())) {
        for (mode in ServiceMode.entries) {
            // Replay the original comparator, including the complete offer list and stable tie order.
            val expected = input.mapNotNull { row ->
                val offers = row.fuels.filter { it.fuelId == SearchFuel.Petrol.portalId && mode.matches(it.isSelf) }
                if (offers.isEmpty()) null else row.copy(fuels = offers)
            }.sortedWith(compareBy(nullsLast()) { row: OspzStation ->
                row.fuels.mapNotNull { it.price?.value }.minOrNull()
            })
            check(SearchFuel.Petrol.matchingStations(input, mode) == expected)
        }
    }
}

private fun verifyStationCards(provinces: Map<String, List<OspzStation>>) {
    for (generic in listOf(null, " ", "Pompe Bianche", "POMPEBIANCHE", "Bandiera non selezionata", "BandieraNonSelezionata")) {
        check(displayBrand(generic) == null && stationBrandLogoRes(generic) == null)
    }
    check(displayBrand(" Eni ") == "Eni" && stationBrandLogoRes(" Eni ") == R.drawable.ic_brand_eni)
    check(stationBrandLogoRes("AgipEni") == R.drawable.ic_brand_eni)
    check(stationBrandLogoRes("AGIP ENI") == R.drawable.ic_brand_eni)
    check(stationBrandLogoRes("Giap") == R.drawable.ic_brand_giap)
    check(stationBrandLogoRes("Vega") == R.drawable.ic_brand_vega)
    check(stationBrandLogoRes("Costantin") == R.drawable.ic_brand_costantin)
    check(stationBrandLogoRes("Enilive") == null)
    check(stationBrandBackground(R.drawable.ic_brand_eni) == 0xFF20242A.toInt())
    check(stationBrandBackground(R.drawable.ic_brand_vega) == 0xFFFFFFFF.toInt())
    check(stationBrandLogoRes("Api-Ip") == R.drawable.ic_brand_ip)
    check(stationBrandLogoRes(" IP ") == R.drawable.ic_brand_ip)
    check(stationBrandLogoRes("q8") == R.drawable.ic_brand_q8)
    check(stationBrandLogoRes("Esso") == R.drawable.ic_brand_esso)
    check(stationBrandLogoRes(" TAMOIL ") == R.drawable.ic_brand_tamoil)
    check(stationBrandLogoRes("Tamoil Italia") == null)
    check(stationBrandLogoRes("Iper") == null)

    val station = provinces.getValue("MI").single { it.id == 3503L }
    val self = station.fuels.single { it.isSelf == true }
    val served = station.fuels.single { it.isSelf == false }
    fun offers(mode: ServiceMode) = SearchFuel.Petrol.matchingStations(listOf(station), mode).single().cardOffers()
    check(offers(ServiceMode.Both) == listOf(self, served))
    check(offers(ServiceMode.Self) == listOf(self))
    check(offers(ServiceMode.Served) == listOf(served))
    check(station.fuels == listOf(served, self))

    val tied = provinces.getValue("VA").single { it.id == 38725L }
    check(tied.cardOffers().map { it.isSelf } == listOf(true, true, false, false))
    val unknown = served.copy(isSelf = null, price = null)
    check(station.copy(fuels = listOf(unknown, self)).cardOffers() == listOf(self, unknown))
    val missing = station.copy(fuels = listOf(unknown))
    check(minimumOfferPrice(sequenceOf(missing)) == null)
    val lowest = station.fuels.minOf { checkNotNull(it.price).value }
    val sameOffers = station.copy(fuels = station.fuels.reversed())
    check(minimumOfferPrice(sequenceOf(missing, station, sameOffers)) == lowest)
    check(!unknown.isMinimum(null) && !unknown.isMinimum(lowest))
    for (row in listOf(station, sameOffers)) {
        check(row.cardOffers().filter { it.isMinimum(lowest) } == row.cardOffers().filter { it.price?.value == lowest })
    }
    check(SearchFuel.Methane.priceFormat == R.string.price_per_kg)
    check(listOf(SearchFuel.Petrol, SearchFuel.Diesel, SearchFuel.Lpg).all { it.priceFormat == R.string.price_per_litre })
}

private fun verifyEdgeCases() {
    val centre = StationCoordinates(0.0, 0.0)
    val petrol = OspzFuelPrice(1, "Benzina", true, null, null, null)
    val served = petrol.copy(isSelf = false)
    val diesel = petrol.copy(fuelId = 2, name = "Gasolio")
    val first = OspzStation(1, null, null, null, centre, null, listOf(petrol))
    fun atKm(km: Double) = StationCoordinates(0.0, Math.toDegrees(km / 6371.0))
    val boundary = first.copy(id = 2, location = atKm(5.0))
    val candidates = listOf(
        first.copy(location = null),
        first,
        first.copy(fuels = listOf(petrol, served)),
        boundary,
        first.copy(id = 3, location = atKm(5.00001)),
        first.copy(id = 4, fuels = listOf(diesel)),
        first.copy(id = 5, location = null),
    )
    val both = filterNearbyStations(candidates, centre, 5, SearchFuel.Petrol, ServiceMode.Both)
    check(both.map { it.station.id } == listOf(1L, 2L))
    check(both.first().station.fuels == listOf(petrol, served))
    // The first eligible row sets the distance even if only a later area has the requested mode.
    val split = NearbyStationFilter(centre, 5)
    split.addArea(listOf(first.copy(location = atKm(5.00001)), first.copy(location = null)))
    split.addArea(listOf(first, boundary))
    split.addArea(listOf(first.copy(location = atKm(1.0), fuels = listOf(served))))
    check(split.results(SearchFuel.Petrol, ServiceMode.Both) == both)
    check(split.results(SearchFuel.Petrol, ServiceMode.Served) ==
        listOf(NearbyStation(first.copy(fuels = listOf(served)), 0.0)))
    // Both distances display as 1.0 km. Only an exact tie keeps the input order.
    val close = listOf(both.first().copy(distanceKm = 1.04), both.last().copy(distanceKm = 1.01))
    check(NearbySort.Distance.order(close) == close.reversed())
    check(NearbySort.Price.order(close).map { it.station.id } == listOf(1L, 2L))
    val tied = both.map { it.copy(distanceKm = 1.0) }
    check(NearbySort.Distance.order(tied) == tied)
    val servedOnly = filterNearbyStations(candidates, centre, 5, SearchFuel.Petrol, ServiceMode.Served)
    check(servedOnly.single().station.fuels == listOf(served))
    check(filterNearbyStations(candidates, centre, 5, SearchFuel.Diesel, ServiceMode.Self).single().station.id == 4L)
    check(filterNearbyStations(candidates, centre, 10, SearchFuel.Lpg, ServiceMode.Both).isEmpty())
    check(runCatching { filterNearbyStations(candidates, centre, 0, SearchFuel.Petrol, ServiceMode.Both) }
        .exceptionOrNull() is IllegalArgumentException)
}
