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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.nearby.nearbyRadiiKm
import com.dado.prezzicarburante.data.settings.PreferredFuel
import com.dado.prezzicarburante.data.settings.PreferredServiceMode
import com.dado.prezzicarburante.data.settings.ThemePreference
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.ui.SelectionSheet
import kotlinx.coroutines.delay

@Composable
internal fun SettingsHeader(onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surface, contentColor = colors.onSurface) {
        Row(
            Modifier.fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .heightIn(min = 68.dp).padding(start = 12.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalIconButton(onClick = onBack) {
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
                AppearanceSettings(
                    settings.theme, settings.useDeviceColors, deviceColorsAvailable, state.writeErrors,
                    viewModel::changeTheme, viewModel::changeDeviceColors,
                )
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        stringResource(R.string.settings_search), Modifier.padding(bottom = 6.dp).semantics { heading() },
                        style = MaterialTheme.typography.titleLarge,
                    )
                    PreferenceRow(
                        R.string.settings_radius, R.drawable.ic_search_target, settings.radiusKm, nearbyRadiiKm.toList(),
                        SettingsField.Radius in state.writeErrors,
                        { stringResource(R.string.nearby_radius_km, it) }, viewModel::changeRadius,
                        first = true,
                    )
                    PreferenceRow(
                        R.string.settings_fuel, R.drawable.ic_search_fuel, settings.fuel, PreferredFuel.entries,
                        SettingsField.Fuel in state.writeErrors, { fuel ->
                            stringResource(SearchFuel.entries.single { it.portalId == fuel.portalId }.label)
                        }, viewModel::changeFuel,
                    )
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
                            last = true,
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
private fun AppearanceSettings(
    theme: ThemePreference,
    useDeviceColors: Boolean,
    deviceColorsAvailable: Boolean,
    errors: Set<SettingsField>,
    onTheme: (ThemePreference) -> Unit,
    onDeviceColors: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            stringResource(R.string.settings_appearance), Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleLarge,
        )
        Text(stringResource(R.string.settings_theme), style = MaterialTheme.typography.labelLarge)
        ThemeOptions(theme, onTheme)
        if (SettingsField.Theme in errors) SettingsError(R.string.settings_write_error)
        if (deviceColorsAvailable) {
            Surface(shape = MaterialTheme.shapes.large, color = colors.surfaceContainer, contentColor = colors.onSurface) {
                Row(
                    Modifier.fillMaxWidth().toggleable(
                        value = useDeviceColors, role = Role.Switch, onValueChange = onDeviceColors,
                    ).heightIn(min = 72.dp).padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PreferenceIcon(R.drawable.ic_settings_palette)
                    Text(
                        stringResource(R.string.settings_device_colors), Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Switch(checked = useDeviceColors, onCheckedChange = null)
                }
            }
            if (SettingsField.DeviceColors in errors) SettingsError(R.string.settings_write_error)
        }
    }
}

@Composable
private fun ThemeOptions(selected: ThemePreference, onSelect: (ThemePreference) -> Unit) {
    val options = ThemePreference.entries
    val labels = options.map { theme ->
        stringResource(
            when (theme) {
                ThemePreference.System -> R.string.settings_theme_system
                ThemePreference.Light -> R.string.settings_theme_light
                ThemePreference.Dark -> R.string.settings_theme_dark
            },
        )
    }
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge
    val density = LocalDensity.current
    // Reserve the check and its gap for every choice so switching themes never moves the buttons.
    val widths = labels.map { label ->
        val textWidth = measurer.measure(label, style, softWrap = false).size.width
        with(density) { textWidth.toDp() } + 40.dp
    }
    BoxWithConstraints(Modifier.fillMaxWidth().selectableGroup()) {
        val required = widths.fold(0.dp) { total, width -> total + width } + 4.dp * (options.size - 1)
        if (maxWidth >= required) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEachIndexed { index, theme ->
                    ThemeOption(labels[index], theme == selected, Modifier.weight(widths[index].value)) {
                        onSelect(theme)
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                options.forEachIndexed { index, theme ->
                    val top = if (index == 0) 20.dp else 6.dp
                    val bottom = if (index == options.lastIndex) 20.dp else 6.dp
                    ThemeOption(
                        labels[index], theme == selected, Modifier.fillMaxWidth(),
                        stackedShape = RoundedCornerShape(top, top, bottom, bottom),
                    ) { onSelect(theme) }
                }
            }
        }
    }
}

@Composable
private fun ThemeOption(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    stackedShape: RoundedCornerShape? = null,
    onSelect: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val stacked = stackedShape != null
    Surface(
        modifier = modifier, shape = stackedShape ?: MaterialTheme.shapes.large,
        color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
    ) {
        Row(
            Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onSelect)
                .heightIn(min = if (stacked) 54.dp else 50.dp)
                .padding(horizontal = if (stacked) 16.dp else 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected && !stacked) Icon(painterResource(R.drawable.ic_settings_check), null, Modifier.size(18.dp))
            Text(
                label, if (stacked) Modifier.weight(1f) else Modifier,
                style = if (stacked) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
            )
            if (selected && stacked) Icon(painterResource(R.drawable.ic_settings_check), null)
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
private fun PreferenceIcon(icon: Int) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer,
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(34.dp).padding(7.dp))
    }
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
    first: Boolean = false,
    last: Boolean = false,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val top = if (first) 24.dp else 6.dp
    val bottom = if (last) 24.dp else 6.dp
    Surface(
        shape = RoundedCornerShape(top, top, bottom, bottom),
        color = colors.surfaceContainerHigh, contentColor = colors.onSurface,
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button) { expanded = true }
                .heightIn(min = 68.dp).padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PreferenceIcon(icon)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(title), style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                Text(label(selected), style = MaterialTheme.typography.titleMedium)
                if (writeError) SettingsError(R.string.settings_write_error)
            }
            SettingsChevron(expanded)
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
private fun SettingsError(message: Int) {
    Text(
        stringResource(message), modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error,
    )
}
