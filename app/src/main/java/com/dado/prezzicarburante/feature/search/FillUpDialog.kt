package com.dado.prezzicarburante.feature.search

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.dado.prezzicarburante.R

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
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (temporary) R.string.fill_up_simulate else R.string.fill_up_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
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
                if (onRemove != null) {
                    TextButton(onClick = onRemove) {
                        Text(stringResource(if (temporary) R.string.fill_up_reset else R.string.fill_up_remove))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = amount != null, onClick = { amount?.let(onConfirm) }) {
                Text(stringResource(if (temporary) R.string.fill_up_apply else R.string.fill_up_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.fill_up_cancel)) }
        },
    )
}
