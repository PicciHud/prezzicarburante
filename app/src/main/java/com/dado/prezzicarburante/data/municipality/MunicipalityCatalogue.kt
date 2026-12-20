package com.dado.prezzicarburante.data.municipality

import android.content.res.AssetManager
import java.io.InputStream
import java.text.Normalizer
import java.util.Locale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal data class MimitTown(val regionId: Int, val province: String, val town: String)

internal data class Municipality(
    val istatCode: String,
    val officialName: String,
    val italianName: String,
    val otherLanguageName: String?,
    val displayProvince: String,
    val displayRegion: String,
    val requestTowns: List<MimitTown>,
)

internal class MunicipalityCatalogue private constructor(private val byCode: Map<String, Municipality>) {
    val municipalities: Collection<Municipality> get() = byCode.values

    fun findByIstatCode(code: String): Municipality? = byCode[code]

    private class IndexedName(val municipality: Municipality, val key: String)
    private class Aliases(val position: Int, val official: String?, val other: String?) {
        fun matches(key: String) = official == key || other == key
        fun startsWith(key: String) = official?.startsWith(key) == true || other?.startsWith(key) == true
    }

    private val index = municipalities.map { IndexedName(it, searchKey(it.italianName)) }
        .sortedWith(compareBy({ it.key }, { it.municipality.displayProvince }))

    private val aliases = index.mapIndexedNotNull { position, entry ->
        val town = entry.municipality
        val official = town.officialName.takeUnless { it == town.italianName }
        val other = town.otherLanguageName?.takeUnless { it == town.italianName || it == official }
        if (official == null && other == null) null
        else Aliases(position, official?.let(::searchKey), other?.let(::searchKey))
    }

    private fun firstPosition(key: String): Int {
        var low = 0
        var high = index.size
        while (low < high) {
            val mid = (low + high) ushr 1
            if (index[mid].key < key) low = mid + 1 else high = mid
        }
        return low
    }

    fun suggestions(text: String): List<Municipality> {
        val key = searchKey(text)
        if (key.isEmpty()) return emptyList()
        val results = ArrayList<Municipality>(SUGGESTION_LIMIT)
        var exactCount = 0
        var position = firstPosition(key)
        // Italian matches are contiguous, with exact matches first. Later aliases can still win.
        val end = minOf(index.size, position + SUGGESTION_LIMIT)
        var aliasIndex = 0
        while (position < end || aliasIndex < aliases.size) {
            // Visit each catalogue position once, even when both names match.
            val primary = if (position < end) position else index.size
            val alias = aliases.getOrNull(aliasIndex)
            val next = minOf(primary, alias?.position ?: index.size)
            val entry = index[next]
            val names = alias?.takeIf { it.position == next }
            if (names != null) aliasIndex++
            if (next == primary) position++
            if (entry.key == key || names?.matches(key) == true) {
                if (results.size == SUGGESTION_LIMIT) results.removeAt(results.lastIndex)
                results.add(exactCount++, entry.municipality)
                if (exactCount == SUGGESTION_LIMIT) break
            } else if (results.size < SUGGESTION_LIMIT &&
                (entry.key.startsWith(key) || names?.startsWith(key) == true)
            ) {
                results.add(entry.municipality)
            }
        }
        return results
    }

    /** Old snapshots contain the submitted town, sometimes entered in lower case. */
    fun singleTownForSnapshot(region: Int, province: String, town: String): Municipality? =
        municipalities.singleOrNull { municipality ->
            municipality.requestTowns.singleOrNull()?.let { key ->
                key.regionId == region && key.province == province && key.town.equals(town.trim(), ignoreCase = true)
            } == true
        }

    companion object {
        private const val SUGGESTION_LIMIT = 10
        private val istatCode = Regex("[0-9]{6}")
        private val province = Regex("[A-Z]{2}")

        fun load(assets: AssetManager): MunicipalityCatalogue =
            assets.open("municipalities/catalogue.json").use { read(it) }

        internal fun read(input: InputStream): MunicipalityCatalogue {
            val root = Json.parseToJsonElement(input.bufferedReader(Charsets.UTF_8).readText()).jsonObject
            require(root.getValue("version").integer() == 1) { "Unsupported municipality catalogue" }
            val regions = root.getValue("regions").jsonObject
            val byCode = mutableMapOf<String, Municipality>()
            val assignedTowns = mutableSetOf<MimitTown>()
            for (element in root.getValue("places").jsonArray) {
                val row = element.jsonArray
                require(row.size == 7)
                val code = row[0].text()
                val displayProvince = row[4].text()
                require(istatCode.matches(code) && province.matches(displayProvince))
                val regionId = row[5].integer()
                val regionName = regions.getValue(regionId.toString()).text()
                val towns = row[6].jsonArray
                require(towns.size in 1..2)
                val requestTowns = towns.map { pair ->
                    val fields = pair.jsonArray
                    require(fields.size == 2)
                    val requestProvince = fields[0].text()
                    require(province.matches(requestProvince))
                    val key = MimitTown(regionId, requestProvince, fields[1].text())
                    require(assignedTowns.add(key)) { "Duplicate MIMIT town" }
                    key
                }
                val municipality = Municipality(
                    code, row[1].text(), row[2].text(), row[3].takeUnless { it == JsonNull }?.text(),
                    displayProvince, regionName, requestTowns,
                )
                require(byCode.put(code, municipality) == null) { "Duplicate ISTAT code" }
            }
            require(byCode.isNotEmpty())
            return MunicipalityCatalogue(byCode)
        }
    }
}

private fun JsonElement.text(): String = jsonPrimitive.run {
    require(isString && content.isNotBlank())
    content
}

private fun JsonElement.integer(): Int = jsonPrimitive.run {
    require(!isString)
    int
}

private val combiningMarks = Regex("\\p{M}+")

private fun searchKey(name: String): String =
    Normalizer.normalize(name.trim().lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(combiningMarks, "")
        .replace('’', '\'')
        .replace('‘', '\'')
        .replace('ʼ', '\'')
