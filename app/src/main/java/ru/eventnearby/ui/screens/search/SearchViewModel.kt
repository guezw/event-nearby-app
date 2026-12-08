package ru.eventnearby.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.eventnearby.data.dto.CategoryDto
import ru.eventnearby.data.dto.EventDto
import ru.eventnearby.data.dto.SearchHistoryDto
import ru.eventnearby.data.repository.EventRepository

data class SearchUiState(
    val query: String = "",
    val history: List<SearchHistoryDto> = emptyList(),
    val results: List<EventDto> = emptyList(),
    val categories: List<CategoryDto> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val hasSearched: Boolean = false
)

class SearchViewModel(private val repository: EventRepository) : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private var categoriesLoaded = false
    private var debounceJob: Job? = null

    fun loadInitialData() {
        viewModelScope.launch {
            if (!categoriesLoaded) {
                repository.categories().onSuccess { list ->
                    categoriesLoaded = true
                    _state.update { it.copy(categories = list) }
                }
            }
            repository.searchHistory().onSuccess { list ->
                _state.update { it.copy(history = list) }
            }
        }
    }

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value) }
        debounceJob?.cancel()

        val trimmed = value.trim()
        if (trimmed.length < 2) {
            debounceJob = null
            _state.update {
                it.copy(
                    hasSearched = false,
                    results = emptyList(),
                    error = null,
                    loading = false
                )
            }
            return
        }

        // Полсекунды тишины: не бомбим сервер на каждой букве
        debounceJob = viewModelScope.launch {
            delay(500)
            performSearch(trimmed)
        }
    }

    fun submit() {
        val trimmed = _state.value.query.trim()
        if (trimmed.length < 2) return
        debounceJob?.cancel()
        viewModelScope.launch { performSearch(trimmed) }
    }

    fun retry() = submit()

    fun repeatQuery(query: String) {
        _state.update { it.copy(query = query) }
        debounceJob?.cancel()
        viewModelScope.launch { performSearch(query) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory().onSuccess {
                _state.update { it.copy(history = emptyList()) }
            }
        }
    }

    fun toggleFavorite(event: EventDto) {
        viewModelScope.launch {
            val target = !event.isFavorite
            repository.setFavorite(event.id, target).onSuccess {
                _state.update { current ->
                    current.copy(
                        results = current.results.map {
                            if (it.id == event.id) it.copy(isFavorite = target) else it
                        }
                    )
                }
            }
        }
    }

    private suspend fun performSearch(query: String) {
        _state.update { it.copy(loading = true, error = null, hasSearched = true) }

        repository.events(
            latitude = null,
            longitude = null,
            radiusKm = 50.0,
            categoryIds = emptyList(),
            query = query
        )
            .onSuccess { list ->
                _state.update { it.copy(loading = false, results = list, error = null) }
                repository.searchHistory().onSuccess { updated ->
                    _state.update { it.copy(history = updated) }
                }
            }
            .onFailure { e ->
                _state.update {
                    it.copy(
                        loading = false,
                        error = e.message ?: "Не удалось выполнить поиск"
                    )
                }
            }
    }

    companion object {
        fun factory(repository: EventRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SearchViewModel(repository) as T
        }
    }
}