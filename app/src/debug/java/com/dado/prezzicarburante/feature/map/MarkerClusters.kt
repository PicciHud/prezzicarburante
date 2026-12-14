package com.dado.prezzicarburante.feature.map

/** Group only dots reached by one confirmed tap. Indices follow price order, then station ID. */
internal class MarkerClusters(size: Int) {
    private val xs = FloatArray(size) { Float.NaN }
    private val ys = FloatArray(size)

    fun beginFrame() {
        xs.fill(Float.NaN)
    }

    fun dot(index: Int, x: Float, y: Float) {
        xs[index] = x
        ys[index] = y
    }

    fun hits(
        x: Float,
        y: Float,
        radius: Float,
        selected: Int,
        covered: (Float, Float) -> Boolean,
    ): List<Int> {
        val members = mutableListOf<Int>()
        var nearest = -1
        var best = Float.POSITIVE_INFINITY
        for (i in xs.indices) {
            val dx = x - xs[i]
            val dy = y - ys[i]
            val distance = dx * dx + dy * dy
            if (!distance.isFinite() || distance > radius * radius || covered(xs[i], ys[i])) continue
            members.add(i)
            if (distance < best || (distance == best && i == selected)) {
                nearest = i
                best = distance
            }
        }
        // Tapping the highlighted station again dismisses its card, even at a shared position.
        return if (selected >= 0 && nearest == selected) listOf(selected) else members
    }
}
