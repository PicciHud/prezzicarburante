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
import org.maplibre.android.maps.MapLibreMap

/** A non-interactive sibling of the MapView. All text is drawn with Android's local font. */
internal class MapPriceOverlay(context: Context, private val onFailure: () -> Unit) :
    View(context), MapLibreMap.OnCameraMoveListener, MapLibreMap.OnCameraIdleListener {
    private class Label(val text: String, val width: Float, val color: Int)

    private val dp = resources.displayMetrics.density
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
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

    init {
        visibility = INVISIBLE
        isSaveEnabled = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun attach(ready: MapLibreMap) {
        map = ready
        ready.addOnCameraMoveListener(this)
        ready.addOnCameraIdleListener(this)
    }

    fun release() {
        val previous = map ?: return
        map = null
        previous.removeOnCameraMoveListener(this)
        previous.removeOnCameraIdleListener(this)
    }

    override fun onCameraMove() = postInvalidateOnAnimation()
    override fun onCameraIdle() = postInvalidateOnAnimation()

    fun submit(items: List<MapPriceMarker>, selected: SearchFuel, anchor: MapReference?) {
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
        layout = MarkerLayout(count)
        labels = items.mapIndexed { i, marker ->
            coordinates[2 * i] = marker.point.latitude
            coordinates[2 * i + 1] = marker.point.longitude
            val amount = marker.thousandths
            val text = if (amount == null) {
                context.getString(R.string.map_price_missing)
            } else {
                context.getString(selected.priceFormat, priceFormat.amount(amount))
            }
            val color = if (amount == null) Color.rgb(69, 76, 82) else Color.rgb(0, 87, 58)
            Label(text, textPaint.measureText(text) + 14 * dp, color)
        }
        invalidate()
    }

    private fun drawReference(canvas: Canvas, x: Float, y: Float, kind: ReferenceKind) {
        if (kind == ReferenceKind.Municipality) {
            canvas.save()
            canvas.rotate(45f, x, y)
            fill.color = Color.WHITE
            canvas.drawRect(x - 9 * dp, y - 9 * dp, x + 9 * dp, y + 9 * dp, fill)
            fill.color = Color.rgb(104, 49, 157)
            canvas.drawRect(x - 7 * dp, y - 7 * dp, x + 7 * dp, y + 7 * dp, fill)
            canvas.restore()
            fill.color = Color.WHITE
            canvas.drawCircle(x, y, 2.5f * dp, fill)
        } else {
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
    }

    override fun onDraw(canvas: Canvas) {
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
        // Draw dots first so that a lower-priority station never obscures a price.
        for (i in labels.lastIndex downTo 0) {
            val x = pixels[2 * i].toFloat()
            val y = pixels[2 * i + 1].toFloat()
            if (x !in 0f..w || y !in 0f..h) continue
            fill.color = Color.WHITE
            canvas.drawCircle(x, y, 5 * dp, fill)
            fill.color = labels[i].color
            canvas.drawCircle(x, y, 3.5f * dp, fill)
        }
        val anchor = reference
        val refX = if (anchor == null) Float.NaN else pixels[2 * labels.size].toFloat()
        val refY = if (anchor == null) Float.NaN else pixels[2 * labels.size + 1].toFloat()
        val visible = refX in 0f..w && refY in 0f..h
        if (visible) layout.reservePoint(refX, refY, 15 * dp)
        for (i in labels.indices) {
            val x = pixels[2 * i].toFloat()
            val y = pixels[2 * i + 1].toFloat()
            val label = labels[i]
            if (!layout.place(x, y, label.width, heightPx, gap, w, h)) continue
            val left = layout.left
            val top = layout.top
            val right = left + label.width
            val bottom = top + heightPx
            val edge = x.coerceIn(left + gap, right - gap)
            fill.color = label.color
            canvas.drawLine(x, y, edge, if (y < top) top else bottom, fill)
            fill.color = Color.WHITE
            canvas.drawRoundRect(left - dp, top - dp, right + dp, bottom + dp, 9 * dp, 9 * dp, fill)
            fill.color = label.color
            canvas.drawRoundRect(left, top, right, bottom, 8 * dp, 8 * dp, fill)
            canvas.drawText(label.text, left + label.width / 2, top + baseline, textPaint)
        }
        if (visible && anchor != null) drawReference(canvas, refX, refY, anchor.kind)
    }
}
