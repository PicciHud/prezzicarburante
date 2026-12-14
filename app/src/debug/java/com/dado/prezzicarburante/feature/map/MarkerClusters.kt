package com.dado.prezzicarburante.feature.map

// Input pairs follow marker price order, then station ID. Any trailing reference is not a station.
internal class MarkerClusters(size: Int) {
    private val anchors = IntArray(size)
    private val owner = IntArray(size)
    private val counts = IntArray(size)

    fun count(index: Int): Int = counts[index]

    // Copy only on a confirmed tap. The next frame reuses all three arrays.
    fun members(anchor: Int): List<Int> = owner.indices.filter { owner[it] == anchor }

    fun project(pixels: DoubleArray, width: Float, height: Float, density: Float, selected: Int = -1) {
        val radius = 40.0 * density
        var used = 0
        counts.fill(0)
        owner.fill(-1)
        for (i in owner.indices) {
            val x = pixels[2 * i]
            val y = pixels[2 * i + 1]
            if (x !in 0.0..width.toDouble() || y !in 0.0..height.toDouble()) continue
            // A station with an open card stays independent at its actual position.
            var anchor = i
            if (i != selected) {
                var best = radius * radius
                for (j in 0 until used) {
                    val candidate = anchors[j]
                    val dx = x - pixels[2 * candidate]
                    val dy = y - pixels[2 * candidate + 1]
                    val distance = dx * dx + dy * dy
                    if (distance < best || (distance == best && anchor == i)) {
                        anchor = candidate
                        best = distance
                    }
                }
                if (anchor == i) anchors[used++] = i
            }
            owner[i] = anchor
            counts[anchor]++
        }
    }
}
