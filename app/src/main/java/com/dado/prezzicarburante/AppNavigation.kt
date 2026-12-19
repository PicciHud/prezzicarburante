package com.dado.prezzicarburante

import android.view.WindowInsetsController
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.municipality.MunicipalityBoundary
import com.dado.prezzicarburante.feature.search.MapListSelection
import com.dado.prezzicarburante.feature.search.MunicipalitySearchScreen
import com.dado.prezzicarburante.feature.search.MunicipalitySearchViewModel
import com.dado.prezzicarburante.feature.search.NearbySearchViewModel
import com.dado.prezzicarburante.feature.settings.SettingsHeader

internal class MapTab(
    val label: Int,
    val icon: Int,
    val municipalityCentre: (MunicipalityBoundary) -> StationCoordinates?,
    val selectedStation: () -> MapListSelection?,
    val detailAction: @Composable (stationId: Long, modifier: Modifier, onShow: () -> Unit) -> Unit,
    val screen: @Composable (stationId: Long?, onExit: () -> Unit) -> Unit,
    val information: @Composable () -> Unit,
)

private enum class AppSection { List, Map, Settings }

@Composable
internal fun SystemBarAppearance(settingsVisible: Boolean) {
    val view = LocalView.current
    val lightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    SideEffect {
        val status = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
        val navigation = WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        // The Settings header extends behind the status bar and stays dark in both themes.
        val appearance = when {
            !lightSurface -> 0
            settingsVisible -> navigation
            else -> status or navigation
        }
        view.windowInsetsController?.setSystemBarsAppearance(appearance, status or navigation)
    }
}

@Composable
internal fun AppNavigation(
    search: MunicipalitySearchViewModel,
    nearby: NearbySearchViewModel,
    onNearby: () -> Unit,
    map: MapTab?,
    resetting: Boolean,
    settingsContent: @Composable () -> Unit,
) {
    var destinationSection by rememberSaveable { mutableStateOf(AppSection.List) }
    val section = if (resetting) AppSection.Settings else destinationSection
    val sections = rememberSaveableStateHolder()
    val focus = LocalFocusManager.current
    var listSelection by remember(resetting) { mutableStateOf<MapListSelection?>(null) }
    var requestedStationId by remember(resetting) { mutableStateOf<Long?>(null) }

    fun navigate(destination: AppSection, stationId: Long? = null) {
        focus.clearFocus()
        if (section == AppSection.List) nearby.onListHidden()
        requestedStationId = stationId
        // Capture the open card before leaving the preview. Never save a station in navigation state.
        listSelection = if (section == AppSection.Map && destination == AppSection.List) {
            map?.selectedStation?.invoke()
        } else null
        destinationSection = destination
    }

    val backToList = { navigate(AppSection.List) }
    BackHandler(enabled = section != AppSection.List, onBack = backToList)
    SystemBarAppearance(settingsVisible = section == AppSection.Settings)

    val colors = MaterialTheme.colorScheme
    Scaffold(
        containerColor = colors.surface,
        topBar = {
            if (section == AppSection.Settings) SettingsHeader(onBack = backToList)
        },
        bottomBar = {
            NavigationBar(containerColor = colors.surfaceContainerLow, tonalElevation = 0.dp) {
                AppSection.entries.forEach { destination ->
                    val (label, icon) = when (destination) {
                        AppSection.List -> R.string.nav_list to R.drawable.ic_list
                        AppSection.Map -> if (map != null) map.label to map.icon else return@forEach
                        AppSection.Settings -> R.string.nav_settings to R.drawable.ic_settings
                    }
                    val active = section == destination
                    NavigationBarItem(
                        selected = active,
                        onClick = {
                            if (!active) navigate(destination)
                        },
                        icon = { Icon(painterResource(icon), contentDescription = null) },
                        label = {
                            Text(
                                stringResource(label),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.onPrimaryContainer,
                            selectedTextColor = colors.onSurface,
                            indicatorColor = colors.primaryContainer,
                            unselectedIconColor = colors.onSurfaceVariant,
                            unselectedTextColor = colors.onSurfaceVariant,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            sections.SaveableStateProvider(section.name) {
                when (section) {
                    AppSection.List -> MunicipalitySearchScreen(
                        search, nearby, onNearby, listSelection, clearSelection = { listSelection = null },
                    ) { id, modifier ->
                        map?.detailAction?.invoke(id, modifier) {
                            search.closeStation()
                            navigate(AppSection.Map, id)
                        }
                    }
                    AppSection.Map -> map?.screen?.invoke(requestedStationId) {
                        navigate(AppSection.List)
                    }
                    AppSection.Settings -> settingsContent()
                }
            }
        }
    }
}
