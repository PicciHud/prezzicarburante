package com.dado.prezzicarburante.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dado.prezzicarburante.data.cache.LastSearch
import com.dado.prezzicarburante.data.cache.LastSearchRepository
import com.dado.prezzicarburante.data.cache.SavedSearch
import com.dado.prezzicarburante.data.mimit.StationCoordinates
import com.dado.prezzicarburante.data.nearby.SearchLocation
import com.dado.prezzicarburante.data.nearby.nearbyRadiiKm
import com.dado.prezzicarburante.data.settings.AppSettings
import java.time.Instant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class NearbyStatus {
    Hidden, Idle, AwaitingPermission, ConfirmApproximate, Denied, Locating, Interrupted, Unavailable,
    Searching, Failed, Results, Restored, CacheWriteError,
}

// Deliberately omit the coordinates from generated state descriptions.
internal class SearchOrigin(val point: StationCoordinates)

internal data class NearbyForm(
    val radiusKm: Int = 10,
    val fuel: SearchFuel = SearchFuel.Petrol,
    val mode: ServiceMode = ServiceMode.Both,
    val status: NearbyStatus = NearbyStatus.Hidden,
    val orders: NearbyStationOrders? = null,
    val coverageWarning: Int? = null,
    val approximateAgeSeconds: Long? = null,
    val savedAt: Instant? = null,
    val sort: NearbySort = NearbySort.Price,
    val origin: SearchOrigin? = null,
) {
    val stationsByPrice get() = orders?.byPrice
    val stations get() = when (sort) {
        NearbySort.Price -> stationsByPrice
        NearbySort.Distance -> orders?.byDistance
    }
    val busy: Boolean get() = status == NearbyStatus.AwaitingPermission || status == NearbyStatus.ConfirmApproximate ||
        status == NearbyStatus.Locating || status == NearbyStatus.Searching
}

internal fun SavedSearch.toNearbyForm(): NearbyForm {
    val rows = stations.map { NearbyStation(it, distancesKm.getValue(it.id)) }
    return NearbyForm(
        radiusKm = requireNotNull(criteria.radiusKm),
        fuel = SearchFuel.entries.single { it.portalId == criteria.fuelId },
        mode = ServiceMode.entries.single { it.code == criteria.modeCode },
        status = NearbyStatus.Restored,
        orders = NearbyStationOrders(rows),
        savedAt = Instant.ofEpochMilli(criteria.fetchedAt),
    )
}

internal class NearbySearchViewModel(
    private val cache: LastSearchRepository,
    private val locate: suspend () -> SearchLocation?,
    private val retainOrigin: Boolean = false,
    loadSearch: () -> NearbySearch,
) : ViewModel() {
    private val search by lazy(loadSearch)
    private val form = MutableStateFlow(NearbyForm())
    val state = form.asStateFlow()
    private var request: Job? = null
    private var requestedPrecision = false
    private var acceptedApproximate = false
    private var defaults = AppSettings().searchDefaults()

    suspend fun reset(value: SearchDefaults) {
        request?.cancelAndJoin()
        defaults = value
        val visible = form.value.status != NearbyStatus.Hidden
        val fresh = newForm(NearbySort.Price)
        form.value = if (visible) fresh.copy(status = NearbyStatus.Idle) else fresh
    }

    fun updateDefaults(value: SearchDefaults, preserveDraft: Boolean = false) {
        val previous = defaults
        if (previous == value) return
        defaults = value
        val current = form.value
        if (current.status == NearbyStatus.Hidden) {
            form.value = newForm(current.sort)
        } else if (!preserveDraft && current.status == NearbyStatus.Idle && current.stationsByPrice == null) {
            val fuel = if (previous.fuel != value.fuel) value.fuel else current.fuel
            val mode = value.changedMode(previous, current.fuel, fuel)
            form.value = current.copy(fuel = fuel, mode = mode ?: current.mode)
        }
    }

    private fun newForm(sort: NearbySort) =
        NearbyForm(
            radiusKm = defaults.radiusKm, fuel = defaults.fuel,
            mode = defaults.initialMode, sort = sort,
        )

    fun restore(restored: NearbyForm) {
        form.value = restored
    }

    // Opening the form never initiates a permission request or a lookup.
    fun open(town: SearchForm) {
        val current = form.value
        if (current.status != NearbyStatus.Hidden || town.status == SearchStatus.Restoring ||
            town.status == SearchStatus.Loading) return
        val fuel = if (town.fuelEdited) town.fuel else current.fuel
        form.value = current.copy(
            status = NearbyStatus.Idle,
            fuel = fuel,
            mode = if (town.modeEdited) town.mode else defaults.modeFor(fuel),
        )
    }

    fun prepare(): Boolean {
        val current = form.value
        if (current.status == NearbyStatus.Hidden || current.busy) return false
        form.value = NearbyForm(
            current.radiusKm, current.fuel, current.mode, NearbyStatus.AwaitingPermission, sort = current.sort,
        )
        return true
    }

    fun needsPermissionRequest(preciseGranted: Boolean, approximateGranted: Boolean): Boolean {
        if (preciseGranted || (approximateGranted && requestedPrecision)) return false
        requestedPrecision = true
        return true
    }

    fun permissionResult(preciseGranted: Boolean, approximateGranted: Boolean) {
        val query = form.value
        if (query.status != NearbyStatus.AwaitingPermission) return
        when {
            preciseGranted -> startLookup(query)
            !approximateGranted -> form.value = query.copy(status = NearbyStatus.Denied)
            acceptedApproximate -> startLookup(query)
            else -> form.value = query.copy(status = NearbyStatus.ConfirmApproximate)
        }
    }

    fun continueWithApproximate() {
        val query = form.value
        if (query.status != NearbyStatus.ConfirmApproximate) return
        acceptedApproximate = true
        startLookup(query)
    }

    private fun startLookup(query: NearbyForm) {
        form.value = query.copy(status = NearbyStatus.Locating)
        request = viewModelScope.launch {
            val location = try {
                locate()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: SecurityException) {
                form.value = query.copy(status = NearbyStatus.Denied)
                return@launch
            }
            if (location == null) {
                form.value = query.copy(status = NearbyStatus.Unavailable)
                return@launch
            }
            val searching = query.copy(status = NearbyStatus.Searching, approximateAgeSeconds = location.approximateAgeSeconds)
            form.value = searching
            val result = try {
                withContext(Dispatchers.IO) {
                    search.search(location.point, query.radiusKm, query.fuel, query.mode)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                form.value = query.copy(status = NearbyStatus.Failed)
                return@launch
            }
            val results = searching.copy(
                origin = if (retainOrigin && result.stations.isNotEmpty()) SearchOrigin(location.point) else null,
                status = if (result.outcome == NearbySearchOutcome.Failed) NearbyStatus.Failed else NearbyStatus.Results,
                orders = result.orders, coverageWarning = result.coverageWarning,
            )
            if (!result.canSave) {
                form.value = results
                return@launch
            }
            val criteria = LastSearch(
                regionId = null, province = null, town = null, radiusKm = query.radiusKm,
                fuelId = query.fuel.portalId, modeCode = query.mode.code, fetchedAt = System.currentTimeMillis(),
            )
            form.value = try {
                withContext(Dispatchers.IO) {
                    cache.save(
                        criteria,
                        result.stations.map { it.station },
                        result.stations.associate { it.station.id to it.distanceKm },
                    )
                }
                results.copy(savedAt = Instant.ofEpochMilli(criteria.fetchedAt))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                results.copy(status = NearbyStatus.CacheWriteError)
            }
        }
    }

    fun changeSort(value: NearbySort) {
        val current = form.value
        if (value != current.sort && !current.stations.isNullOrEmpty()) {
            form.value = current.copy(sort = value)
        }
    }

    fun changeRadius(value: Int) {
        if (value !in nearbyRadiiKm) return
        if (value != form.value.radiusKm) edit(form.value.copy(radiusKm = value))
    }

    fun changeFuel(value: SearchFuel) {
        val current = form.value
        if (value == current.fuel) return
        edit(current.copy(fuel = value, mode = defaults.modeAfterSwitch(current.fuel, value, current.mode)))
    }

    fun changeMode(value: ServiceMode) {
        if (value != form.value.mode) edit(form.value.copy(mode = value))
    }

    private fun edit(next: NearbyForm) {
        if (next.status == NearbyStatus.Hidden) return
        request?.cancel()
        form.value = NearbyForm(next.radiusKm, next.fuel, next.mode, NearbyStatus.Idle, sort = next.sort)
    }

    fun leave() {
        request?.cancel()
        form.value = newForm(form.value.sort)
    }

    fun onListHidden() {
        // A late permission result must not start a lookup while settings are visible.
        when (form.value.status) {
            NearbyStatus.AwaitingPermission, NearbyStatus.ConfirmApproximate ->
                form.value = form.value.copy(status = NearbyStatus.Interrupted)
            else -> stopLocating()
        }
    }

    fun stopLocating() {
        if (form.value.status == NearbyStatus.Locating) {
            request?.cancel()
            form.value = form.value.copy(status = NearbyStatus.Interrupted)
        }
    }
}
