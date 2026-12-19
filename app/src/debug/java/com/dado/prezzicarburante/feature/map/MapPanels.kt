package com.dado.prezzicarburante.feature.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.toSize

/** Resolve the current panel positions only on confirmed taps, including sheet translation. */
internal class MapPanels {
    var map: LayoutCoordinates? = null
    val surfaces = mutableMapOf<Any, (LayoutCoordinates, Offset) -> Boolean>()

    fun covers(x: Float, y: Float): Boolean {
        val source = map ?: return true
        if (!source.isAttached) return true
        val point = Offset(x, y)
        return surfaces.values.any { it(source, point) }
    }
}

@Composable
internal fun Modifier.mapPanel(panels: MapPanels, shape: Shape): Modifier {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val key = remember(panels) { Any() }
    DisposableEffect(panels, key) {
        onDispose { panels.surfaces.remove(key) }
    }
    return onGloballyPositioned { panel ->
        val outline = shape.createOutline(panel.size.toSize(), direction, density)
        panels.surfaces[key] = { source, point ->
            if (!panel.isAttached) false else {
                val local = panel.localPositionOf(source, point)
                when (outline) {
                    is Outline.Rounded -> outline.roundRect.contains(local)
                    is Outline.Rectangle -> outline.rect.contains(local)
                    is Outline.Generic -> outline.bounds.contains(local)
                }
            }
        }
    }
}
