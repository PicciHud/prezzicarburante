package com.dado.prezzicarburante.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dado.prezzicarburante.data.cache.LastSearch
import com.dado.prezzicarburante.data.cache.LastSearchRepository
import com.dado.prezzicarburante.data.cache.SavedMunicipalitySearch
import com.dado.prezzicarburante.data.mimit.OspzMunicipalitySearch
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.OspzStationDetail
import java.io.IOException
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class SearchStatus {
    Restoring, Idle, Loading, NetworkError, InvalidResponse, CacheReadError, CacheWriteError,
}

internal sealed interface StationDetailState {
    val station: OspzStation
    data class Loading(override val station: OspzStation) : StationDetailState
    data class Ready(override val station: OspzStation) : StationDetailState
    data class Failed(override val station: OspzStation, val networkError: Boolean) : StationDetailState
}

internal data class SearchForm(
    val regionId: Int? = null,
    val province: String = "",
    val town: String = "",
    val fuel: SearchFuel = SearchFuel.Petrol,
    val mode: ServiceMode = ServiceMode.Both,
    val status: SearchStatus = SearchStatus.Idle,
    val stations: List<OspzStation>? = null,
    val savedAt: Instant? = null,
) {
    val canSearch: Boolean
        get() = regionId != null && province.matches(Regex("[A-Z]{2}")) && town.isNotBlank()
}

internal class MunicipalitySearchViewModel(
    private val cache: LastSearchRepository,
    private val source: OspzMunicipalitySearch = OspzMunicipalitySearch(),
    private val stationSource: OspzStationDetail = OspzStationDetail(),
) : ViewModel() {
    private val form = MutableStateFlow(SearchForm(status = SearchStatus.Restoring))
    val state = form.asStateFlow()
    private var request: Job? = null

    private val detailState = MutableStateFlow<StationDetailState?>(null)
    val detail = detailState.asStateFlow()
    private var detailRequest: Job? = null

    init {
        viewModelScope.launch {
            form.value = try {
                withContext(Dispatchers.IO) { cache.read()?.toForm() } ?: SearchForm()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                SearchForm(status = SearchStatus.CacheReadError)
            }
        }
    }

    private fun SavedMunicipalitySearch.toForm() = SearchForm(
        regionId = criteria.regionId, province = criteria.province, town = criteria.town,
        fuel = SearchFuel.entries.single { it.portalId == criteria.fuelId },
        mode = ServiceMode.entries.single { it.code == criteria.modeCode },
        stations = stations, savedAt = Instant.ofEpochMilli(criteria.fetchedAt),
    )

    fun openStation(selection: OspzStation) {
        detailRequest?.cancel()
        detailState.value = StationDetailState.Loading(selection)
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
        form.value = next.copy(status = SearchStatus.Idle, stations = null, savedAt = null)
    }

    fun search() {
        val query = form.value
        val region = query.regionId ?: return
        if (!query.canSearch || query.status == SearchStatus.Loading) return
        form.value = query.copy(status = SearchStatus.Loading)
        request = viewModelScope.launch {
            val stations = try {
                withContext(Dispatchers.IO) {
                    val response = source.search(region, query.province, query.town.trim(), query.fuel.queryCode(query.mode))
                    query.fuel.matchingStations(response, query.mode)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                showSearchError(query, SearchStatus.NetworkError)
                return@launch
            } catch (_: Exception) {
                showSearchError(query, SearchStatus.InvalidResponse)
                return@launch
            }

            val criteria = LastSearch(
                region, query.province, query.town.trim(), query.fuel.portalId, query.mode.code, System.currentTimeMillis(),
            )
            form.value = try {
                withContext(Dispatchers.IO) { cache.save(criteria, stations) }
                query.copy(status = SearchStatus.Idle, stations = stations, savedAt = Instant.ofEpochMilli(criteria.fetchedAt))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                query.copy(status = SearchStatus.CacheWriteError, stations = stations, savedAt = null)
            }
        }
    }

    private suspend fun showSearchError(query: SearchForm, status: SearchStatus) {
        val saved = try {
            withContext(Dispatchers.IO) { cache.read()?.toForm() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        form.value = if (saved != null && saved.regionId == query.regionId && saved.province == query.province &&
            saved.town.equals(query.town.trim(), ignoreCase = true) && saved.fuel == query.fuel && saved.mode == query.mode
        ) {
            query.copy(status = status, stations = saved.stations, savedAt = saved.savedAt)
        } else {
            query.copy(status = status)
        }
    }
}
