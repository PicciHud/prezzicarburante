package com.dado.prezzicarburante.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dado.prezzicarburante.data.map.MapNoticeRepository
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal enum class MapDecision {
    Loading, Ask, Session, Remembered, Saving, ReadError, WriteError, ResetError;

    val accepted get() = this == Session || this == Remembered
    val busy get() = this == Loading || this == Saving
}

internal class MapNoticeViewModel(private val repository: MapNoticeRepository) : ViewModel() {
    private val decision = MutableStateFlow(MapDecision.Loading)
    val state = decision.asStateFlow()

    init {
        viewModelScope.launch {
            decision.value = try {
                if (repository.remembered()) MapDecision.Remembered else MapDecision.Ask
            } catch (_: IOException) {
                MapDecision.ReadError
            }
        }
    }

    fun acceptSession() {
        if (!decision.value.busy) decision.value = MapDecision.Session
    }

    fun remember() = save(true)

    fun reset() {
        if (decision.value == MapDecision.Session) decision.value = MapDecision.Ask else save(false)
    }

    private fun save(remember: Boolean) {
        if (decision.value.busy) return
        decision.value = MapDecision.Saving
        viewModelScope.launch {
            decision.value = try {
                repository.remember(remember)
                if (remember) MapDecision.Remembered else MapDecision.Ask
            } catch (_: IOException) {
                if (remember) MapDecision.WriteError else MapDecision.ResetError
            }
        }
    }
}
