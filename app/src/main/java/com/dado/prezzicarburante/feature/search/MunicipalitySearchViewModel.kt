package com.dado.prezzicarburante.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dado.prezzicarburante.data.mimit.OspzMunicipalitySearch
import com.dado.prezzicarburante.data.mimit.OspzStation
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

internal data class SearchForm(
    val regionId: Int? = null,
    val province: String = "",
    val town: String = "",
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

    fun changeRegion(id: Int) = edit(form.value.copy(regionId = id))
    fun changeProvince(value: String) = edit(form.value.copy(province = value.uppercase(Locale.ROOT)))
    fun changeTown(value: String) = edit(form.value.copy(town = value))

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
                    val stations = source.search(region, query.province, query.town.trim(), "1-x")
                        .map { station -> station.copy(fuels = station.fuels.filter { it.fuelId == 1L }) }
                        .sortedWith(compareBy(nullsLast()) { station: OspzStation ->
                            station.fuels.mapNotNull { it.price?.value }.minOrNull()
                        })
                    SearchResult.Ready(stations)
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
