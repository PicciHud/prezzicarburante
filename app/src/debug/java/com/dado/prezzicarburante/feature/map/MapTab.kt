package com.dado.prezzicarburante.feature.map

import android.content.Context
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.InitializerViewModelFactoryBuilder
import androidx.lifecycle.viewmodel.initializer
import com.dado.prezzicarburante.MapTab
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.map.MapNoticeRepository
import com.dado.prezzicarburante.data.settings.SettingsDataStore
import com.dado.prezzicarburante.feature.search.MapListSelection
import com.dado.prezzicarburante.feature.search.MunicipalitySearchViewModel
import com.dado.prezzicarburante.feature.search.NearbySearchViewModel
import com.dado.prezzicarburante.feature.settings.AboutEntry
import com.dado.prezzicarburante.feature.settings.AboutLink

internal fun InitializerViewModelFactoryBuilder.addMapModel(app: Context) {
    initializer { MapNoticeViewModel(MapNoticeRepository(SettingsDataStore.open(app))) }
}

internal fun createMapTab(models: ViewModelProvider): MapTab? {
    val notice = models[MapNoticeViewModel::class.java]
    var selected: MapListSelection? = null
    return MapTab(
        label = R.string.nav_map,
        icon = R.drawable.ic_map,
        municipalityCentre = ::municipalityCentre,
        selectedStation = { selected },
        screen = { onExit ->
            val decision by notice.state.collectAsState()
            // The activity initializes both search models before composing the tabs.
            val search = remember(models) { models[MunicipalitySearchViewModel::class.java] }
            val nearby = remember(models) { models[NearbySearchViewModel::class.java] }
            val townForm by search.state.collectAsState()
            val nearbyForm by nearby.state.collectAsState()
            val results = remember(townForm, nearbyForm) { mapSearchResults(townForm, nearbyForm) }
            MapScreen(
                results, mapSearchPending(townForm, nearbyForm), decision,
                notice::acceptSession, notice::remember, notice::reset, onExit,
            ) { selected = it }
        },
        information = {
            val decision by notice.state.collectAsState()
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            AboutEntry(R.string.map_credits, stringResource(R.string.map_credits_description)) {
                AboutLink(R.string.map_provider, R.string.map_provider_url)
                AboutLink(R.string.map_tiles, R.string.map_tiles_url)
                AboutLink(R.string.map_osm, R.string.map_osm_url)
            }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            val explanation = stringResource(R.string.map_notice) + "\n\n" + stringResource(R.string.map_trial)
            AboutEntry(R.string.map_notice_title, explanation) {
                AboutLink(R.string.map_policy, R.string.map_policy_url)
                if (decision == MapDecision.ResetError) Text(stringResource(R.string.map_reset_error))
                if (decision.accepted || decision == MapDecision.ResetError || decision == MapDecision.ReadError) {
                    TextButton(onClick = notice::reset) { Text(stringResource(R.string.map_reset)) }
                }
            }
        },
    )
}
