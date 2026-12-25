package com.dado.prezzicarburante.data.map

internal enum class MapStyle { Liberty, Dark }

internal enum class MapResourceKind(val mediaType: String, val maxBytes: Int) {
    TileJson("application/json", 128 * 1024),
    VectorTile("application/vnd.mapbox-vector-tile", 2 * 1024 * 1024),
    RasterTile("image/png", 1024 * 1024),
    SpriteJson("application/json", 512 * 1024),
    SpritePng("image/png", 1024 * 1024),
    Glyphs("application/x-protobuf", 1024 * 1024),
}

/** One reviewed style and one version of the vector tiles. A null result denies the request. */
internal class MapResourcePolicy private constructor(
    private val style: MapStyle,
    private val vectorPrefix: String,
    private val zooms: IntRange,
) {
    fun classify(method: String, url: String): MapResourceKind? {
        if (method != "GET") return null
        val path = providerPath(url) ?: return null
        return when {
            path == "$SPRITE.json" || path == "$SPRITE@2x.json" -> MapResourceKind.SpriteJson
            path == "$SPRITE.png" || path == "$SPRITE@2x.png" -> MapResourceKind.SpritePng
            path.startsWith(vectorPrefix) && validTile(path.substring(vectorPrefix.length), zooms, "pbf") ->
                MapResourceKind.VectorTile
            style == MapStyle.Liberty && path.startsWith(RELIEF) &&
                validTile(path.substring(RELIEF.length), 0..6, "png") -> MapResourceKind.RasterTile
            validGlyphs(path) -> MapResourceKind.Glyphs
            else -> null
        }
    }

    private fun validGlyphs(path: String): Boolean {
        val (face, first, last) = glyphs.matchEntire(path)?.destructured ?: return false
        if (style == MapStyle.Dark && face != "Regular") return false
        val start = first.toInt()
        return start < 65536 && start % 256 == 0 && last.toInt() == start + 255
    }

    private fun validTile(name: String, levels: IntRange, extension: String): Boolean {
        val (z, x, y, suffix) = tile.matchEntire(name)?.destructured ?: return false
        val zoom = z.toInt()
        if (zoom !in levels || suffix != extension) return false
        val side = 1 shl zoom
        return x.toInt() < side && y.toInt() < side
    }

    companion object {
        private const val ORIGIN = "https://tiles.openfreemap.org"
        const val TILE_JSON_URL = "$ORIGIN/planet"
        private const val SPRITE = "sprites/ofm_f384/ofm"
        private const val RELIEF = "natural_earth/ne2sr/"
        private const val NUMBER = "(0|[1-9][0-9]{0,4})"
        private val tile = Regex("""$NUMBER/$NUMBER/$NUMBER\.(pbf|png)""")
        private val glyphs = Regex("""fonts/Noto%20Sans%20(Regular|Bold|Italic)/$NUMBER-$NUMBER\.pbf""")
        private val template = Regex("""(planet/[0-9]{8}_[0-9]{6}_pt/)\{z\}/\{x\}/\{y\}\.pbf""")

        // Inspect the exact spelling supplied by the caller. Never decode or resolve path segments.
        private fun providerPath(url: String): String? = when {
            url.length > 128 -> null
            url.startsWith("$ORIGIN/") -> url.removePrefix("$ORIGIN/")
            url.startsWith("$ORIGIN:443/") -> url.removePrefix("$ORIGIN:443/")
            else -> null
        }

        // Reserve /planet for the metadata loader and keep it out of the rendering policy.
        fun allowsTileJson(method: String, url: String): Boolean =
            method == "GET" && providerPath(url) == "planet"

        fun fromTemplate(
            style: MapStyle,
            tileTemplate: String,
            minZoom: Int,
            maxZoom: Int,
        ): MapResourcePolicy? {
            if (minZoom !in 0..14 || maxZoom !in minZoom..14) return null
            val path = providerPath(tileTemplate) ?: return null
            val (prefix) = template.matchEntire(path)?.destructured ?: return null
            return MapResourcePolicy(style, prefix, minZoom..maxZoom)
        }
    }
}
