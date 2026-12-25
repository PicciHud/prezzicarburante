package com.dado.prezzicarburante.data.map

import kotlin.math.floor
import kotlin.math.roundToInt
import org.maplibre.android.tile.TileOperation

// Session-local identifiers only. Distinguish overscaled tiles and repeated worlds.
internal data class MapTileKey(
    val source: String,
    val x: Int,
    val y: Int,
    val z: Int,
    val wrap: Int,
    val overscaledZ: Int,
) {
    override fun toString() = source

    // Match the reviewed vector and 256 px relief sources, excluding parent prefetches.
    fun matchesZoom(zoom: Double, minZoom: Int, maxZoom: Int): Boolean = when (source) {
        "openmaptiles" -> {
            val level = floor(zoom).toInt()
            level >= minZoom && z == minOf(level, maxZoom) && overscaledZ == level
        }
        "ne2_shaded" -> zoom < 7 && z == minOf((zoom + 1).roundToInt(), 6)
        else -> false
    }
}

// MapLibre can report idle even after a tile error. Only retire recovered tiles
// after a matching load, completed parse and subsequent idle callback.
internal class MapRecovery {
    private class Tile(var deadline: Long) {
        var loaded = false
        var parsed = false
    }

    private val tiles = linkedMapOf<MapTileKey, Tile>()
    val tracking get() = tiles.isNotEmpty()

    fun observe(key: MapTileKey, operation: TileOperation, now: Long) {
        when (operation) {
            TileOperation.RequestedFromNetwork, TileOperation.Error -> {
                val deadline = now + if (operation == TileOperation.Error) 1_500L else 10_000L
                val tile = tiles.getOrPut(key) {
                    if (tiles.size >= 512) tiles.remove(tiles.keys.first())
                    Tile(deadline)
                }
                tile.deadline = minOf(tile.deadline, deadline)
                tile.loaded = false
                tile.parsed = false
            }
            TileOperation.LoadFromNetwork, TileOperation.LoadFromCache -> tiles[key]?.let {
                it.loaded = true
                it.parsed = false
            }
            TileOperation.EndParse -> tiles[key]?.let {
                // A prompt success needs no warning, even if a gesture delays idle.
                it.parsed = it.loaded
                if (it.parsed && now < it.deadline) tiles.remove(key)
            }
            TileOperation.Cancelled -> tiles.remove(key)
            else -> Unit
        }
    }

    fun idle() {
        tiles.values.removeAll { it.parsed }
    }

    // Only the earliest visible deadline needs a wake-up. A past deadline means
    // the warning stays up until the next tile, viewport or idle event.
    fun deadline(visible: (MapTileKey) -> Boolean): Long? {
        var earliest: Long? = null
        for ((key, tile) in tiles) {
            if ((earliest == null || tile.deadline < earliest) && visible(key)) earliest = tile.deadline
        }
        return earliest
    }

    fun clear() = tiles.clear()
}
