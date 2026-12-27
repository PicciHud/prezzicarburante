package com.dado.prezzicarburante.feature.map

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.util.TypedValue
import android.view.View
import androidx.core.graphics.withTranslation
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.stationBrandBackground
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdate
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import kotlin.math.roundToInt

/** MapLibre handles gestures. This sibling draws prices and resolves confirmed taps on the last frame. */
// MapPreview constructs this view in code with the current insets and callbacks.
@SuppressLint("ViewConstructor")
internal class MapPriceOverlay(
    context: Context,
    initialInsets: MapInsets,
    private val covered: (Float, Float) -> Boolean,
    private val onFailure: () -> Unit,
) :
    View(context), MapLibreMap.OnCameraMoveListener, MapLibreMap.OnCameraIdleListener, MapLibreMap.OnMapClickListener {
    private class Label(
        val amount: String, val unit: String, val width: Float, val amountCentre: Float, val style: MarkerStyle,
    )

    private val dp = resources.displayMetrics.density
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 14f, resources.displayMetrics)
    }
    private val unitPaint = Paint(textPaint).apply {
        textAlign = Paint.Align.RIGHT
        textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 11f, resources.displayMetrics)
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 2 * dp }
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        setShadowLayer(4 * dp, 0f, 2 * dp, 0x40000000)
    }
    private val pointer = Path()
    private val sidePadding = 10 * dp
    private val heightPx = textPaint.descent() - textPaint.ascent() + 14 * dp
    private val logoSize = 24 * dp
    private var selectedLogo: Drawable? = null
    private var selectedLogoBackground = Color.WHITE
    private val baseline = 7 * dp - textPaint.ascent()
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
    var insets = initialInsets
        private set
    private var appliedPadding = initialInsets
    private var paddingScheduled = false
    private val refreshPadding = Runnable {
        paddingScheduled = false
        syncPadding()
    }
    private var initialZoom = INITIAL_ZOOM_LIMIT
    private var sheetHeight = 0
    var padded = false
        private set
    private var frameReady = false
    private var onPick: ((List<Int>) -> Unit)? = null

    init {
        visibility = INVISIBLE
        isSaveEnabled = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun cameraPosition(): CameraPosition? = map?.cameraPosition

    fun attach(ready: MapLibreMap, zoom: Double?) {
        if (zoom != null) {
            appliedPadding = insets
            initialZoom = zoom
        }
        map = ready
        ready.addOnCameraMoveListener(this)
        ready.addOnCameraIdleListener(this)
        ready.addOnMapClickListener(this)
        if (zoom == null) schedulePadding()
    }

    // Keep selection, measured sheet, callbacks and original recentring zoom across a reload.
    fun detachMap() {
        removeCallbacks(refreshPadding)
        paddingScheduled = false
        val previous = map ?: return
        map = null
        frameReady = false
        invalidate()
        previous.removeOnMapClickListener(this)
        previous.removeOnCameraMoveListener(this)
        previous.removeOnCameraIdleListener(this)
    }

    fun release() {
        detachMap()
        onPick = null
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
        if (!selection.tap(tap.x, tap.y, 24 * dp, covered)) return false
        publishSelection()
        return true
    }

    fun restoreStation(items: List<MapPriceMarker>, index: Int, useSheetPadding: Boolean) {
        if (markers !== items || !selection.restore(index)) return
        publishSelection()
        padded = useSheetPadding
    }

    fun selectFromList(items: List<MapPriceMarker>, index: Int) {
        if (markers === items && selection.selectFromList(index)) publishSelection()
    }

    fun updateInsets(measured: MapInsets) {
        if (insets == measured) return
        insets = measured
        schedulePadding()
    }

    // Coalesce measurements from Compose and the native view before moving the camera.
    private fun schedulePadding() {
        frameReady = false
        invalidate()
        if (map == null || paddingScheduled) return
        paddingScheduled = true
        postOnAnimation(refreshPadding)
    }

    private fun syncPadding() {
        if (map == null || width <= 0) return
        val next = insets.paddingChange(height, if (padded) sheetHeight else 0, appliedPadding) ?: return
        appliedPadding = next
        moveCamera { CameraUpdateFactory.paddingTo(0.0, next.top.toDouble(), 0.0, next.bottom.toDouble()) }
    }

    fun stationMeasured(items: List<MapPriceMarker>, index: Int, heightPx: Int) {
        if (markers !== items || selection.selected != index || heightPx <= 0) return
        sheetHeight = heightPx
        schedulePadding()
        if (selection.takeListFocus(index, heightPx)) centreOn(items[index].point)
    }

    fun recentre(point: StationCoordinates) {
        if (selection.picked.size > 1) clearSelection()
        centreOn(point, initialZoom)
    }

    private fun centreOn(point: StationCoordinates, zoom: Double? = null) {
        padded = sheetHeight > 0
        appliedPadding = insets.copy(bottom = insets.bottom + sheetHeight)
        moveCamera {
            val target = LatLng(point.latitude, point.longitude)
            val top = appliedPadding.top.toDouble()
            val bottom = appliedPadding.bottom.toDouble()
            if (zoom == null) {
                CameraUpdateFactory.newLatLngPadding(target, 0.0, top, 0.0, bottom)
            } else {
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder()
                        .target(target)
                        .zoom(zoom)
                        .bearing(0.0)
                        .padding(0.0, top, 0.0, bottom)
                        .build(),
                )
            }
        }
    }

    private fun resetSheet() {
        sheetHeight = 0
        if (!padded) return
        padded = false
        syncPadding()
    }

    private fun moveCamera(update: () -> CameraUpdate) {
        try {
            map?.moveCamera(update())
        } catch (_: RuntimeException) {
            onFailure()
        } catch (_: LinkageError) {
            onFailure()
        }
    }

    fun chooseStation(items: List<MapPriceMarker>, index: Int) {
        if (markers === items && selection.choose(index)) publishSelection()
    }

    fun clearSelection() {
        selection.clear()
        publishSelection()
    }

    private fun publishSelection() {
        selectedLogo = markers?.selectedLogoRes(selection)?.let { resource ->
            selectedLogoBackground = stationBrandBackground(resource)
            context.getDrawable(resource)
        }?.apply {
            val scale = logoSize * 0.8f / maxOf(intrinsicWidth, intrinsicHeight)
            setBounds(0, 0, (intrinsicWidth * scale).roundToInt(), (intrinsicHeight * scale).roundToInt())
        }
        resetSheet()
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
        schedulePadding()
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
        selectedLogo = null
        resetSheet()
        layout = MarkerLayout(count)
        val styles = items.priceStyles()
        val unit = context.getString(selected.priceFormat, "").trim()
        val unitWidth = unitPaint.measureText(unit) + 3 * dp
        labels = items.mapIndexed { i, marker ->
            coordinates[2 * i] = marker.point.latitude
            coordinates[2 * i + 1] = marker.point.longitude
            val amount = marker.thousandths
            val style = styles[i]
            val text = if (amount == null) {
                context.getString(R.string.map_price_missing)
            } else {
                val price = priceFormat.amount(amount)
                if (style.isMinimum) context.getString(R.string.map_lowest_price, price) else price
            }
            val suffixWidth = if (amount == null) 0f else unitWidth
            val width = maxOf(heightPx + 12 * dp, textPaint.measureText(text) + suffixWidth + 2 * sidePadding)
            Label(text, if (amount == null) "" else unit, width, (width - suffixWidth) / 2, style)
        }
        invalidate()
    }

    private fun drawLogo(canvas: Canvas, logo: Drawable, left: Float, top: Float) {
        val x = left + 5 * dp
        val y = top + (heightPx - logoSize) / 2
        fill.color = selectedLogoBackground
        canvas.drawRoundRect(x, y, x + logoSize, y + logoSize, 6 * dp, 6 * dp, fill)
        canvas.withTranslation(
            x + (logoSize - logo.bounds.width()) / 2,
            y + (logoSize - logo.bounds.height()) / 2,
        ) {
            logo.draw(this)
        }
    }

    private fun drawBadge(
        canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, inset: Float, color: Int,
    ) {
        fill.color = color
        val radius = heightPx / 2 + inset
        canvas.drawRoundRect(left - inset, top - inset, right + inset, bottom + inset, radius, radius, fill)
    }

    private fun drawPointer(
        canvas: Canvas, x: Float, y: Float, top: Float, bottom: Float, selected: Boolean, color: Int,
    ) {
        val above = bottom < y
        val direction = if (above) 1f else -1f
        val edge = if (above) bottom else top
        val base = edge - direction * 2 * dp
        // A nearby reference can push the label further away. Keep the triangle short.
        val tip = edge + direction * (if (selected) 11 else 8) * dp
        val end = y - direction * (if (selected) 11 else 5) * dp
        fill.color = color
        if (direction * (end - tip) > 0) canvas.drawLine(x, tip, x, end, fill)
        pointer.rewind()
        pointer.moveTo(layout.pointerX - 7 * dp, base)
        pointer.lineTo(x, tip)
        pointer.lineTo(layout.pointerX + 7 * dp, base)
        pointer.close()
        canvas.drawPath(pointer, fill)
    }

    private fun drawReference(canvas: Canvas, x: Float, y: Float, kind: ReferenceKind) {
        fill.color = REFERENCE_HALO
        canvas.drawCircle(x, y, 15 * dp, fill)
        fill.color = Color.WHITE
        canvas.drawCircle(x, y, 9 * dp, fill)
        fill.color = REFERENCE_BLUE
        canvas.drawCircle(x, y, 7 * dp, fill)
        if (kind == ReferenceKind.Approximate) {
            fill.color = Color.WHITE
            canvas.drawCircle(x, y, 4 * dp, fill)
        }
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
        val minY = insets.top.toFloat()
        val maxY = h - insets.bottom - sheetHeight
        layout.reset()
        selection.beginFrame()
        // Draw dots first so that a lower-priority station never obscures a price.
        for (rank in labels.lastIndex downTo 0) {
            val i = selection.indexAt(rank)
            val x = pixels[2 * i].toFloat()
            val y = pixels[2 * i + 1].toFloat()
            if (x !in 0f..w || y !in 0f..h) continue
            selection.dot(i, x, y)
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
        for (rank in 0 until selection.drawnCount) {
            val i = selection.labelCandidate(rank)
            val x = pixels[2 * i].toFloat()
            val y = pixels[2 * i + 1].toFloat()
            val label = labels[i]
            val selected = i == selection.selected
            val anchorGap = if (selected) 22 * dp else 13 * dp
            val logo = if (selected) selectedLogo else null
            val prefix = if (logo != null) markerLogoSpace(label.width, logoSize, gap, w) else 0f
            val labelWidth = label.width + prefix
            if (!layout.place(x, y, labelWidth, heightPx, gap, w, maxY, anchorGap, minY)) continue
            val left = layout.left
            val top = layout.top
            val right = left + labelWidth
            val bottom = top + heightPx
            val border = if (selected) 4 * dp else dp
            selection.label(i, left - border, top - border, right + border, bottom + border)
            val radius = heightPx / 2 + border
            canvas.drawRoundRect(left - border, top - border, right + border, bottom + border, radius, radius, shadow)
            drawPointer(canvas, x, y, top, bottom, selected, label.style.background)
            if (selected) {
                drawBadge(canvas, left, top, right, bottom, border, SELECTION_COLOR)
                drawBadge(canvas, left, top, right, bottom, 2 * dp, Color.WHITE)
            }
            drawBadge(canvas, left, top, right, bottom, 0f, label.style.background)
            if (logo != null && prefix > 0f) drawLogo(canvas, logo, left, top)
            textPaint.color = label.style.foreground
            canvas.drawText(label.amount, left + prefix + label.amountCentre, top + baseline, textPaint)
            if (label.unit.isNotEmpty()) {
                unitPaint.color = label.style.foreground
                canvas.drawText(label.unit, right - sidePadding, top + baseline, unitPaint)
            }
        }
        if (visible && anchor != null) drawReference(canvas, refX, refY, anchor.kind)
        frameReady = true
    }
}

internal val SELECTION_COLOR = 0xFF14213D.toInt()
internal val REFERENCE_HALO = 0x370062EB
internal val REFERENCE_BLUE = 0xFF0057CD.toInt()
