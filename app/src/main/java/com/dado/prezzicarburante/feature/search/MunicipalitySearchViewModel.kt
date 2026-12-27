package com.dado.prezzicarburante.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dado.prezzicarburante.data.cache.LastSearch
import com.dado.prezzicarburante.data.cache.LastSearchRepository
import com.dado.prezzicarburante.data.cache.SavedSearch
import com.dado.prezzicarburante.data.mimit.OspzMunicipalitySearch
import com.dado.prezzicarburante.data.mimit.OspzStation
import com.dado.prezzicarburante.data.mimit.OspzStationDetail
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.municipality.MimitTown
import com.dado.prezzicarburante.data.municipality.Municipality
import com.dado.prezzicarburante.data.municipality.MunicipalityBoundary
import com.dado.prezzicarburante.data.municipality.MunicipalityCatalogue
import com.dado.prezzicarburante.data.settings.AppSettings
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class SearchStatus {
    Restoring, Idle, Loading, NetworkError, InvalidResponse, CacheReadError, CacheWriteError,
    BoundaryError, UnresolvedSnapshot, HistoryUnavailable,
}

internal val OspzStation.directionsLocation: StationCoordinates?
    get() = location?.takeUnless { it.latitude == 0.0 && it.longitude == 0.0 }

internal sealed interface StationDetailState {
    val station: OspzStation
    class Local(override val station: OspzStation) : StationDetailState
    data class Loading(override val station: OspzStation) : StationDetailState
    data class Ready(
        override val station: OspzStation,
        val searchStation: OspzStation,
        val expanded: Boolean = true,
    ) : StationDetailState
    class Failed(override val station: OspzStation, val networkError: Boolean) : StationDetailState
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
    val exclusions: MunicipalityExclusions? = null,
    val municipalityCentre: StationCoordinates? = null,
    val savedAt: Instant? = null,
    val fuelEdited: Boolean = false,
    val modeEdited: Boolean = false,
) {
    val allExcluded: Boolean
        get() = stations?.isEmpty() == true && exclusions != null

    val canSearch: Boolean
        get() = selected != null

    fun withDefaults(defaults: SearchDefaults): SearchForm {
        val nextFuel = if (fuelEdited) fuel else defaults.fuel
        return copy(fuel = nextFuel, mode = if (modeEdited) mode else defaults.modeFor(nextFuel))
    }
}

internal class MunicipalitySearchViewModel(
    private val cache: LastSearchRepository,
    private val loadCatalogue: () -> MunicipalityCatalogue,
    private val loadBoundary: (String) -> MunicipalityBoundary,
    private val source: OspzMunicipalitySearch = OspzMunicipalitySearch(),
    private val stationSource: OspzStationDetail = OspzStationDetail(),
    private val centreForMap: ((MunicipalityBoundary) -> StationCoordinates?)? = null,
) : ViewModel() {
    private val form = MutableStateFlow(SearchForm(status = SearchStatus.Restoring))
    val state = form.asStateFlow()
    private var request: Job? = null

    private var catalogue: MunicipalityCatalogue? = null
    private var historyAvailable: Boolean? = null
    private var lastSaved: SearchForm? = null
    private var defaults = AppSettings().searchDefaults()
    private val preferredTown = MutableStateFlow<Municipality?>(null)
    val defaultMunicipality = preferredTown.asStateFlow()

    private fun resolveDefaultMunicipality() {
        preferredTown.value = defaults.defaultMunicipalityIstatCode?.let { catalogue?.findByIstatCode(it) }
    }

    private fun SearchForm.withInitialDefaults(): SearchForm {
        val initial = withDefaults(defaults)
        val place = preferredTown.value ?: return initial
        return initial.copy(town = place.officialName, selected = place)
    }

    private val detailState = MutableStateFlow<StationDetailState?>(null)
    val detail = detailState.asStateFlow()
    private var detailRequest: Job? = null

    init {
        viewModelScope.launch {
            cache.savedCriteria.collect { criteria ->
                if (criteria?.radiusKm != null) {
                    // Keep the list available on Back, but it no longer occupies the saved slot.
                    lastSaved = null
                    form.value = form.value.copy(savedAt = null)
                }
            }
        }
    }

    fun applyConfirmedDefaults(value: SearchDefaults, nearby: NearbySearchViewModel) {
        // A retry can reveal existing preferences after the user has started a draft.
        val recovering = historyAvailable == false
        setHistoryAvailable(true, nearby)
        updateDefaults(value, recovering)
        nearby.updateDefaults(value, recovering)
    }

    // Start only after the first settings result. A retry may restore an untouched form once.
    fun setHistoryAvailable(available: Boolean, nearby: NearbySearchViewModel? = null) {
        val first = historyAvailable == null
        historyAvailable = available
        if (!first) {
            val current = form.value
            if (!available || current.status != SearchStatus.HistoryUnavailable) return
            val nearbyOpen = nearby != null && nearby.state.value.status != NearbyStatus.Hidden
            if (current.fuelEdited || current.modeEdited || nearbyOpen) {
                form.value = current.copy(status = SearchStatus.Idle)
                return
            }
            form.value = current.copy(status = SearchStatus.Restoring)
        }
        viewModelScope.launch {
            if (first) {
                catalogue = try {
                    withContext(Dispatchers.IO) { loadCatalogue() }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
            }
            resolveDefaultMunicipality()
            val restored = restoreSearch(nearby)
            // An empty saved list is still a result.
            val initial = if (restored.selected == null && restored.legacyTown == null) {
                restored.withInitialDefaults()
            } else restored
            form.value = initial.copy(catalogueUnavailable = catalogue == null)
        }
    }

    private suspend fun restoreSearch(nearby: NearbySearchViewModel?): SearchForm {
        if (historyAvailable != true) return SearchForm(status = SearchStatus.HistoryUnavailable)
        return try {
            val saved = withContext(Dispatchers.IO) { cache.read() } ?: return SearchForm()
            // Check history access again after preparing either result off the main thread.
            if (saved.criteria.radiusKm != null) {
                val restored = withContext(Dispatchers.Default) { saved.toNearbyForm() }
                if (historyAvailable != true) return SearchForm(status = SearchStatus.HistoryUnavailable)
                nearby?.restore(restored)
                SearchForm()
            } else {
                val town = withContext(Dispatchers.IO) { saved.toForm() }
                if (historyAvailable != true) return SearchForm(status = SearchStatus.HistoryUnavailable)
                if (town.savedAt != null) lastSaved = town
                town
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            SearchForm(status = SearchStatus.CacheReadError)
        }
    }

    suspend fun resetSearches(value: SearchDefaults, nearby: NearbySearchViewModel) {
        // A cold start may still be restoring either form. Drain old writes before clearing Room.
        state.first { it.status != SearchStatus.Restoring }
        closeStation()
        request?.cancelAndJoin()
        nearby.reset(value)
        defaults = value
        resolveDefaultMunicipality()
        lastSaved = null
        form.value = SearchForm(catalogueUnavailable = catalogue == null).withInitialDefaults()
        cache.clear()
    }

    fun updateDefaults(value: SearchDefaults, preserveDraft: Boolean = false) {
        val previous = defaults
        defaults = value
        resolveDefaultMunicipality()
        val current = form.value
        val editable = current.status == SearchStatus.Idle || current.status == SearchStatus.CacheReadError
        if (!editable || current.stations != null || previous == value) return
        if (preserveDraft) {
            form.value = current.withDefaults(value)
            return
        }
        val fuelChanged = previous.fuel != value.fuel
        val fuel = if (fuelChanged) value.fuel else current.fuel
        val mode = value.changedMode(previous, current.fuel, fuel)
        form.value = current.copy(
            fuel = fuel, mode = mode ?: current.mode,
            fuelEdited = current.fuelEdited && !fuelChanged,
            modeEdited = current.modeEdited && mode == null,
        )
    }

    private suspend fun SavedSearch.toForm(): SearchForm {
        val regionId = requireNotNull(criteria.regionId)
        val province = requireNotNull(criteria.province)
        val town = requireNotNull(criteria.town)
        val selected = if (criteria.istatCode != null) {
            catalogue?.findByIstatCode(criteria.istatCode)
        } else {
            catalogue?.singleTownForSnapshot(regionId, province, town)
        }
        val query = SearchForm(
            town = selected?.officialName ?: town,
            selected = selected,
            legacyTown = if (selected == null) MimitTown(regionId, province, town) else null,
            fuel = SearchFuel.entries.single { it.portalId == criteria.fuelId },
            mode = ServiceMode.entries.single { it.code == criteria.modeCode },
        )
        if (selected == null) return query.copy(status = SearchStatus.UnresolvedSnapshot)
        val checked = query.withCheckedStations(stations, centreForMap, loadBoundary)
        return if (checked.stations == null) checked else checked.copy(savedAt = Instant.ofEpochMilli(criteria.fetchedAt))
    }

    fun openStation(selection: OspzStation) {
        detailRequest?.cancel()
        detailRequest = null
        detailState.value = StationDetailState.Local(selection)
    }

    fun loadStationDetail(displayed: StationDetailState) {
        // Accept a tap only once, even if the same station is reopened or a retry fails immediately.
        if (detailState.value !== displayed) return
        if (displayed !is StationDetailState.Local && displayed !is StationDetailState.Failed) return
        val selection = displayed.station
        val loading = StationDetailState.Loading(selection)
        detailState.value = loading
        detailRequest = viewModelScope.launch {
            val result = try {
                val station = withContext(Dispatchers.IO) { stationSource.load(selection.id) }
                StationDetailState.Ready(
                    station = station.copy(location = station.directionsLocation ?: selection.directionsLocation),
                    searchStation = selection,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: IOException) {
                StationDetailState.Failed(selection, networkError = true)
            } catch (_: Exception) {
                StationDetailState.Failed(selection, networkError = false)
            }
            if (detailState.value === loading) detailState.value = result
        }
    }

    fun toggleStationOffers(displayed: StationDetailState.Ready) {
        if (detailState.value === displayed) {
            detailState.value = displayed.copy(expanded = !displayed.expanded)
        }
    }

    fun closeStation() {
        detailRequest?.cancel()
        detailRequest = null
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

    fun useDefaultMunicipality() {
        val place = preferredTown.value ?: return
        val current = form.value
        if (current.status == SearchStatus.Restoring || current.status == SearchStatus.Loading ||
            current.selected?.istatCode == place.istatCode) return
        edit(current.copy(town = place.officialName, selected = place, suggestions = null, legacyTown = null))
    }

    fun changeFuel(value: SearchFuel) {
        val current = form.value
        if (value == current.fuel) {
            form.value = current.copy(fuelEdited = true)
            return
        }
        edit(current.copy(
            fuel = value,
            fuelEdited = true,
            mode = defaults.modeAfterSwitch(current.fuel, value, current.mode),
            modeEdited = current.modeEdited && current.fuel != SearchFuel.Lpg && value != SearchFuel.Lpg,
        ))
    }

    fun changeMode(value: ServiceMode) {
        val current = form.value
        val next = current.copy(mode = value, modeEdited = true)
        if (value != current.mode) edit(next) else form.value = next
    }

    private fun edit(next: SearchForm) {
        request?.cancel()
        val saved = lastSaved?.takeIf { historyAvailable == true && it.matchesSelection(next) }
        form.value = next.copy(
            status = SearchStatus.Idle, stations = saved?.stations,
            exclusions = saved?.exclusions, savedAt = saved?.savedAt, municipalityCentre = saved?.municipalityCentre,
        )
    }

    fun search() {
        val query = form.value.copy(fuelEdited = false, modeEdited = false)
        val code = query.selected?.istatCode ?: return
        val municipality = catalogue?.findByIstatCode(code) ?: return
        if (query.status == SearchStatus.Loading) return
        form.value = query.copy(status = SearchStatus.Loading)
        request = viewModelScope.launch {
            val result = try {
                withContext(Dispatchers.IO) {
                    val response = source.search(municipality, query.fuel.queryCode(query.mode))
                    val candidates = query.fuel.matchingStations(response, query.mode)
                    query.withCheckedStations(candidates, centreForMap, loadBoundary)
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

            val stations = result.stations
            if (stations == null || result.allExcluded) {
                form.value = result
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
                result.copy(savedAt = Instant.ofEpochMilli(criteria.fetchedAt))
                    .also { lastSaved = it.copy(exclusions = null) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                result.copy(status = SearchStatus.CacheWriteError)
            }
        }
    }

    private suspend fun showSearchError(query: SearchForm, status: SearchStatus) {
        if (historyAvailable != true) {
            form.value = query.copy(status = status)
            return
        }
        val saved = try {
            withContext(Dispatchers.IO) { cache.read()?.takeIf { it.criteria.radiusKm == null }?.toForm() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        form.value = when {
            historyAvailable != true || saved == null || !saved.matchesSelection(query) -> query.copy(status = status)
            saved.status == SearchStatus.BoundaryError -> saved
            else -> query.copy(
                status = status, stations = saved.stations, exclusions = saved.exclusions, savedAt = saved.savedAt,
                municipalityCentre = saved.municipalityCentre,
            )
        }
    }
}

private fun SearchForm.matchesSelection(other: SearchForm): Boolean =
    selected != null && selected.istatCode == other.selected?.istatCode && fuel == other.fuel && mode == other.mode
