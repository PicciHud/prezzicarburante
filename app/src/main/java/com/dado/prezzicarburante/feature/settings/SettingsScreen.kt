package com.dado.prezzicarburante.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.nearby.nearbyRadiiKm
import com.dado.prezzicarburante.data.settings.PreferredFuel
import com.dado.prezzicarburante.data.settings.PreferredServiceMode
import com.dado.prezzicarburante.data.settings.ThemePreference
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.ServiceMode
import com.dado.prezzicarburante.feature.search.searchDefaults

@Composable
internal fun SettingsScreen(
    state: SettingsState,
    viewModel: SettingsViewModel,
    mapInformation: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(stringResource(R.string.nav_settings), style = MaterialTheme.typography.headlineMedium)
        when (state.status) {
            SettingsStatus.Loading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            SettingsStatus.ReadError -> {
                SettingsError(R.string.settings_read_error)
                Button(onClick = viewModel::retryRead) { Text(stringResource(R.string.search_retry)) }
            }
            SettingsStatus.Ready -> {
                val settings = checkNotNull(state.settings)
                SettingsGroup(R.string.settings_appearance) {
                    PreferenceRow(
                        R.string.settings_theme, settings.theme, ThemePreference.entries,
                        SettingsField.Theme in state.writeErrors, { theme ->
                            stringResource(when (theme) {
                                ThemePreference.System -> R.string.settings_theme_system
                                ThemePreference.Light -> R.string.settings_theme_light
                                ThemePreference.Dark -> R.string.settings_theme_dark
                            })
                        }, viewModel::changeTheme,
                    )
                }
                SettingsGroup(R.string.settings_search) {
                    PreferenceRow(
                        R.string.settings_fuel, settings.fuel, PreferredFuel.entries,
                        SettingsField.Fuel in state.writeErrors, { fuel ->
                            stringResource(SearchFuel.entries.single { it.portalId == fuel.portalId }.label)
                        }, viewModel::changeFuel,
                    )
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    PreferenceRow(
                        R.string.settings_radius, settings.radiusKm, nearbyRadiiKm.toList(),
                        SettingsField.Radius in state.writeErrors,
                        { stringResource(R.string.nearby_radius_km, it) }, viewModel::changeRadius,
                    )
                    HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                    if (settings.fuel == PreferredFuel.Lpg) {
                        // The stored general preference still applies when switching away from LPG.
                        Column(
                            Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(stringResource(R.string.settings_mode), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(settings.searchDefaults().initialMode.label),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                stringResource(R.string.settings_lpg_mode_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        PreferenceRow(
                            R.string.settings_mode, settings.mode, PreferredServiceMode.entries,
                            SettingsField.Mode in state.writeErrors, { mode ->
                                stringResource(ServiceMode.entries.single { it.code == mode.code }.label)
                            }, viewModel::changeMode,
                        )
                    }
                }
                Text(
                    stringResource(R.string.settings_autosave),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        SettingsGroup(R.string.about_heading) {
            AboutContent()
            mapInformation?.invoke()
        }
    }
}

@Composable
private fun SettingsGroup(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(title), modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
        )
        Surface(shape = MaterialTheme.shapes.large, tonalElevation = 2.dp) {
            Column(content = content)
        }
    }
}

@Composable
private fun <T> PreferenceRow(
    title: Int,
    selected: T,
    options: List<T>,
    writeError: Boolean,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button) { expanded = true }.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
                Text(label(selected), color = MaterialTheme.colorScheme.primary)
                if (writeError) SettingsError(R.string.settings_write_error)
            }
            Icon(painterResource(R.drawable.ic_expand_more), contentDescription = null)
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
private fun SettingsError(message: Int) {
    Text(
        stringResource(message), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error,
    )
}
