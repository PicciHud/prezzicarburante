package com.dado.prezzicarburante.data.municipality

import android.content.res.AssetManager
import android.system.ErrnoException
import android.system.Os
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import java.util.zip.DataFormatException
import java.util.zip.Inflater
import kotlin.math.abs

private const val ASSET_SIZE = 17_847_948
private const val TOWNS = 7894
private const val ARCS = 25_040
private const val BLOCK_SIZE = 32_768
private const val RAW_SIZE = 19_829_298
private const val BLOCKS = (RAW_SIZE + BLOCK_SIZE - 1) / BLOCK_SIZE
private const val DIRECTORY = 64
private const val REFERENCES = DIRECTORY + TOWNS * 8
private const val ARC_TABLE = REFERENCES + 154_841
private const val BLOCK_TABLE = ARC_TABLE + (ARCS + 1) * 4
private const val PAYLOAD = BLOCK_TABLE + (BLOCKS + 1) * 4

// Pins the header (including the body digest) and all three indexes without reading every block.
private const val INDEX_SHA256 = "79c72c94ba82b8d12c9ab86e19493f3f8f5fb4643bc38b4f46dbd6a78cb801b8"

private fun valid(condition: Boolean) {
    if (!condition) throw IOException("Invalid MCB1 boundary data")
}

/** Blocking positional reads relative to the uncompressed asset. Call off the main thread. */
internal class MunicipalityBoundaryReader(
    length: Long,
    private val readAt: (offset: Int, size: Int) -> ByteArray,
) {
    private val index: ByteBuffer

    init {
        valid(length == ASSET_SIZE.toLong())
        val bytes = readAt(0, PAYLOAD)
        valid(bytes.size == PAYLOAD)
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        valid(digest.joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') } == INDEX_SHA256)
        index = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
    }

    fun read(istatCode: String): MunicipalityBoundary {
        require(istatCode.length == 6 && istatCode.all { it in '0'..'9' })
        val code = istatCode.toInt()
        var low = 0
        var high = TOWNS
        while (low < high) {
            val mid = (low + high) ushr 1
            if (index.getInt(DIRECTORY + mid * 8) < code) low = mid + 1 else high = mid
        }
        val entry = DIRECTORY + low * 8
        if (low == TOWNS || index.getInt(entry) != code) throw IOException("Unknown municipality code")
        val start = REFERENCES + index.getInt(entry + 4)
        val end = if (low == TOWNS - 1) ARC_TABLE else REFERENCES + index.getInt(entry + 12)
        val refs = ByteBuffer.wrap(index.array(), start, end - start)
        val blocks = mutableMapOf<Int, ByteArray>()
        val components = List(refs.count(2)) {
            List(refs.count(69)) {
                val parts = List(refs.count(31)) {
                    val ref = refs.signed()
                    valid(ref != 0L && ref in -ARCS.toLong()..ARCS.toLong())
                    val arc = readArc(abs(ref.toInt()) - 1, blocks)
                    if (ref < 0) arc.reversePoints()
                    arc
                }
                joinRing(parts)
            }
        }
        valid(!refs.hasRemaining())
        return MunicipalityBoundary(components)
    }

    private fun arcData(id: Int, blocks: MutableMap<Int, ByteArray>): ByteBuffer {
        val offset = ARC_TABLE + 4 * id
        val start = index.getInt(offset)
        val end = index.getInt(offset + 4)
        valid(start >= 0 && end <= RAW_SIZE && end - start in 1..35_427)
        fun blockAt(position: Int): ByteArray {
            val number = position / BLOCK_SIZE
            return blocks.getOrPut(number) {
                valid(blocks.size < 12)
                readBlock(number)
            }
        }
        // The validated end excludes the inflater's extra byte, even in the short final block.
        if (start / BLOCK_SIZE == (end - 1) / BLOCK_SIZE) {
            return ByteBuffer.wrap(blockAt(start), start % BLOCK_SIZE, end - start)
        }
        val bytes = ByteArray(end - start)
        var pos = start
        while (pos < end) {
            val block = blockAt(pos)
            val from = pos % BLOCK_SIZE
            val size = minOf(end - pos, BLOCK_SIZE - from)
            valid(size > 0)
            block.copyInto(bytes, pos - start, from, from + size)
            pos += size
        }
        return ByteBuffer.wrap(bytes)
    }

    private fun readArc(id: Int, blocks: MutableMap<Int, ByteArray>): LongArray {
        val data = arcData(id, blocks)
        val points = LongArray(2 * data.count(7405))
        valid(points.size >= 4)
        var x = 0L
        var y = 0L
        for (i in points.indices step 2) {
            x += data.signed()
            y += data.signed()
            valid(x in 1L until 1_500_000_000L && y in 3_000_000_001L until 6_000_000_000L)
            valid(i == 0 || x != points[i - 2] || y != points[i - 1])
            points[i] = x
            points[i + 1] = y
        }
        valid(!data.hasRemaining())
        return points
    }

    private fun readBlock(number: Int): ByteArray {
        val offset = BLOCK_TABLE + 4 * number
        val start = index.getInt(offset)
        val end = index.getInt(offset + 4)
        valid(start >= 0 && end <= ASSET_SIZE - PAYLOAD && end - start in 1..BLOCK_SIZE)
        val compressed = readAt(PAYLOAD + start, end - start)
        valid(compressed.size == end - start)
        val expected = minOf(BLOCK_SIZE, RAW_SIZE - number * BLOCK_SIZE)
        val inflater = Inflater()
        try {
            inflater.setInput(compressed)
            val output = ByteArray(expected + 1)
            var count = 0
            while (!inflater.finished()) {
                val produced = inflater.inflate(output, count, output.size - count)
                valid(produced > 0 || inflater.finished())
                count += produced
                valid(count <= expected)
            }
            valid(count == expected && inflater.remaining == 0)
            return output
        } catch (e: DataFormatException) {
            throw IOException("Invalid MCB1 compressed block", e)
        } finally {
            inflater.end()
        }
    }

    companion object {
        /** The descriptor can point into an APK. Never read relative to the APK's own start. */
        fun load(assets: AssetManager, istatCode: String): MunicipalityBoundary =
            assets.openFd("municipalities/boundaries.mcb").use { asset ->
                val reader = MunicipalityBoundaryReader(asset.declaredLength) { offset, size ->
                    val bytes = ByteArray(size)
                    var done = 0
                    while (done < size) {
                        val count = try {
                            Os.pread(asset.fileDescriptor, bytes, done, size - done, asset.startOffset + offset + done)
                        } catch (e: ErrnoException) {
                            throw IOException("Cannot read municipal boundaries", e)
                        }
                        valid(count > 0)
                        done += count
                    }
                    bytes
                }
                reader.read(istatCode)
            }
    }
}

private fun ByteBuffer.number(): Long {
    var value = 0L
    for (shift in 0..28 step 7) {
        valid(hasRemaining())
        val byte = get().toInt() and 255
        value = value or ((byte and 127).toLong() shl shift)
        if (byte < 128) {
            valid(shift == 0 || byte != 0)
            return value
        }
    }
    throw IOException("Oversized MCB1 integer")
}

private fun ByteBuffer.count(limit: Int): Int {
    val n = number()
    valid(n in 1L..limit.toLong())
    return n.toInt()
}

private fun ByteBuffer.signed(): Long {
    val n = number()
    return (n ushr 1) xor -(n and 1L)
}

private fun LongArray.reversePoints() {
    for (i in 0 until size / 2 step 2) {
        val j = size - i - 2
        for (axis in 0..1) {
            val temp = this[i + axis]
            this[i + axis] = this[j + axis]
            this[j + axis] = temp
        }
    }
}

private fun joinRing(parts: List<LongArray>): LongArray {
    val size = 2 + parts.sumOf { it.size - 2 }
    valid(size in 8..50_156)
    val first = parts.first()
    val last = parts.last()
    valid(first[0] == last[last.size - 2] && first[1] == last.last())
    if (parts.size == 1) return first
    val ring = LongArray(size)
    var pos = 0
    for (part in parts) {
        if (pos > 0) {
            valid(ring[pos - 2] == part[0] && ring[pos - 1] == part[1])
            pos -= 2
        }
        part.copyInto(ring, pos)
        pos += part.size
    }
    return ring
}
