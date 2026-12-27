package com.dado.prezzicarburante.feature.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.ui.PickerSheet

@Composable
internal fun FillUpDialog(
    initial: Int?,
    temporary: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
    onRemove: (() -> Unit)?,
) {
    var input by rememberSaveable { mutableStateOf(initial?.let(::litresText).orEmpty()) }
    val amount = parseFillUpTenths(input)
    PickerSheet(
        title = if (temporary) R.string.fill_up_simulate else R.string.fill_up_title,
        onDismiss = onDismiss,
    ) {
        Text(stringResource(if (temporary) R.string.fill_up_temporary else R.string.fill_up_help))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(stringResource(R.string.fill_up_litres)) },
            supportingText = { Text(stringResource(R.string.fill_up_range)) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            isError = input.isNotEmpty() && amount == null,
        )
        FlowRow(
            Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
            if (onRemove != null) {
                TextButton(onClick = onRemove) {
                    Text(stringResource(if (temporary) R.string.fill_up_reset else R.string.fill_up_remove))
                }
            }
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.fill_up_cancel)) }
            Button(enabled = amount != null, onClick = { amount?.let(onConfirm) }) {
                Text(stringResource(if (temporary) R.string.fill_up_apply else R.string.fill_up_save))
            }
        }
    }
}
