package com.dado.prezzicarburante.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dado.prezzicarburante.data.cache.LastSearch
import com.dado.prezzicarburante.data.cache.LastSearchRepository
import com.dado.prezzicarburante.data.cache.SavedSearch
import com.dado.prezzicarburante.data.mimit.OspzMunicipalitySearch
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.OspzStationDetail
import com.dado.prezzicarburante.data.municipality.MimitTown
import com.dado.prezzicarburante.data.municipality.Municipality
import com.dado.prezzicarburante.data.municipality.MunicipalityCatalogue
import com.dado.prezzicarburante.data.settings.AppSettings
import java.io.IOException
import java.time.Instant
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
    val town: String = "",
    val selected: Municipality? = null,
    val suggestions: List<Municipality>? = null,
    val catalogueUnavailable: Boolean = false,
    val legacyTown: MimitTown? = null,
    val fuel: SearchFuel = SearchFuel.Petrol,
    val mode: ServiceMode = ServiceMode.Both,
    val status: SearchStatus = SearchStatus.Idle,
    val stations: List<OspzStation>? = null,
    val savedAt: Instant? = null,
    val fuelEdited: Boolean = false,
    val modeEdited: Boolean = false,
) {
    val canSearch: Boolean
        get() = selected != null

    fun withDefaults(defaults: SearchDefaults) = copy(
        fuel = if (fuelEdited) fuel else defaults.fuel,
        mode = if (modeEdited) mode else defaults.mode,
    )
}

internal class MunicipalitySearchViewModel(
    private val cache: LastSearchRepository,
    loadCatalogue: () -> MunicipalityCatalogue,
    private val source: OspzMunicipalitySearch = OspzMunicipalitySearch(),
    private val stationSource: OspzStationDetail = OspzStationDetail(),
    restoreNearby: (SavedSearch) -> Unit = {},
) : ViewModel() {
    private val form = MutableStateFlow(SearchForm(status = SearchStatus.Restoring))
    val state = form.asStateFlow()
    private var request: Job? = null

    private var catalogue: MunicipalityCatalogue? = null
    private var lastSaved: SearchForm? = null
    private var defaults = AppSettings().searchDefaults()

    private val detailState = MutableStateFlow<StationDetailState?>(null)
    val detail = detailState.asStateFlow()
    private var detailRequest: Job? = null

    init {
        viewModelScope.launch {
            catalogue = try {
                withContext(Dispatchers.IO) { loadCatalogue() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            val restored = try {
                val saved = withContext(Dispatchers.IO) { cache.read() }
                when {
                    saved == null -> SearchForm()
                    saved.criteria.radiusKm != null -> {
                        restoreNearby(saved)
                        SearchForm()
                    }
                    else -> withContext(Dispatchers.IO) { saved.toForm() }.also { lastSaved = it }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                SearchForm(status = SearchStatus.CacheReadError)
            }
            // Room and DataStore can finish in either order. An empty saved list is still a result.
            val initial = if (restored.stations == null) restored.withDefaults(defaults) else restored
            form.value = initial.copy(catalogueUnavailable = catalogue == null)
            cache.savedCriteria.collect { criteria ->
                if (criteria?.radiusKm != null) {
                    // Keep the list available on Back, but it no longer occupies the saved slot.
                    lastSaved = null
                    form.value = form.value.copy(savedAt = null)
                }
            }
        }
    }

    fun updateDefaults(value: SearchDefaults) {
        if (defaults.fuel == value.fuel && defaults.mode == value.mode) return
        defaults = value
        val current = form.value
        val editable = current.status == SearchStatus.Idle || current.status == SearchStatus.CacheReadError
        if (editable && current.stations == null) {
            form.value = current.withDefaults(value)
        }
    }

    private fun SavedSearch.toForm(): SearchForm {
        val regionId = requireNotNull(criteria.regionId)
        val province = requireNotNull(criteria.province)
        val town = requireNotNull(criteria.town)
        val selected = if (criteria.istatCode != null) {
            catalogue?.findByIstatCode(criteria.istatCode)
        } else {
            catalogue?.singleTownForSnapshot(regionId, province, town)
        }
        return SearchForm(
            town = selected?.officialName ?: town,
            selected = selected,
            legacyTown = if (selected == null) MimitTown(regionId, province, town) else null,
            fuel = SearchFuel.entries.single { it.portalId == criteria.fuelId },
            mode = ServiceMode.entries.single { it.code == criteria.modeCode },
            stations = stations, savedAt = Instant.ofEpochMilli(criteria.fetchedAt),
        )
    }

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

    fun changeTown(value: String) {
        if (value == form.value.town) return
        val matches = if (value.isBlank()) null else catalogue?.suggestions(value)
        edit(form.value.withDefaults(defaults).copy(town = value, selected = null, suggestions = matches, legacyTown = null))
    }

    fun selectMunicipality(code: String) {
        val selected = catalogue?.findByIstatCode(code) ?: return
        if (form.value.suggestions?.any { it.istatCode == code } != true) return
        edit(form.value.copy(town = selected.officialName, selected = selected, suggestions = null, legacyTown = null))
    }

    fun changeFuel(value: SearchFuel) {
        val current = form.value
        val next = current.copy(fuel = value, fuelEdited = true)
        if (value != current.fuel) edit(next) else form.value = next
    }

    fun changeMode(value: ServiceMode) {
        val current = form.value
        val next = current.copy(mode = value, modeEdited = true)
        if (value != current.mode) edit(next) else form.value = next
    }

    private fun edit(next: SearchForm) {
        request?.cancel()
        val saved = lastSaved?.takeIf { it.matchesSelection(next) }
        form.value = next.copy(status = SearchStatus.Idle, stations = saved?.stations, savedAt = saved?.savedAt)
    }

    fun search() {
        val query = form.value.copy(fuelEdited = false, modeEdited = false)
        val code = query.selected?.istatCode ?: return
        val municipality = catalogue?.findByIstatCode(code) ?: return
        if (query.status == SearchStatus.Loading) return
        form.value = query.copy(status = SearchStatus.Loading)
        request = viewModelScope.launch {
            val stations = try {
                withContext(Dispatchers.IO) {
                    val response = source.search(municipality, query.fuel.queryCode(query.mode))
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
                regionId = municipality.requestTowns.first().regionId,
                province = municipality.displayProvince, town = municipality.officialName,
                fuelId = query.fuel.portalId, modeCode = query.mode.code,
                fetchedAt = System.currentTimeMillis(), istatCode = code,
            )
            form.value = try {
                withContext(Dispatchers.IO) { cache.save(criteria, stations) }
                query.copy(status = SearchStatus.Idle, stations = stations, savedAt = Instant.ofEpochMilli(criteria.fetchedAt))
                    .also { lastSaved = it }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                query.copy(status = SearchStatus.CacheWriteError, stations = stations, savedAt = null)
            }
        }
    }

    private suspend fun showSearchError(query: SearchForm, status: SearchStatus) {
        val saved = try {
            withContext(Dispatchers.IO) { cache.read()?.takeIf { it.criteria.radiusKm == null }?.toForm() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        form.value = if (saved != null && saved.matchesSelection(query)) {
            query.copy(status = status, stations = saved.stations, savedAt = saved.savedAt)
        } else {
            query.copy(status = status)
        }
    }
}

private fun SearchForm.matchesSelection(other: SearchForm): Boolean =
    selected != null && selected.istatCode == other.selected?.istatCode && fuel == other.fuel && mode == other.mode
