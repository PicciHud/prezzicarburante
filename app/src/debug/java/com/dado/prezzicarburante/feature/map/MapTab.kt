package com.dado.prezzicarburante.feature.map

import android.content.Context
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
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
import com.dado.prezzicarburante.feature.search.NearbyStatus
import com.dado.prezzicarburante.feature.settings.AboutEntry
import com.dado.prezzicarburante.feature.settings.AboutLink

internal fun InitializerViewModelFactoryBuilder.addMapModel(app: Context) {
    initializer { MapNoticeViewModel(MapNoticeRepository(SettingsDataStore.open(app))) }
}

internal fun createMapTab(models: ViewModelProvider): MapTab? {
    val notice = models[MapNoticeViewModel::class.java]
    // The activity creates the tab before initializing the search models.
    val search by lazy { models[MunicipalitySearchViewModel::class.java] }
    val nearby by lazy { models[NearbySearchViewModel::class.java] }
    var selected: MapListSelection? = null
    return MapTab(
        label = R.string.nav_map,
        icon = R.drawable.ic_map,
        municipalityCentre = ::municipalityCentre,
        selectedStation = { selected },
        detailAction = { id, onShow ->
            val townForm by search.state.collectAsState()
            val nearbyForm by nearby.state.collectAsState()
            if (remember(townForm, nearbyForm, id) { canShowOnMap(townForm, nearbyForm, id) }) {
                val show: () -> Unit = {
                    if (canShowOnMap(search.state.value, nearby.state.value, id)) onShow()
                }
                val label: @Composable RowScope.() -> Unit = {
                    Icon(painterResource(R.drawable.ic_map), contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.map_show_station))
                }
                if (nearbyForm.status == NearbyStatus.Hidden) {
                    Button(onClick = show, modifier = Modifier.fillMaxWidth(), content = label)
                } else {
                    OutlinedButton(onClick = show, modifier = Modifier.fillMaxWidth(), content = label)
                }
            }
        },
        screen = { stationId, onExit ->
            val decision by notice.state.collectAsState()
            val townForm by search.state.collectAsState()
            val nearbyForm by nearby.state.collectAsState()
            val results = remember(townForm, nearbyForm) { mapSearchResults(townForm, nearbyForm) }
            MapScreen(
                results, mapSearchPending(townForm, nearbyForm), decision, stationId,
                notice::acceptSession, notice::remember, notice::reset, onExit,
            ) { selected = it }
        },
        information = {
            val decision by notice.state.collectAsState()
            var notices by remember { mutableStateOf(false) }
            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            AboutEntry(R.string.map_credits, stringResource(R.string.map_credits_description)) {
                AboutLink(R.string.map_provider, R.string.map_provider_url)
                AboutLink(R.string.map_tiles, R.string.map_tiles_url)
                AboutLink(R.string.map_osm, R.string.map_osm_url)
                TextButton(onClick = { notices = true }) { Text(stringResource(R.string.map_notices)) }
            }
            if (notices) StyleNotices { notices = false }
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
