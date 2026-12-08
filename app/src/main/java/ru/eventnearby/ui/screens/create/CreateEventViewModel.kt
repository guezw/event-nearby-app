package ru.eventnearby.ui.screens.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.eventnearby.data.dto.CategoryDto
import ru.eventnearby.data.dto.CreateEventRequest
import ru.eventnearby.data.dto.EventDto
import ru.eventnearby.data.repository.EventRepository
import java.time.Instant
import java.time.temporal.ChronoUnit

data class CreateEventUiState(
    val title: String = "",
    val description: String = "",
    val categoryId: Int? = null,
    val hours: Int = 3,
    val latitude: String = "",
    val longitude: String = "",
    val categories: List<CategoryDto> = emptyList(),
    val submitting: Boolean = false,
    val error: String? = null
) {
    val hasLocation: Boolean
        get() = latitude.isNotBlank() && longitude.isNotBlank()
}

class CreateEventViewModel(private val repository: EventRepository) : ViewModel() {

    private val _state = MutableStateFlow(CreateEventUiState())
    val state: StateFlow<CreateEventUiState> = _state.asStateFlow()

    private val _created = MutableSharedFlow<EventDto>()
    val created: SharedFlow<EventDto> = _created.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.categories().onSuccess { list ->
                _state.update {
                    it.copy(
                        categories = list,
                        categoryId = it.categoryId ?: list.firstOrNull()?.id
                    )
                }
            }
        }
    }

    fun setTitle(value: String) = _state.update { it.copy(title = value, error = null) }
    fun setDescription(value: String) = _state.update { it.copy(description = value, error = null) }
    fun setCategory(id: Int) = _state.update { it.copy(categoryId = id, error = null) }
    fun setHours(hours: Int) = _state.update { it.copy(hours = hours, error = null) }

    fun useCurrentLocation(lat: Double, lon: Double) {
        _state.update {
            it.copy(
                latitude = String.format("%.6f", lat),
                longitude = String.format("%.6f", lon),
                error = null
            )
        }
    }

    fun clearLocation() = _state.update {
        it.copy(latitude = "", longitude = "", error = null)
    }

    fun submit() {
        val current = _state.value
        if (current.submitting) return

        val title = current.title.trim()
        val description = current.description.trim()
        val lat = current.latitude.replace(',', '.').toDoubleOrNull()
        val lon = current.longitude.replace(',', '.').toDoubleOrNull()

        val error = when {
            title.length < 3 -> "Заголовок должен быть не короче 3 символов"
            description.isBlank() -> "Добавьте описание"
            current.categoryId == null -> "Выберите категорию"
            lat == null || lon == null -> "Отметьте место — нажмите «Я здесь» или выберите на карте"
            lat !in -90.0..90.0 || lon !in -180.0..180.0 -> "Координаты вне допустимого диапазона"
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(error = error) }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(submitting = true, error = null) }

            val request = CreateEventRequest(
                title = title,
                description = description,
                categoryId = current.categoryId!!,
                latitude = lat!!,
                longitude = lon!!,
                expiresAt = Instant.now().plus(current.hours.toLong(), ChronoUnit.HOURS).toString()
            )

            repository.create(request)
                .onSuccess {
                    _state.update { it.copy(submitting = false) }
                    _created.emit(it)
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            submitting = false,
                            error = e.message ?: "Не удалось создать событие"
                        )
                    }
                }
        }
    }

    companion object {
        fun factory(repository: EventRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                CreateEventViewModel(repository) as T
        }
    }
}