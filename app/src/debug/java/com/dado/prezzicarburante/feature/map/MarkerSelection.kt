package com.dado.prezzicarburante.feature.map

/** Indices belong to one immutable price-ordered marker list. A new list gets a new selection. */
internal class MarkerSelection(size: Int) {
    private class Target {
        var x = 0f
        var y = 0f
        var dot = false
        var label = false
        var left = 0f
        var top = 0f
        var right = 0f
        var bottom = 0f
    }

    private val targets = Array(size) { Target() }
    private var referenceX = 0f
    private var referenceY = 0f
    private var referenceRadius = 0f
    var selected = -1
        private set

    fun clear() {
        selected = -1
    }

    // Place the selected price first and paint its dot last. Preserve the order of all other prices.
    fun indexAt(rank: Int): Int = when {
        selected < 0 || rank > selected -> rank
        rank == 0 -> selected
        else -> rank - 1
    }

    fun beginFrame() {
        referenceRadius = 0f
        for (target in targets) {
            target.dot = false
            target.label = false
        }
    }

    fun reference(x: Float, y: Float, radius: Float) {
        referenceX = x
        referenceY = y
        referenceRadius = radius
    }

    fun dot(index: Int, x: Float, y: Float) {
        val target = targets[index]
        target.x = x
        target.y = y
        target.dot = true
    }

    fun label(index: Int, left: Float, top: Float, right: Float, bottom: Float) {
        val target = targets[index]
        target.left = left
        target.top = top
        target.right = right
        target.bottom = bottom
        target.label = true
    }

    private fun onReference(x: Float, y: Float): Boolean {
        val dx = x - referenceX
        val dy = y - referenceY
        return referenceRadius > 0f && dx * dx + dy * dy <= referenceRadius * referenceRadius
    }

    private fun labelAt(x: Float, y: Float) = targets.indexOfFirst {
        it.label && x in it.left..it.right && y in it.top..it.bottom
    }

    private fun hit(x: Float, y: Float, radius: Float): Int {
        if (onReference(x, y)) return -1
        val label = labelAt(x, y)
        if (label >= 0) return label

        var nearest = -1
        var limit = radius * radius
        for (rank in targets.indices) {
            val index = indexAt(rank)
            val target = targets[index]
            if (!target.dot) continue
            val dx = x - target.x
            val dy = y - target.y
            val distance = dx * dx + dy * dy
            if (distance > limit || (nearest >= 0 && distance == limit)) continue
            // A covered dot must not win a nearby tap outside the covering label.
            if (onReference(target.x, target.y) || labelAt(target.x, target.y) >= 0) continue
            nearest = index
            limit = distance
        }
        return nearest
    }

    fun tap(x: Float, y: Float, radius: Float): Boolean {
        if (!x.isFinite() || !y.isFinite()) return false
        val previous = selected
        val index = hit(x, y, radius)
        selected = if (index == previous) -1 else index
        return previous != selected
    }
}
