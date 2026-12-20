package com.dado.prezzicarburante.feature.search

import com.dado.prezzicarburante.data.mimit.OspzJsonReader
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.mimit.mergeSingleTownStations
import com.dado.prezzicarburante.data.municipality.MunicipalityBoundary
import com.dado.prezzicarburante.data.municipality.MunicipalityBoundaryReader
import com.dado.prezzicarburante.data.municipality.MunicipalityCatalogue
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking

internal object MunicipalityFilterCheck {
    @JvmStatic
    fun main(args: Array<String>) = runBlocking {
        val dir = File(args[0])
        val catalogue = dir.resolve("catalogue.json").inputStream().use { MunicipalityCatalogue.read(it) }
        fun form(code: String) = SearchForm(selected = checkNotNull(catalogue.findByIstatCode(code)))
        val rows = OspzJsonReader.readArea(File(args[1]).readText())
        verifySingleTownMerge(rows)
        val offers = SearchFuel.Petrol.matchingStations(rows, ServiceMode.Both)
        val station = offers.single { it.id == 30892L }
        val arese = form("015009")
        RandomAccessFile(dir.resolve("boundaries.mcb"), "r").use { file ->
            val reader = MunicipalityBoundaryReader(file.length()) { offset, count ->
                file.seek(offset.toLong())
                ByteArray(count).also { file.readFully(it) }
            }
            // Exercise the filter on a wider fixture. Production passes only the requested town rows.
            var reads = 0
            val result = arese.withCheckedStations(offers) { code ->
                reads++
                reader.read(code)
            }
            val ids = setOf(12065L, 30892L, 37165L)
            check(reads == 1 && result.stations == offers.filter { it.id in ids })
            check(result.stations?.size == 3 && !result.allExcluded)
            val outside = station.copy(location = StationCoordinates(45.82927, 13.331759))
            val zero = station.copy(location = StationCoordinates(0.0, 0.0))
            val missing = station.copy(location = null)
            val udine = form("030129")
            val inside = station.copy(location = StationCoordinates(46.02313061916407, 13.2724928855896))
            val filtered = udine.withCheckedStations(listOf(outside, inside), loadBoundary = reader::read)
            check(filtered.stations == listOf(inside) && filtered.exclusions?.outside == 1)
            check(filtered.exclusions?.unavailableWarningCount == null)
            val outsideOnly = udine.withCheckedStations(listOf(outside), loadBoundary = reader::read)
            check(outsideOnly.allExcluded && outsideOnly.exclusions?.unavailableWarningCount == null)
            val mixed = udine.withCheckedStations(listOf(outside, inside, zero, missing), loadBoundary = reader::read)
            check(mixed.stations == listOf(inside) && mixed.exclusions == MunicipalityExclusions(1, 2))
            check(mixed.exclusions?.unavailableWarningCount == 2)
            val old = mixed.copy(savedAt = Instant.EPOCH)
            val excluded = old.withCheckedStations(listOf(outside, missing), loadBoundary = reader::read)
            check(excluded.allExcluded && excluded.exclusions == MunicipalityExclusions(1, 1))
            check(excluded.savedAt == null && excluded.status == SearchStatus.Idle)
            val empty = old.withCheckedStations(emptyList()) { error("No points to classify") }
            check(empty == udine.copy(stations = emptyList()) && !empty.allExcluded)
            val failed = old.withCheckedStations(listOf(inside)) { throw IOException() }
            check(failed == udine.copy(status = SearchStatus.BoundaryError))
            try {
                old.withCheckedStations(listOf(inside)) { throw CancellationException() }
                error("Cancellation swallowed")
            } catch (_: CancellationException) {
                // Expected.
            }
        }

        // Place the projected Arese reference exactly on an edge, then one millimetre outside.
        fun edge(x: Long): MunicipalityBoundary {
            val y = 5045359377L
            val ring = longArrayOf(x, y - 10, x, y + 10, x + 10, y + 10, x + 10, y - 10, x, y - 10)
            return MunicipalityBoundary(listOf(listOf(ring)))
        }
        check(arese.withCheckedStations(listOf(station)) { edge(504159000L) }.stations == listOf(station))
        check(arese.withCheckedStations(listOf(station)) { edge(504159001L) }.allExcluded)
        println("Offline municipality checks passed for eligibility, boundaries, exclusions, errors and cancellation.")
    }

    private fun verifySingleTownMerge(rows: List<OspzStation>) {
        fun verify(input: List<OspzStation>) {
            // Reference the previous grouping algorithm, including offer order and first-row metadata.
            val expected = input.groupBy { it.id }.values.map { group ->
                group.first().copy(fuels = group.flatMap { it.fuels }.distinct())
            }
            check(mergeSingleTownStations(input) == expected)
        }
        verify(emptyList())
        verify(rows)
        verify(rows + rows.asReversed())

        val first = rows.single { it.id == 30892L }
        val other = rows.single { it.id == 12065L }
        val self = first.fuels.single()
        val missing = self.copy(price = null, isSelf = null)
        val duplicate = first.copy(fuels = listOf(self, self))
        val additional = first.copy(location = null, fuels = other.fuels + self)
        val mixed = first.copy(fuels = listOf(missing, self, missing, self.copy(price = null)))
        verify(listOf(duplicate, other))
        verify(listOf(mixed))
        verify(listOf(duplicate, other, additional, mixed, duplicate))
        verify(listOf(additional, other, mixed, first))
        verify(listOf(first.copy(fuels = emptyList()), other, first))
    }
}
