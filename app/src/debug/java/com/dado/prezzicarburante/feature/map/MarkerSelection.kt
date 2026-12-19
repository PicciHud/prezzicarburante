package com.dado.prezzicarburante.feature.map

/** Indices belong to one immutable price-ordered marker list. A new list gets a new selection. */
internal class MarkerSelection(size: Int) {
    private class Label {
        var visible = false
        var left = 0f
        var top = 0f
        var right = 0f
        var bottom = 0f
    }

    private val dots = MarkerClusters(size)
    private val labels = Array(size) { Label() }
    private var referenceX = 0f
    private var referenceY = 0f
    private var referenceRadius = 0f
    private var focusFromList = false
    var picked: List<Int> = emptyList()
        private set(value) {
            field = value
            focusFromList = false
        }
    val selected: Int get() = picked.singleOrNull() ?: -1

    fun clear() {
        picked = emptyList()
    }

    fun selectFromList(index: Int): Boolean {
        if (picked.isNotEmpty() || index !in labels.indices) return false
        picked = listOf(index)
        focusFromList = true
        return true
    }

    // Wait for the actual sheet height. Later layouts and ordinary taps must leave the camera free.
    fun takeListFocus(index: Int, sheetHeight: Int): Boolean {
        if (!focusFromList || selected != index || sheetHeight <= 0) return false
        focusFromList = false
        return true
    }

    fun choose(index: Int): Boolean {
        if (picked.size < 2 || index !in picked) return false
        picked = listOf(index)
        return true
    }

    // Place the selected price first and paint its dot last. Preserve the order of all other prices.
    fun indexAt(rank: Int): Int = when {
        selected < 0 || rank > selected -> rank
        rank == 0 -> selected
        else -> rank - 1
    }

    fun beginFrame() {
        referenceRadius = 0f
        dots.beginFrame()
        for (label in labels) label.visible = false
    }

    fun reference(x: Float, y: Float, radius: Float) {
        referenceX = x
        referenceY = y
        referenceRadius = radius
    }

    fun dot(index: Int, x: Float, y: Float) {
        dots.dot(index, x, y)
    }

    fun label(index: Int, left: Float, top: Float, right: Float, bottom: Float) {
        val target = labels[index]
        target.left = left
        target.top = top
        target.right = right
        target.bottom = bottom
        target.visible = true
    }

    private fun onReference(x: Float, y: Float): Boolean {
        val dx = x - referenceX
        val dy = y - referenceY
        return referenceRadius > 0f && dx * dx + dy * dy <= referenceRadius * referenceRadius
    }

    private fun labelAt(x: Float, y: Float) = labels.indexOfFirst {
        it.visible && x in it.left..it.right && y in it.top..it.bottom
    }

    private fun hit(x: Float, y: Float, radius: Float, covered: (Float, Float) -> Boolean): List<Int> {
        if (onReference(x, y)) return emptyList()
        val label = labelAt(x, y)
        if (label >= 0) return listOf(label)
        return dots.hits(x, y, radius, selected) { cx, cy ->
            covered(cx, cy) || onReference(cx, cy) || labelAt(cx, cy) >= 0
        }
    }

    fun tap(x: Float, y: Float, radius: Float, covered: (Float, Float) -> Boolean = { _, _ -> false }): Boolean {
        if (!x.isFinite() || !y.isFinite() || covered(x, y)) return false
        val previous = picked
        val hits = hit(x, y, radius, covered)
        picked = if (hits == previous) emptyList() else hits
        return previous != picked
    }
}
