package com.dado.prezzicarburante.feature.search

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.ui.SelectionSheet
import java.time.Instant

internal val searchControlHeight = 56.dp

internal object SearchFormArrangement : Arrangement.Vertical {
    private val rows = Arrangement.spacedBy(12.dp)
    override val spacing = rows.spacing

    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        with(rows) { arrange(totalSize, sizes, outPositions) }
        if (sizes.size < 2) return

        // LazyColumn only arranges spare space after measuring the form and its padding.
        // Keep the header in place, use up to 40 dp, then split larger gaps up to 64 dp.
        val spare = (totalSize - outPositions.last() - sizes.last()).coerceAtLeast(0)
        val offset = maxOf(minOf(spare, 40.dp.roundToPx()), spare / 2).coerceAtMost(64.dp.roundToPx())
        for (index in 1 until sizes.size) outPositions[index] += offset
    }
}

@Composable
internal fun SearchHeader() {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Image(painterResource(R.drawable.ic_search_brand), contentDescription = null, modifier = Modifier.size(42.dp))
        Text(
            stringResource(R.string.app_name), Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleLarge.copy(lineBreak = LineBreak.Heading),
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
internal fun SearchResultsHeader(
    title: String,
    area: String,
    stationCount: Int,
    fuel: SearchFuel,
    mode: ServiceMode,
    onEdit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val count = pluralStringResource(R.plurals.search_station_count, stationCount, stationCount)
    val editAction = stringResource(R.string.search_edit_action)
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.search_result_context, area, count),
            style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant,
        )
        Text(
            title, Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineLarge.copy(lineBreak = LineBreak.Heading),
        )
        Surface(
            onClick = onEdit,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).semantics {
                role = Role.Button
                onClick(label = editAction, action = null)
            },
            shape = MaterialTheme.shapes.large,
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurface,
        ) {
            FlowRow(
                Modifier.fillMaxWidth().heightIn(min = searchControlHeight)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.search_summary, stringResource(fuel.label), serviceLabel(mode)),
                    style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center,
                )
                Text(stringResource(R.string.search_edit), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun serviceLabel(mode: ServiceMode): String =
    stringResource(if (mode == ServiceMode.Both) R.string.search_mode_both else mode.label)

@Composable
internal fun SearchModeSelector(
    nearby: Boolean,
    onSwitch: () -> Unit,
    nearbyEnabled: Boolean = true,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            stringResource(R.string.search_where), Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineLarge.copy(lineBreak = LineBreak.Heading),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchModeTile(
                R.string.search_by_town, R.drawable.ic_search_town, selected = !nearby,
                shape = MaterialTheme.shapes.extraLarge.copy(bottomEnd = CornerSize(8.dp)),
                modifier = Modifier.weight(1f), onSwitch = onSwitch,
            )
            SearchModeTile(
                R.string.nearby_action, R.drawable.ic_search_target, selected = nearby,
                shape = MaterialTheme.shapes.extraLarge.copy(bottomStart = CornerSize(8.dp)),
                modifier = Modifier.weight(1f), enabled = nearbyEnabled, onSwitch = onSwitch,
            )
        }
    }
}

@Composable
private fun SearchModeTile(
    title: Int,
    icon: Int,
    selected: Boolean,
    shape: Shape,
    modifier: Modifier,
    enabled: Boolean = true,
    onSwitch: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxHeight(),
        shape = shape,
        color = if (selected) colors.primary else colors.surfaceContainerHigh,
        contentColor = when {
            selected -> colors.onPrimary
            enabled -> colors.onSurface
            else -> colors.onSurface.copy(alpha = 0.38f)
        },
    ) {
        Column(
            Modifier.fillMaxWidth().selectable(
                selected = selected, enabled = enabled, role = Role.RadioButton,
                onClick = { if (!selected) onSwitch() },
            ).heightIn(min = 104.dp).padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(32.dp))
                if (selected) {
                    Icon(painterResource(R.drawable.ic_settings_check), contentDescription = null)
                }
            }
            Text(stringResource(title), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun SearchPair(
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Leave 94 dp for each value after padding, gaps, leading icon and arrow at normal text scale.
        if (maxWidth < 328.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                first(Modifier.fillMaxWidth())
                second(Modifier.fillMaxWidth())
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                first(Modifier.weight(1f))
                second(Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun SearchFilters(
    fuel: SearchFuel,
    mode: ServiceMode,
    onFuelChange: (SearchFuel) -> Unit,
    onModeChange: (ServiceMode) -> Unit,
) {
    SearchPair(
        first = { modifier ->
            FilterPicker(
                R.string.search_fuel_label, R.string.search_fuel, fuel, SearchFuel.entries,
                { stringResource(it.label) }, onFuelChange, modifier, showCaption = true,
                icon = R.drawable.ic_search_fuel,
            )
        },
        second = { modifier ->
            FilterPicker(
                R.string.settings_mode, R.string.search_mode, mode, ServiceMode.entries,
                { serviceLabel(it) },
                onModeChange, modifier, showCaption = true,
                icon = R.drawable.ic_search_service,
            )
        },
    )
}

@Composable
internal fun <T> FilterPicker(
    title: Int,
    descriptionFormat: Int,
    selected: T,
    options: List<T>,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    showCaption: Boolean = false,
    showTitle: Boolean = false,
    icon: Int? = null,
) {
    var expanded by rememberSaveable(title) { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val value = label(selected)
    val description = stringResource(descriptionFormat, value)
    val colors = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (showCaption) {
            // The button already announces the field name and the current value together.
            Text(
                stringResource(title), Modifier.clearAndSetSemantics { },
                style = MaterialTheme.typography.labelLarge, color = colors.onSurface,
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth().semantics { role = Role.Button },
            onClick = {
                focus.clearFocus()
                expanded = true
            },
            shape = MaterialTheme.shapes.large,
            color = colors.surfaceContainerHigh,
            contentColor = colors.onSurface,
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = searchControlHeight)
                    .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) {
                    Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Text(
                    if (showTitle) description else value,
                    Modifier.weight(1f).clearAndSetSemantics { contentDescription = description },
                    style = MaterialTheme.typography.titleSmall,
                )
                Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
    if (expanded) {
        SelectionSheet(
            title, selected, options, label,
            onDismiss = { expanded = false },
            onSelect = { option ->
                expanded = false
                onSelect(option)
            },
        )
    }
}

@Composable
internal fun SearchButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = searchControlHeight), enabled = enabled) {
        Text(label, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun LastSearchTime(savedAt: Instant) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(R.drawable.ic_station_clock), contentDescription = null,
            modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            stringResource(R.string.search_saved_at, italianDateTimeFormat.format(savedAt)),
            style = MaterialTheme.typography.bodySmall.copy(lineBreak = LineBreak.Heading),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
