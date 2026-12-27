package com.dado.prezzicarburante.feature.map

import android.content.Context
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.InitializerViewModelFactoryBuilder
import androidx.lifecycle.viewmodel.initializer
import com.dado.prezzicarburante.MapTab
import com.dado.prezzicarburante.R
import com.dado.prezzicarburante.data.map.MapNoticeRepository
import com.dado.prezzicarburante.data.settings.SettingsDataStore
import com.dado.prezzicarburante.feature.search.DetailPriceChip
import com.dado.prezzicarburante.feature.search.MapListSelection
import com.dado.prezzicarburante.feature.search.MunicipalitySearchViewModel
import com.dado.prezzicarburante.feature.search.NearbySearchViewModel
import com.dado.prezzicarburante.feature.search.StationDetailDialog
import com.dado.prezzicarburante.feature.search.StationDetailState
import com.dado.prezzicarburante.feature.search.activeMinimum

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
        detailAction = { id, modifier, onShow ->
            val townForm by search.state.collectAsState()
            val nearbyForm by nearby.state.collectAsState()
            if (remember(townForm, nearbyForm, id) { canShowOnMap(townForm, nearbyForm, id) }) {
                FilledTonalButton(
                    onClick = {
                        if (canShowOnMap(search.state.value, nearby.state.value, id)) onShow()
                    },
                    modifier = modifier,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_map), contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    val description = stringResource(R.string.map_show_station)
                    Text(stringResource(R.string.nav_map), Modifier.clearAndSetSemantics { contentDescription = description })
                }
            }
        },
        screen = { stationId, fillUpTenths, onExit ->
            val decision by notice.state.collectAsState()
            val townForm by search.state.collectAsState()
            val nearbyForm by nearby.state.collectAsState()
            val results = remember(townForm, nearbyForm) { mapSearchResults(townForm, nearbyForm) }
            val detail by search.detail.collectAsState()
            val state = detail?.visibleMapDetail(selected?.stationId, decision.accepted)
            val scale = results?.priceScale
            val detailSheet: (@Composable (onClose: () -> Unit) -> Unit)? =
                if (state == null || scale == null) null else ({ onClose ->
                    StationDetailDialog(
                        state, onClose, search::loadStationDetail, search::toggleStationOffers,
                        fillUpTenths, remember(townForm, nearbyForm) { activeMinimum(townForm, nearbyForm) },
                        mapAction = { _, _ -> },
                        priceChip = { price ->
                            val style = scale.style(price)
                            DetailPriceChip(Color(style.background), Color(style.foreground), style.isMinimum)
                        },
                    )
                })
            MapScreen(
                results, townForm.town, mapSearchPending(townForm, nearbyForm), decision, stationId,
                notice::acceptSession, notice::remember, notice::reset, onExit,
                detailSheet = detailSheet,
                onDetails = { station ->
                    if (selected?.stationId == station.id) search.openStation(station)
                },
            ) { selection ->
                selected = selection
                search.detail.value?.let { state ->
                    if (selection?.stationId != state.station.id) search.closeStation()
                }
            }
            // The shared ViewModel owns the open detail, including full offers and expansion.
            // Cancel only an unfinished explicit fetch and leave the local sheet open.
            val owner = LocalLifecycleOwner.current
            DisposableEffect(owner, search) {
                val observer = object : DefaultLifecycleObserver {
                    override fun onStop(owner: LifecycleOwner) {
                        val state = search.detail.value
                        if (state is StationDetailState.Loading && state.station.id == selected?.stationId) {
                            search.openStation(state.station)
                        }
                    }
                }
                owner.lifecycle.addObserver(observer)
                onDispose { owner.lifecycle.removeObserver(observer) }
            }
        },
        information = {
            val decision by notice.state.collectAsState()
            MapInformation(decision, onReset = notice::reset)
        },
    )
}

internal fun StationDetailState.visibleMapDetail(selectedId: Long?, accepted: Boolean): StationDetailState? =
    takeIf { accepted && station.id == selectedId }
