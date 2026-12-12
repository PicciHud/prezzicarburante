package com.dado.prezzicarburante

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.dado.prezzicarburante.feature.search.MunicipalitySearchScreen
import com.dado.prezzicarburante.feature.search.MunicipalitySearchViewModel
import com.dado.prezzicarburante.feature.search.NearbySearchViewModel
import com.dado.prezzicarburante.feature.search.SearchFuel
import com.dado.prezzicarburante.feature.search.ServiceMode

private enum class AppSection(val label: Int, val icon: Int) {
    List(R.string.nav_list, R.drawable.ic_list),
    Settings(R.string.nav_settings, R.drawable.ic_settings),
}

@Composable
internal fun AppNavigation(
    search: MunicipalitySearchViewModel,
    nearby: NearbySearchViewModel,
    onNearby: (SearchFuel, ServiceMode) -> Unit,
    settingsContent: @Composable () -> Unit,
) {
    var section by rememberSaveable { mutableStateOf(AppSection.List) }
    val sections = rememberSaveableStateHolder()
    val focus = LocalFocusManager.current
    BackHandler(enabled = section == AppSection.Settings) { section = AppSection.List }

    val colors = MaterialTheme.colorScheme
    Scaffold(
        containerColor = colors.surface,
        bottomBar = {
            NavigationBar(containerColor = colors.surface) {
                AppSection.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = section == destination,
                        onClick = {
                            if (section != destination) {
                                focus.clearFocus()
                                if (section == AppSection.List) nearby.onListHidden()
                                section = destination
                            }
                        },
                        icon = { Icon(painterResource(destination.icon), contentDescription = null) },
                        label = { Text(stringResource(destination.label)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = colors.onPrimary,
                            selectedTextColor = colors.primary,
                            indicatorColor = colors.primary,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            sections.SaveableStateProvider(section.name) {
                when (section) {
                    AppSection.List -> MunicipalitySearchScreen(search, nearby, onNearby)
                    AppSection.Settings -> settingsContent()
                }
            }
        }
    }
}
