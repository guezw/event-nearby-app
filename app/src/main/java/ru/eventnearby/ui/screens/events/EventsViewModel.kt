package ru.eventnearby.ui.screens.events

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.eventnearby.data.dto.CategoryDto
import ru.eventnearby.data.dto.EventDto
import ru.eventnearby.data.repository.EventRepository

data class EventsUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val events: List<EventDto> = emptyList(),
    val categories: List<CategoryDto> = emptyList(),
    val selectedCategories: Set<Int> = emptySet(),
    val radiusKm: Double = 5.0,
    val query: String = "",
    val hasLocation: Boolean = false
)

class EventsViewModel(private val repository: EventRepository) : ViewModel() {

    private val _state = MutableStateFlow(EventsUiState())
    val state: StateFlow<EventsUiState> = _state.asStateFlow()

    private var latitude: Double? = null
    private var longitude: Double? = null
    private var categoriesLoaded = false
    private var requestSeq = 0

    fun setUserLocation(location: Pair<Double, Double>?) {
        if (location == null) return
        if (location.first == latitude && location.second == longitude) return
        latitude = location.first
        longitude = location.second
        _state.update { it.copy(hasLocation = true) }
        refresh()
    }

    fun refresh() {
        val seq = ++requestSeq

        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }

            if (!categoriesLoaded) {
                repository.categories().onSuccess { list ->
                    categoriesLoaded = true
                    _state.update { it.copy(categories = list) }
                }
            }

            val current = _state.value
            repository.events(
                latitude = latitude,
                longitude = longitude,
                radiusKm = current.radiusKm,
                categoryIds = current.selectedCategories.toList(),
                query = current.query
            )
                .onSuccess { list ->
                    if (seq == requestSeq) {
                        _state.update {
                            it.copy(loading = false, error = null, events = list)
                        }
                    }
                }
                .onFailure { e ->
                    if (seq == requestSeq) {
                        _state.update {
                            it.copy(
                                loading = false,
                                error = e.message ?: "Не удалось загрузить события"
                            )
                        }
                    }
                }
        }
    }

    fun toggleCategory(id: Int) {
        _state.update { current ->
            val next = if (id in current.selectedCategories) {
                current.selectedCategories - id
            } else {
                current.selectedCategories + id
            }
            current.copy(selectedCategories = next)
        }
        refresh()
    }

    fun setRadius(km: Double) {
        if (km == _state.value.radiusKm) return
        _state.update { it.copy(radiusKm = km) }
        refresh()
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
    }

    fun applyQuery(query: String) {
        _state.update { it.copy(query = query) }
        refresh()
    }

    fun toggleFavorite(event: EventDto) {
        viewModelScope.launch {
            val target = !event.isFavorite
            repository.setFavorite(event.id, target).onSuccess {
                _state.update { current ->
                    current.copy(
                        events = current.events.map {
                            if (it.id == event.id) it.copy(isFavorite = target) else it
                        }
                    )
                }
            }
        }
    }

    companion object {
        fun factory(repository: EventRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                EventsViewModel(repository) as T
        }
    }
}