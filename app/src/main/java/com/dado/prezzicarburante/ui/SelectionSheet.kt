package com.dado.prezzicarburante.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R

@Composable
internal fun <T> SelectionSheet(
    title: Int,
    selected: T,
    options: List<T>,
    label: @Composable (T) -> String,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
    beforeOptions: (@Composable () -> Unit)? = null,
) {
    PickerSheet(title, onDismiss) {
        val colors = MaterialTheme.colorScheme
        beforeOptions?.invoke()
        Column(
            Modifier.fillMaxWidth().selectableGroup().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEachIndexed { index, option ->
                val active = option == selected
                val top = if (index == 0) 20.dp else 6.dp
                val bottom = if (index == options.lastIndex) 20.dp else 6.dp
                Surface(
                    shape = RoundedCornerShape(top, top, bottom, bottom),
                    color = if (active) colors.primaryContainer else colors.surfaceContainerHigh,
                    contentColor = if (active) colors.onPrimaryContainer else colors.onSurface,
                ) {
                    Row(
                        Modifier.fillMaxWidth().selectable(
                            selected = active, role = Role.RadioButton, onClick = { onSelect(option) },
                        ).heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(label(option), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        if (active) {
                            Spacer(Modifier.width(8.dp))
                            Icon(painterResource(R.drawable.ic_settings_check), contentDescription = null)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PickerSheet(title: Int, onDismiss: () -> Unit, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
        contentColor = colors.onSurface,
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(title), Modifier.weight(1f).semantics { heading() },
                    style = MaterialTheme.typography.titleLarge,
                )
                FilledTonalIconButton(onClick = onDismiss) {
                    Icon(
                        painterResource(R.drawable.ic_settings_close),
                        contentDescription = stringResource(R.string.settings_close_picker),
                    )
                }
            }
            content()
        }
    }
}
