package com.dado.prezzicarburante.feature.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.feature.search.StationBrandLogo

// Fixed examples from the offline price fixtures, independent of the user's search.
private const val LOW = 1839L
private const val MIDDLE = 1879L
private const val HIGH = 1919L

@Composable
internal fun MapGuide() {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GuideRow(R.string.map_guide_lowest) { GuideMarker(LOW) }
        GuideRow(R.string.map_guide_scale) { GuideDots() }
        GuideRow(R.string.price_missing) { GuideMarker(null) }
        GuideRow(R.string.map_guide_selected) { GuideMarker(MIDDLE, selected = true) }
        Text(
            stringResource(R.string.map_guide_both, stringResource(R.string.search_mode_both)),
            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant,
        )
        GuideSection(R.string.nearby_action)
        GuideRow(R.string.map_guide_precise) { GuideReference(ReferenceKind.Search) }
        GuideRow(R.string.map_guide_approximate) { GuideReference(ReferenceKind.Approximate) }
        GuideSection(R.string.map_guide_actions)
        GuideRow(R.string.map_guide_tap) { GuideDots(nearby = true) }
        GuideRow(R.string.map_guide_recentre) {
            Surface(shape = CircleShape, color = colors.surface, contentColor = colors.primary, shadowElevation = 4.dp) {
                Icon(painterResource(R.drawable.ic_map_recentre), null, Modifier.size(48.dp).padding(12.dp))
            }
        }
        GuideRow(R.string.map_guide_details) {
            Surface(shape = CircleShape, color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer) {
                Text(
                    stringResource(R.string.map_station_details), Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
        GuideRow(R.string.map_guide_station) {
            Surface(shape = CircleShape, color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(R.drawable.ic_map), contentDescription = null)
                    Text(stringResource(R.string.nav_map), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        GuideRow(R.string.map_guide_directions) {
            Surface(shape = CircleShape, color = colors.primary, contentColor = colors.onPrimary) {
                Row(
                    Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.detail_directions), Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Icon(painterResource(R.drawable.ic_directions), null, Modifier.size(18.dp))
                }
            }
        }
        GuideRow(R.string.map_guide_close) {
            Surface(shape = CircleShape, color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer) {
                Icon(painterResource(R.drawable.ic_settings_close), null, Modifier.size(40.dp).padding(8.dp))
            }
        }
    }
}

@Composable
private fun GuideSection(label: Int) {
    HorizontalDivider(Modifier.padding(vertical = 4.dp))
    Text(
        stringResource(label), Modifier.semantics { heading() },
        style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun GuideRow(description: Int, symbol: @Composable () -> Unit) {
    // At large font sizes give both the sample and its explanation the full width.
    BoxWithConstraints(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }) {
        val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        val text = stringResource(description)
        val style = MaterialTheme.typography.bodyMedium
        if (maxWidth < 276.dp * scale) {
            Column(
                Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                symbol()
                Text(text, Modifier.fillMaxWidth(), style = style)
            }
        } else {
            Row(
                Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.width(124.dp * scale), contentAlignment = Alignment.Center) { symbol() }
                Text(text, Modifier.weight(1f), style = style)
            }
        }
    }
}

@Composable
private fun GuideReference(kind: ReferenceKind) {
    Canvas(Modifier.size(36.dp)) {
        drawCircle(Color(REFERENCE_HALO), 15.dp.toPx())
        drawCircle(Color.White, 9.dp.toPx())
        drawCircle(Color(REFERENCE_BLUE), 7.dp.toPx())
        if (kind == ReferenceKind.Approximate) drawCircle(Color.White, 4.dp.toPx())
    }
}

@Composable
private fun GuideDots(nearby: Boolean = false) {
    Canvas(Modifier.size(72.dp, 36.dp)) {
        listOf(LOW + 1, MIDDLE, HIGH).forEachIndexed { index, price ->
            val style = markerStyle(price, LOW, HIGH)
            val x = center.x + (index - 1) * (if (nearby) 12.dp else 24.dp).toPx()
            val y = if (nearby) center.y + (if (index == 1) 5.dp else (-5).dp).toPx() else center.y
            drawCircle(Color(style.foreground), 6.dp.toPx(), Offset(x, y))
            drawCircle(Color(style.background), 4.5.dp.toPx(), Offset(x, y))
        }
    }
}

@Composable
private fun GuideMarker(price: Long?, selected: Boolean = false) {
    val style = markerStyle(price, LOW, HIGH)
    val fill = Color(style.background)
    val ink = Color(style.foreground)
    val label = if (price == null) {
        stringResource(R.string.map_price_missing)
    } else {
        val amount = remember(price) { MarkerPriceFormat().amount(price) }
        val value = if (style.isMinimum) stringResource(R.string.map_lowest_price, amount) else amount
        stringResource(R.string.price_per_litre, value)
    }
    val unitSize = MaterialTheme.typography.labelSmall.fontSize
    val outline = if (selected) {
        Modifier.background(Color(SELECTION_COLOR), CircleShape).padding(2.dp)
            .background(Color.White, CircleShape).padding(2.dp)
    } else Modifier
    Column(
        Modifier.clearAndSetSemantics { }.widthIn(min = 44.dp).padding(bottom = 24.dp).drawBehind {
            val dot = Offset(center.x, size.height + 11.dp.toPx())
            val base = size.height - 2.dp.toPx()
            drawPath(
                Path().apply {
                    moveTo(center.x - 7.dp.toPx(), base)
                    lineTo(center.x, dot.y)
                    lineTo(center.x + 7.dp.toPx(), base)
                    close()
                },
                fill,
            )
            if (selected) {
                drawCircle(Color.White, 11.dp.toPx(), dot)
                drawCircle(Color(SELECTION_COLOR), 9.dp.toPx(), dot)
            }
            val radius = if (style.isMinimum) 4.5.dp else 3.5.dp
            drawCircle(ink, (radius + 1.5.dp).toPx(), dot)
            drawCircle(fill, radius.toPx(), dot)
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            outline.background(fill, CircleShape).widthIn(min = 44.dp).heightIn(min = 32.dp)
                .padding(horizontal = if (selected) 6.dp else 10.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected) StationBrandLogo(stringResource(R.string.logo_credits_ip), 24.dp)
            Text(
                buildAnnotatedString {
                    append(label)
                    if (price != null) {
                        addStyle(SpanStyle(fontSize = unitSize), label.indexOfLast(Char::isDigit) + 1, label.length)
                    }
                },
                color = ink, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
            )
        }
    }
}
