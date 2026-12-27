package com.dado.prezzicarburante.feature.search

import com.dado.prezzicarburante.data.mimit.OspzFuelPrice
import com.dado.prezzicarburante.data.settings.fillUpTenthsRange
import java.math.BigDecimal
import java.math.RoundingMode

private val litresInput = Regex("[0-9]{1,3}([.,][0-9])?")

internal fun parseFillUpTenths(input: String): Int? {
    if (!litresInput.matches(input)) return null
    return input.replace(',', '.').toBigDecimal().movePointRight(1).intValueExact()
        .takeIf { it in fillUpTenthsRange }
}

internal fun litresText(tenths: Int): String = "${tenths / 10},${tenths % 10}"

internal val OspzFuelPrice.supportsFillUp: Boolean
    get() = price != null && when (fuelId) {
        SearchFuel.Petrol.portalId, SearchFuel.Diesel.portalId, SearchFuel.Lpg.portalId -> true
        else -> false
    }

internal data class FillUpCost(val total: String, val extra: String?, val isMinimum: Boolean)

private fun BigDecimal.amountText() = toPlainString().replace('.', ',')

internal fun OspzFuelPrice.fillUpCost(tenths: Int?, minimum: Long? = null): FillUpCost? {
    if (tenths == null || !supportsFillUp) return null
    val unit = price?.value ?: return null
    val litres = BigDecimal.valueOf(tenths.toLong(), 1)
    fun total(value: Long) = BigDecimal.valueOf(value, 3).multiply(litres).setScale(2, RoundingMode.HALF_UP)
    val cost = total(unit)
    // Compare the amounts the user actually sees, including half-cent rounding.
    val extra = minimum?.let { cost.subtract(total(it)) }?.takeIf { it.signum() > 0 }
    return FillUpCost(cost.amountText(), extra?.amountText(), unit == minimum)
}

// Scoped to one list or detail. Eligible fuels use the same per-litre calculation.
internal class FillUpEstimates(private val tenths: Int, private val minimum: Long? = null) {
    val litres = litresText(tenths)
    private val costs = HashMap<Long, FillUpCost>()

    fun forOffer(offer: OspzFuelPrice): FillUpCost? {
        if (!offer.supportsFillUp) return null
        val unit = offer.price?.value ?: return null
        return costs[unit] ?: offer.fillUpCost(tenths, minimum)?.also { costs[unit] = it }
    }
}

internal fun activeMinimum(town: SearchForm, nearby: NearbyForm): Long? =
    if (nearby.status == NearbyStatus.Hidden) minimumOfferPrice(town.stations.orEmpty().asSequence())
    else minimumOfferPrice(nearby.stations.orEmpty().asSequence().map { it.station })
