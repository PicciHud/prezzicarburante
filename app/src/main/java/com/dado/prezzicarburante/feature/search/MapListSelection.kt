package com.dado.prezzicarburante.feature.search

/** Only the ID, search mode and label resource travel from the open map card to the list. */
internal class MapListSelection(val stationId: Long, val fromNearby: Boolean, val label: Int) {
    fun rowIndex(town: SearchForm, nearby: NearbyForm): Int? {
        if (fromNearby != (nearby.status != NearbyStatus.Hidden)) return null
        if (fromNearby) {
            if (nearby.busy) return null
            val rows = nearby.stations ?: return null
            return rows.indices.singleOrNull { rows[it].station.id == stationId }
        }
        if (town.status == SearchStatus.Restoring || town.status == SearchStatus.Loading) return null
        val rows = town.stations ?: return null
        return rows.indices.singleOrNull { rows[it].id == stationId }
    }
}
