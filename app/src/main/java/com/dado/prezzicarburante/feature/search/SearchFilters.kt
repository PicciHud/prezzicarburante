package com.dado.prezzicarburante.feature.search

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
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R

internal val searchControlShape = RoundedCornerShape(28.dp)

@Composable
internal fun searchControlColor(): Color = with(MaterialTheme.colorScheme) {
    onSurface.copy(alpha = 0.06f).compositeOver(surface)
}

@Composable
internal fun SearchPair(
    firstFraction: Float,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Reserve room for the longest filter label and both icons at the current text scale.
        if (maxWidth < 312.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)) {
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
                first(Modifier.weight(firstFraction))
                second(Modifier.weight(1f - firstFraction))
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
        firstFraction = 0.46f,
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
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp),
                tint = if (enabled) colors.primary else LocalContentColor.current,
            )
            if (dropdownDescription == null) {
                Text(text, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.labelLarge)
            } else {
                Text(
                    text, Modifier.weight(1f).clearAndSetSemantics { contentDescription = dropdownDescription },
                    style = MaterialTheme.typography.labelLarge,
                )
                Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null, modifier = Modifier.size(20.dp))
            }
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
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = enabled) {
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
    }
}
