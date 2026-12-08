package com.dado.prezzicarburante.feature.search

import com.dado.prezzicarburante.R

internal enum class SearchFuel(val portalId: Long, val label: Int, val priceFormat: Int) {
    Petrol(1, R.string.fuel_petrol, R.string.price_per_litre),
    Diesel(2, R.string.fuel_diesel, R.string.price_per_litre),
    Lpg(4, R.string.fuel_lpg, R.string.price_per_litre),
    Methane(3, R.string.fuel_methane, R.string.price_per_kg);

    val queryCode: String = "${portalId}-x"
}
