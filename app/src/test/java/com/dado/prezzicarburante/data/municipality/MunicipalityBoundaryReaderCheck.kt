package com.dado.prezzicarburante.data.municipality

import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.municipality.MunicipalityPosition.Boundary
import com.dado.prezzicarburante.data.municipality.MunicipalityPosition.Inside
import com.dado.prezzicarburante.data.municipality.MunicipalityPosition.Outside
import com.dado.prezzicarburante.data.municipality.MunicipalityPosition.Unavailable
import java.io.File
import java.io.IOException
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.HexFormat

object MunicipalityBoundaryReaderCheck {
    @JvmStatic
    fun main(args: Array<String>) {
        val dir = File(args.single())
        val catalogue = dir.resolve("catalogue.json").inputStream().use { MunicipalityCatalogue.read(it) }
        RandomAccessFile(dir.resolve("boundaries.mcb"), "r").use { file ->
            fun read(offset: Int, size: Int): ByteArray {
                file.seek(offset.toLong())
                return ByteArray(size).also { file.readFully(it) }
            }
            val reads = mutableSetOf<Int>()
            val reader = MunicipalityBoundaryReader(file.length()) { offset, size ->
                if (offset == 0) {
                    check(size == 320649)
                } else {
                    check(offset >= 320649 && size in 1..32768 && reads.add(offset))
                }
                read(offset, size)
            }
            val digest = MessageDigest.getInstance("SHA-256")
            val word = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN)
            fun number(value: Int) {
                word.putInt(0, value)
                digest.update(word.array())
            }
            val blocks = mutableListOf<Int>()
            val allBlocks = mutableSetOf<Int>()
            for (town in catalogue.municipalities.sortedBy { it.istatCode }) {
                reads.clear()
                val code = town.istatCode
                val boundary = reader.read(code)
                check(reads.size in 1..12)
                blocks.add(reads.size)
                allBlocks.addAll(reads)
                number(code.toInt())
                val count = if (code == "018094" || code == "024129") 2 else 1
                check(boundary.components.size == count)
                number(count)
                for (component in boundary.components) {
                    number(component.size)
                    for (ring in component) {
                        number(ring.size / 2)
                        val bytes = ByteBuffer.allocate(ring.size * 8).order(ByteOrder.LITTLE_ENDIAN)
                        for (value in ring) bytes.putLong(value)
                        digest.update(bytes.array())
                    }
                }
            }
            // Independent Python reconstruction, including ordering, ring closures and merged components.
            val expected = "f2e9d19e1b5235f17af41327e18aacdafe942071d5c0a9a9ac7fa95afb672865"
            check(HexFormat.of().formatHex(digest.digest()) == expected)
            blocks.sort()
            check(blocks.size == 7894 && allBlocks.size == 606)
            check(blocks[blocks.size / 2] == 3 && blocks[(blocks.size * 0.95).toInt()] == 6 && blocks.last() == 12)
            val plain = MunicipalityBoundaryReader(file.length(), ::read)
            checkStations(plain)
            checkGeometry(plain)
            checkFailures(file.length(), ::read)
        }
        println("Verified all 7,894 municipalities and 606 blocks, public points, geometry and read failures.")
    }

    private fun checkStations(reader: MunicipalityBoundaryReader) {
        // Public MIMIT registry points, 12 December 2026. A position alone does not establish a town assignment.
        val udine = reader.read("030129")
        val cervignano = StationCoordinates(45.82927, 13.331759) // 55979
        val pozzuolo = StationCoordinates(46.01779, 13.2325) // 35355
        val fromPordenone = StationCoordinates(46.059614, 13.2425249) // 7261
        check(udine.classify(cervignano) == Outside && reader.read("030023").classify(cervignano) == Inside)
        check(udine.classify(pozzuolo) == Outside && reader.read("030079").classify(pozzuolo) == Inside)
        check(udine.classify(fromPordenone) == Inside && reader.read("093033").classify(fromPordenone) == Outside)
        check(udine.classify(StationCoordinates(46.02313061916407, 13.2724928855896)) == Inside) // 7293
        check(udine.classify(StationCoordinates(46.0480349, 13.2125099)) == Inside) // 54414
        val arese = StationCoordinates(45.56176087890731, 9.053292274475098) // 30892
        check(reader.read("015009").classify(arese) == Inside && udine.classify(arese) == Outside)
        // A two-millimetre box tests the projected point independently of the municipality size.
        val x = 504159000L
        val y = 5045359377L
        val box = longArrayOf(
            x - 1, y - 1, x - 1, y + 1, x + 1, y + 1, x + 1, y - 1, x - 1, y - 1,
        )
        check(MunicipalityBoundary(listOf(listOf(box))).classify(arese) == Inside)
        check(udine.classify(null) == Unavailable)
        check(udine.classify(StationCoordinates(0.0, 0.0)) == Unavailable)
        check(udine.classify(StationCoordinates(90.0, 9.0)) == Outside)
    }

    private fun checkGeometry(reader: MunicipalityBoundaryReader) {
        // Midpoints of interior horizontal chords in each January predecessor polygon.
        val montalto = reader.read("018094")
        check(montalto.classifyMillimetres(520294249L, 4982777007L) == Inside)
        check(montalto.classifyMillimetres(516962069L, 4979764526L) == Inside)
        val castegnero = reader.read("024129")
        check(castegnero.classifyMillimetres(704042367L, 5034730054L) == Inside)
        check(castegnero.classifyMillimetres(702384451L, 5033632062L) == Inside)

        val y = 5_000_000_000L
        fun square(a: Long, b: Long) = longArrayOf(a, y + a, a, y + b, b, y + b, b, y + a, a, y + a)
        val test = MunicipalityBoundary(listOf(
            listOf(square(10, 100), square(20, 80), square(30, 70)),
            listOf(square(110, 150)),
        ))
        check(test.classifyMillimetres(10, y + 10) == Boundary)
        check(test.classifyMillimetres(15, y + 10) == Boundary)
        check(test.classifyMillimetres(20, y + 50) == Boundary)
        check(test.classifyMillimetres(19, y + 50) == Inside)
        check(test.classifyMillimetres(21, y + 50) == Outside)
        check(test.classifyMillimetres(50, y + 50) == Inside)
        check(test.classifyMillimetres(120, y + 120) == Inside)
        check(test.classifyMillimetres(105, y + 105) == Outside)

        // The horizontal ray through the centre hits two vertices of the diamond.
        val diamond = longArrayOf(10, y, 20, y + 10, 30, y, 20, y - 10, 10, y)
        val diagonal = MunicipalityBoundary(listOf(listOf(diamond)))
        check(diagonal.classifyMillimetres(9, y) == Outside)
        check(diagonal.classifyMillimetres(20, y) == Inside)
        check(diagonal.classifyMillimetres(15, y + 5) == Boundary)
    }

    private fun checkFailures(length: Long, read: (Int, Int) -> ByteArray) {
        fun rejected(action: () -> Unit) {
            check(runCatching(action).exceptionOrNull() is IOException)
        }
        rejected { MunicipalityBoundaryReader(length - 1, read) }
        rejected { MunicipalityBoundaryReader(length, read).read("000000") }
        val invalid = runCatching { MunicipalityBoundaryReader(length, read).read("30129") }
        check(invalid.exceptionOrNull() is IllegalArgumentException)
        for (index in listOf(true, false)) {
            rejected {
                MunicipalityBoundaryReader(length) { offset, size ->
                    read(offset, size).also {
                        if ((offset == 0) == index) it[it.lastIndex] = (it.last().toInt() xor 1).toByte()
                    }
                }.read("030129")
            }
        }
        rejected {
            MunicipalityBoundaryReader(length) { offset, size ->
                read(offset, if (offset == 0) size else size - 1)
            }.read("030129")
        }
    }
}
