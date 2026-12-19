package com.dado.prezzicarburante.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.nearby.nearbyRadiiKm
import com.dado.prezzicarburante.data.settings.PreferredFuel
import com.dado.prezzicarburante.data.settings.PreferredServiceMode
import com.dado.prezzicarburante.data.settings.ThemePreference
import com.dado.prezzicarburante.feature.search.SearchFuel
import kotlinx.coroutines.delay

@Composable
internal fun SettingsHeader(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val light = colors.surface.luminance() > 0.5f
    Surface(
        color = if (light) colors.primary else colors.onPrimary,
        contentColor = if (light) colors.onPrimary else colors.primary,
    ) {
        Row(
            Modifier.fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .heightIn(min = 64.dp).padding(start = 4.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    painterResource(R.drawable.ic_settings_back),
                    contentDescription = stringResource(R.string.settings_back),
                )
            }
            Text(
                stringResource(R.string.nav_settings), Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

@Composable
internal fun SettingsScreen(
    state: SettingsState,
    viewModel: SettingsViewModel,
    deviceColorsAvailable: Boolean,
    mapInformation: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        when (state.status) {
            SettingsStatus.Loading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
            SettingsStatus.ResetError -> {
                SettingsError(R.string.settings_reset_error)
                Button(onClick = viewModel::retryReset) { Text(stringResource(R.string.search_retry)) }
            }
            SettingsStatus.ReadError -> {
                SettingsError(R.string.settings_read_error)
                Button(onClick = viewModel::retryRead) { Text(stringResource(R.string.search_retry)) }
            }
            SettingsStatus.Ready, SettingsStatus.Resetting -> {
                val settings = checkNotNull(state.settings)
                SettingsGroup(R.string.settings_appearance) {
                    PreferenceRow(
                        R.string.settings_theme, R.drawable.ic_settings_theme, settings.theme, ThemePreference.entries,
                        SettingsField.Theme in state.writeErrors, { theme ->
                            stringResource(when (theme) {
                                ThemePreference.System -> R.string.settings_theme_system
                                ThemePreference.Light -> R.string.settings_theme_light
                                ThemePreference.Dark -> R.string.settings_theme_dark
                            })
                        }, viewModel::changeTheme,
                    )
                    if (deviceColorsAvailable) {
                        SettingsDivider()
                        SettingsRow(
                            R.string.settings_device_colors, R.drawable.ic_settings_palette,
                            modifier = Modifier.toggleable(
                                value = settings.useDeviceColors,
                                role = Role.Switch,
                                onValueChange = viewModel::changeDeviceColors,
                            ),
                            supportingContent = {
                                if (SettingsField.DeviceColors in state.writeErrors) {
                                    SettingsError(R.string.settings_write_error)
                                }
                            },
                            trailing = { Switch(checked = settings.useDeviceColors, onCheckedChange = null) },
                        )
                    }
                }
                SettingsGroup(R.string.settings_search) {
                    PreferenceRow(
                        R.string.settings_radius, R.drawable.ic_search_target, settings.radiusKm, nearbyRadiiKm.toList(),
                        SettingsField.Radius in state.writeErrors,
                        { stringResource(R.string.nearby_radius_km, it) }, viewModel::changeRadius,
                    )
                    SettingsDivider()
                    PreferenceRow(
                        R.string.settings_fuel, R.drawable.ic_search_fuel, settings.fuel, PreferredFuel.entries,
                        SettingsField.Fuel in state.writeErrors, { fuel ->
                            stringResource(SearchFuel.entries.single { it.portalId == fuel.portalId }.label)
                        }, viewModel::changeFuel,
                    )
                    SettingsDivider()
                    val lpg = settings.fuel == PreferredFuel.Lpg
                    val field = if (lpg) SettingsField.LpgMode else SettingsField.Mode
                    key(field) {
                        PreferenceRow(
                            R.string.settings_mode, R.drawable.ic_search_service,
                            if (lpg) settings.lpgMode else settings.mode,
                            PreferredServiceMode.entries,
                            field in state.writeErrors,
                            { mode ->
                                stringResource(when (mode) {
                                    PreferredServiceMode.Both -> R.string.search_mode_both
                                    PreferredServiceMode.Self -> R.string.mode_self
                                    PreferredServiceMode.Served -> R.string.mode_served
                                })
                            },
                            if (lpg) viewModel::changeLpgMode else viewModel::changeMode,
                        )
                    }
                }
                AutosaveNotice(resetting = state.status == SettingsStatus.Resetting)
            }
        }
        SettingsGroup(R.string.about_heading) {
            AboutContent(mapInformation)
        }
    }
}

@Composable
private fun AutosaveNotice(resetting: Boolean) {
    Box(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painterResource(R.drawable.ic_settings_info), contentDescription = null,
                modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                stringResource(R.string.settings_autosave),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (resetting) {
            // Use the existing gap above the notice only for longer resets.
            var showProgress by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                delay(300)
                showProgress = true
            }
            if (showProgress) LinearProgressIndicator(Modifier.fillMaxWidth().offset(y = (-12).dp))
        }
    }
}

@Composable
private fun SettingsGroup(title: Int, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            stringResource(title), modifier = Modifier.padding(start = 4.dp).semantics { heading() },
            style = MaterialTheme.typography.titleLarge, color = colors.onSurface,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = colors.surfaceContainer, contentColor = colors.onSurface,
            shadowElevation = 1.dp,
            border = BorderStroke(1.dp, colors.onSurface.copy(alpha = 0.09f)),
        ) {
            Column(content = content)
        }
    }
}

@Composable
internal fun SettingsDivider() {
    HorizontalDivider(
        Modifier.padding(start = 52.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
    )
}

@Composable
internal fun SettingsRow(
    title: Int,
    icon: Int,
    modifier: Modifier = Modifier,
    value: String? = null,
    supportingContent: @Composable () -> Unit = {},
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(title), Modifier.padding(end = 8.dp), style = MaterialTheme.typography.bodyLarge)
                if (value != null) {
                    Text(
                        value, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium,
                    )
                }
            }
            supportingContent()
        }
        if (trailing != null) {
            Spacer(Modifier.width(6.dp))
            trailing()
        }
    }
}

@Composable
internal fun SettingsChevron(expanded: Boolean) {
    Icon(
        painterResource(R.drawable.ic_expand_more), contentDescription = null,
        modifier = Modifier.size(20.dp).rotate(if (expanded) 180f else 0f),
    )
}

@Composable
private fun <T> PreferenceRow(
    title: Int,
    icon: Int,
    selected: T,
    options: List<T>,
    writeError: Boolean,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    SettingsRow(
        title, icon, modifier = Modifier.clickable(role = Role.Button) { expanded = true },
        value = label(selected),
        supportingContent = { if (writeError) SettingsError(R.string.settings_write_error) },
        trailing = { SettingsChevron(expanded) },
    )
    if (expanded) {
        PreferenceSheet(
            title, selected, options, label,
            onDismiss = { expanded = false },
            onSelect = { option ->
                expanded = false
                onSelect(option)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> PreferenceSheet(
    title: Int,
    selected: T,
    options: List<T>,
    label: @Composable (T) -> String,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
) {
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
}

@Composable
private fun SettingsError(message: Int) {
    Text(
        stringResource(message), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error,
    )
}
