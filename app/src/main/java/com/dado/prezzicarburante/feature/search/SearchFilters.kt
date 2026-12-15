package com.dado.prezzicarburante.feature.search

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import java.time.Instant

internal val searchControlShape = RoundedCornerShape(28.dp)
internal val searchControlHeight = 56.dp

@Composable
internal fun SearchHeader() {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Image(painterResource(R.drawable.ic_search_brand), contentDescription = null, modifier = Modifier.size(48.dp))
        Text(
            stringResource(R.string.app_name), Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
internal fun searchControlColor(): Color = with(MaterialTheme.colorScheme) {
    onSurface.copy(alpha = 0.06f).compositeOver(surface)
}

@Composable
internal fun SearchPair(
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Reserve room for the longest filter label and both icons at the current text scale.
        if (maxWidth < 328.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                first(Modifier.fillMaxWidth())
                second(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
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
                R.string.search_fuel, R.drawable.ic_search_fuel, fuel, SearchFuel.entries,
                { stringResource(it.label) }, onFuelChange, modifier,
            )
        },
        second = { modifier ->
            FilterPicker(
                R.string.search_mode, R.drawable.ic_search_service, mode, ServiceMode.entries,
                { stringResource(if (it == ServiceMode.Both) R.string.search_mode_both else it.label) },
                onModeChange, modifier,
            )
        },
    )
}

@Composable
internal fun SearchControl(
    text: String,
    icon: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    dropdownDescription: String? = null,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.semantics { role = Role.Button },
        onClick = onClick,
        enabled = enabled,
        shape = searchControlShape,
        color = searchControlColor(),
        contentColor = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.38f),
        shadowElevation = 1.dp,
    ) {
        SearchControlRow(icon, enabled, dropdown = dropdownDescription != null) {
            val label = if (dropdownDescription == null) Modifier
                else Modifier.clearAndSetSemantics { contentDescription = dropdownDescription }
            Text(text, label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun SearchControlRow(
    icon: Int,
    enabled: Boolean,
    dropdown: Boolean = false,
    content: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = searchControlHeight)
            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp),
            tint = if (enabled) MaterialTheme.colorScheme.primary else LocalContentColor.current,
        )
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { content() }
        if (dropdown) {
            Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun <T> FilterPicker(
    title: Int,
    icon: Int,
    selected: T,
    options: List<T>,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    showTitle: Boolean = false,
) {
    var expanded by remember { mutableStateOf(false) }
    val value = label(selected)
    val description = stringResource(title, value)
    Box(modifier) {
        SearchControl(if (showTitle) description else value, icon, dropdownDescription = description) {
            expanded = true
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                val isSelected = option == selected
                DropdownMenuItem(
                    modifier = Modifier.semantics { this.selected = isSelected },
                    text = { Text(label(option)) },
                    leadingIcon = { RadioButton(selected = isSelected, onClick = null) },
                    onClick = {
                        expanded = false
                        onSelect(option)
                    },
                )
            }
        }
    }
}

@Composable
internal fun SearchButton(label: Int, enabled: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = searchControlHeight), enabled = enabled) {
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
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
