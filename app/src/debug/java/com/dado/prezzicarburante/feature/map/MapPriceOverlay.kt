package com.dado.prezzicarburante.feature.map

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.TypedValue
import android.view.View
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.feature.search.SearchFuel
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

/** MapLibre handles gestures. This sibling draws prices and resolves confirmed taps on the last frame. */
internal class MapPriceOverlay(context: Context, private val onFailure: () -> Unit) :
    View(context), MapLibreMap.OnCameraMoveListener, MapLibreMap.OnCameraIdleListener, MapLibreMap.OnMapClickListener {
    private class Label(val text: String, val width: Float, val style: MarkerStyle) {
        var count = 0
        var combined = ""
        var combinedWidth = 0f
    }

    private val dp = resources.displayMetrics.density
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 13f, resources.displayMetrics)
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 2 * dp }
    private val heightPx = textPaint.descent() - textPaint.ascent() + 8 * dp
    private val baseline = 4 * dp - textPaint.ascent()
    private val priceFormat = MarkerPriceFormat()
    private var map: MapLibreMap? = null
    private var markers: List<MapPriceMarker>? = null
    private var fuel: SearchFuel? = null
    private var reference: MapReference? = null
    private var labels = emptyList<Label>()
    private var coordinates = DoubleArray(0)
    private var pixels = DoubleArray(0)
    private var layout = MarkerLayout(0)
    private var selection = MarkerSelection(0)
    private var clusters = MarkerClusters(0)
    private var numbers = emptyArray<String>()
    private var minimumNumbers = emptyArray<String?>()
    private var frameReady = false
    private var onPick: ((List<Int>) -> Unit)? = null

    init {
        visibility = INVISIBLE
        isSaveEnabled = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun attach(ready: MapLibreMap) {
        map = ready
        ready.addOnCameraMoveListener(this)
        ready.addOnCameraIdleListener(this)
        ready.addOnMapClickListener(this)
    }

    fun release() {
        onPick = null
        val previous = map ?: return
        map = null
        frameReady = false
        previous.removeOnMapClickListener(this)
        previous.removeOnCameraMoveListener(this)
        previous.removeOnCameraIdleListener(this)
    }

    override fun onMapClick(point: LatLng): Boolean {
        val ready = map ?: return false
        if (!frameReady || !isShown) return false
        val tap = try {
            ready.projection.toScreenLocation(point)
        } catch (_: RuntimeException) {
            return false
        } catch (_: LinkageError) {
            return false
        }
        if (!selection.tap(tap.x, tap.y, 24 * dp, clusters)) return false
        publishSelection()
        return true
    }

    fun chooseStation(items: List<MapPriceMarker>, index: Int) {
        if (markers === items && selection.choose(index)) publishSelection()
    }

    fun clearSelection() {
        selection.clear()
        publishSelection()
    }

    private fun publishSelection() {
        frameReady = false
        onPick?.invoke(selection.picked)
        invalidate()
    }

    override fun onCameraMove() {
        frameReady = false
        if (selection.picked.size > 1) clearSelection()
        postInvalidateOnAnimation()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        frameReady = false
        if (selection.picked.size > 1) clearSelection()
    }

    override fun onCameraIdle() = postInvalidateOnAnimation()

    fun submit(
        items: List<MapPriceMarker>,
        selected: SearchFuel,
        anchor: MapReference?,
        onPick: (List<Int>) -> Unit,
    ) {
        this.onPick = onPick
        if (markers === items && fuel == selected && reference == anchor) return
        reference = anchor
        markers = items
        fuel = selected
        val count = items.size + if (anchor == null) 0 else 1
        coordinates = DoubleArray(count * 2)
        if (anchor != null) {
            coordinates[2 * items.size] = anchor.point.latitude
            coordinates[2 * items.size + 1] = anchor.point.longitude
        }
        pixels = DoubleArray(coordinates.size)
        frameReady = false
        selection = MarkerSelection(items.size)
        clusters = MarkerClusters(items.size)
        numbers = Array(items.size + 1) { it.toString() }
        minimumNumbers = arrayOfNulls(items.size + 1)
        layout = MarkerLayout(count)
        val styles = items.priceStyles()
        labels = items.mapIndexed { i, marker ->
            coordinates[2 * i] = marker.point.latitude
            coordinates[2 * i + 1] = marker.point.longitude
            val amount = marker.thousandths
            val style = styles[i]
            val text = if (amount == null) {
                context.getString(R.string.map_price_missing)
            } else {
                val price = context.getString(selected.priceFormat, priceFormat.amount(amount))
                if (style.isMinimum) context.getString(R.string.map_lowest_price, price) else price
            }
            Label(text, textPaint.measureText(text) + 14 * dp, style)
        }
        invalidate()
    }

    private fun drawBadge(
        canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, inset: Float, color: Int,
    ) {
        fill.color = color
        val radius = 8 * dp + inset
        canvas.drawRoundRect(left - inset, top - inset, right + inset, bottom + inset, radius, radius, fill)
    }

    private fun drawReference(canvas: Canvas, x: Float, y: Float, kind: ReferenceKind) {
        fill.color = Color.argb(55, 0, 98, 235)
        canvas.drawCircle(x, y, 15 * dp, fill)
        fill.color = Color.WHITE
        canvas.drawCircle(x, y, 9 * dp, fill)
        fill.color = Color.rgb(0, 87, 205)
        canvas.drawCircle(x, y, 7 * dp, fill)
        if (kind == ReferenceKind.Approximate) {
            fill.color = Color.WHITE
            canvas.drawCircle(x, y, 4 * dp, fill)
        }
    }

    private fun drawCluster(canvas: Canvas, x: Float, y: Float, index: Int, size: Int) {
        val style = labels[index].style
        val number = if (style.isMinimum) {
            minimumNumbers[size] ?: context.getString(R.string.map_lowest_price, numbers[size]).also {
                minimumNumbers[size] = it
            }
        } else numbers[size]
        fill.color = if (index == selection.highlighted) SELECTION_COLOR else style.foreground
        canvas.drawCircle(x, y, (if (index == selection.highlighted) 18 else 15) * dp, fill)
        fill.color = style.background
        canvas.drawCircle(x, y, 13 * dp, fill)
        textPaint.color = style.foreground
        val scale = minOf(1f, 22 * dp / textPaint.measureText(number), 19 * dp / (heightPx - 8 * dp))
        canvas.save()
        canvas.scale(scale, scale, x, y)
        canvas.drawText(number, x, y + baseline - heightPx / 2, textPaint)
        canvas.restore()
    }

    override fun onDraw(canvas: Canvas) {
        frameReady = false
        val ready = map ?: return
        if (labels.isEmpty()) return
        try {
            ready.projection.toScreenLocations(coordinates, pixels)
        } catch (_: RuntimeException) {
            return onFailure()
        } catch (_: LinkageError) {
            return onFailure()
        }
        val w = width.toFloat()
        val h = height.toFloat()
        val gap = 6 * dp
        layout.reset()
        selection.beginFrame()
        // Preserve the tapped membership even when the previous individual card was open.
        if (selection.picked.size < 2) clusters.project(pixels, w, h, dp, selection.selected)
        // Draw dots first so that a lower-priority station never obscures a price.
        for (rank in labels.lastIndex downTo 0) {
            val i = selection.indexAt(rank)
            val x = pixels[2 * i].toFloat()
            val y = pixels[2 * i + 1].toFloat()
            val size = clusters.count(i)
            if (size == 0) continue
            selection.dot(i, x, y)
            if (size > 1) {
                layout.reserveCluster(x, y, 15 * dp)
                drawCluster(canvas, x, y, i, size)
                continue
            }
            if (i == selection.selected) {
                fill.color = Color.WHITE
                canvas.drawCircle(x, y, 11 * dp, fill)
                fill.color = SELECTION_COLOR
                canvas.drawCircle(x, y, 9 * dp, fill)
            }
            val style = labels[i].style
            val radius = if (style.isMinimum) 4.5f * dp else 3.5f * dp
            fill.color = style.foreground
            canvas.drawCircle(x, y, radius + 1.5f * dp, fill)
            fill.color = style.background
            canvas.drawCircle(x, y, radius, fill)
        }
        val anchor = reference
        val refX = if (anchor == null) Float.NaN else pixels[2 * labels.size].toFloat()
        val refY = if (anchor == null) Float.NaN else pixels[2 * labels.size + 1].toFloat()
        val visible = refX in 0f..w && refY in 0f..h
        if (visible) {
            layout.reservePoint(refX, refY, 15 * dp)
            selection.reference(refX, refY, 15 * dp)
        }
        for (rank in labels.indices) {
            val i = selection.indexAt(rank)
            val x = pixels[2 * i].toFloat()
            val y = pixels[2 * i + 1].toFloat()
            val size = clusters.count(i)
            if (size == 0) continue
            val label = labels[i]
            val selected = i == selection.highlighted
            val anchorGap = if (size > 1 || selected) 22 * dp else gap
            // Repeat the count on the price if the blue halo or a screen edge can hide it.
            val combined = size > 1 && (minOf(minOf(x, w - x), minOf(y, h - y)) < 15 * dp ||
                (visible && (x - refX) * (x - refX) + (y - refY) * (y - refY) < 900 * dp * dp))
            if (combined && label.count != size) {
                label.count = size
                label.combined = context.getString(R.string.map_group_price, size, label.text)
                label.combinedWidth = textPaint.measureText(label.combined) + 14 * dp
            }
            val labelWidth = if (combined) label.combinedWidth else label.width
            if (!layout.place(x, y, labelWidth, heightPx, gap, w, h, anchorGap)) continue
            val left = layout.left
            val top = layout.top
            val right = left + labelWidth
            val bottom = top + heightPx
            val edge = x.coerceIn(left + gap, right - gap)
            fill.color = label.style.background
            val endY = if (y < top) top else bottom
            if (size > 1) {
                val offset = if (selected) 18 * dp else 15 * dp
                val fraction = offset / kotlin.math.hypot(edge - x, endY - y)
                canvas.drawLine(x + (edge - x) * fraction, y + (endY - y) * fraction, edge, endY, fill)
            } else {
                canvas.drawLine(x, y, edge, endY, fill)
            }
            val border = if (selected) 4 * dp else dp
            selection.label(i, left - border, top - border, right + border, bottom + border)
            if (selected) {
                drawBadge(canvas, left, top, right, bottom, border, SELECTION_COLOR)
                drawBadge(canvas, left, top, right, bottom, 2 * dp, Color.WHITE)
            }
            drawBadge(canvas, left, top, right, bottom, dp, label.style.foreground)
            drawBadge(canvas, left, top, right, bottom, 0f, label.style.background)
            textPaint.color = label.style.foreground
            val text = if (combined) label.combined else label.text
            canvas.drawText(text, left + labelWidth / 2, top + baseline, textPaint)
        }
        if (visible && anchor != null) drawReference(canvas, refX, refY, anchor.kind)
        frameReady = true
    }
}

private val SELECTION_COLOR = 0xFF14213D.toInt()
