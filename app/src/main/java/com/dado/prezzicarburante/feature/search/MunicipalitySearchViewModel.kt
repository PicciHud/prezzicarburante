package com.dado.prezzicarburante.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dado.prezzicarburante.data.mimit.OspzMunicipalitySearch
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.OspzStationDetail
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal sealed interface SearchResult {
    data object Idle : SearchResult
    data object Loading : SearchResult
    data class Ready(val stations: List<OspzStation>) : SearchResult
    data object NetworkError : SearchResult
    data object InvalidResponse : SearchResult
}

internal sealed interface StationDetailState {
    data object Loading : StationDetailState
    data class Ready(val station: OspzStation) : StationDetailState
    data class Failed(val selection: OspzStation, val networkError: Boolean) : StationDetailState
}

internal data class SearchForm(
    val regionId: Int? = null,
    val province: String = "",
    val town: String = "",
    val fuel: SearchFuel = SearchFuel.Petrol,
    val mode: ServiceMode = ServiceMode.Both,
    val result: SearchResult = SearchResult.Idle,
) {
    val canSearch: Boolean
        get() = regionId != null && province.matches(Regex("[A-Z]{2}")) && town.isNotBlank()
}

internal class MunicipalitySearchViewModel : ViewModel() {
    private val source = OspzMunicipalitySearch()
    private val form = MutableStateFlow(SearchForm())
    val state = form.asStateFlow()
    private var request: Job? = null

    private val stationSource = OspzStationDetail()
    private val detailState = MutableStateFlow<StationDetailState?>(null)
    val detail = detailState.asStateFlow()
    private var detailRequest: Job? = null

    fun openStation(selection: OspzStation) {
        detailRequest?.cancel()
        detailState.value = StationDetailState.Loading
        detailRequest = viewModelScope.launch {
            detailState.value = try {
                val station = withContext(Dispatchers.IO) { stationSource.load(selection.id) }
                StationDetailState.Ready(station.copy(location = station.location ?: selection.location))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                StationDetailState.Failed(selection, networkError = true)
            } catch (_: Exception) {
                StationDetailState.Failed(selection, networkError = false)
            }
        }
    }

    fun closeStation() {
        detailRequest?.cancel()
        detailState.value = null
    }

    fun changeRegion(id: Int) = edit(form.value.copy(regionId = id))
    fun changeProvince(value: String) = edit(form.value.copy(province = value.uppercase(Locale.ROOT)))
    fun changeTown(value: String) = edit(form.value.copy(town = value))

    fun changeFuel(value: SearchFuel) {
        if (value != form.value.fuel) edit(form.value.copy(fuel = value))
    }

    fun changeMode(value: ServiceMode) {
        if (value != form.value.mode) edit(form.value.copy(mode = value))
    }

    private fun edit(next: SearchForm) {
        request?.cancel()
        form.value = next.copy(result = SearchResult.Idle)
    }

    fun search() {
        val query = form.value
        val region = query.regionId ?: return
        if (!query.canSearch || query.result == SearchResult.Loading) return
        form.value = query.copy(result = SearchResult.Loading)
        request = viewModelScope.launch {
            val result = try {
                withContext(Dispatchers.IO) {
                    val stations = source.search(
                        region, query.province, query.town.trim(), query.fuel.queryCode(query.mode),
                    )
                    SearchResult.Ready(query.fuel.matchingStations(stations, query.mode))
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                SearchResult.NetworkError
            } catch (_: Exception) {
                SearchResult.InvalidResponse
            }
            form.value = query.copy(result = result)
        }
    }
}
