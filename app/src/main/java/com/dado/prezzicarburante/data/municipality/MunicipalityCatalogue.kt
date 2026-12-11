package com.dado.prezzicarburante.data.municipality

import android.content.res.AssetManager
import java.io.InputStream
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

    companion object {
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
