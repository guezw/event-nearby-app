package ru.eventnearby.ui.screens.event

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
import ru.eventnearby.data.dto.CommentDto
import ru.eventnearby.data.dto.EventDto
import ru.eventnearby.data.repository.EventRepository

data class EventDetailsUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val event: EventDto? = null,
    val comments: List<CommentDto> = emptyList(),
    val sending: Boolean = false,
    val actionError: String? = null
)

class EventDetailsViewModel(
    private val repository: EventRepository,
    private val eventId: Int
) : ViewModel() {

    private val _state = MutableStateFlow(EventDetailsUiState())
    val state: StateFlow<EventDetailsUiState> = _state.asStateFlow()

    private val _deleted = MutableSharedFlow<Unit>()
    val deleted: SharedFlow<Unit> = _deleted.asSharedFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }

            val eventResult = repository.event(eventId)
            if (eventResult.isFailure) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = eventResult.exceptionOrNull()?.message ?: "Событие недоступно"
                    )
                }
                return@launch
            }

            val comments = repository.comments(eventId).getOrDefault(emptyList())
            _state.update {
                it.copy(
                    loading = false,
                    error = null,
                    event = eventResult.getOrNull(),
                    comments = comments
                )
            }
        }
    }

    fun toggleFavorite() {
        val event = _state.value.event ?: return
        viewModelScope.launch {
            val target = !event.isFavorite
            repository.setFavorite(event.id, target)
                .onSuccess {
                    _state.update { current ->
                        current.copy(event = current.event?.copy(isFavorite = target))
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(actionError = e.message ?: "Не удалось изменить избранное") }
                }
        }
    }

    fun addComment(text: String) {
        if (text.isBlank() || _state.value.sending) return
        viewModelScope.launch {
            _state.update { it.copy(sending = true, actionError = null) }
            repository.addComment(eventId, text.trim())
                .onSuccess { comment ->
                    _state.update { current ->
                        current.copy(
                            sending = false,
                            comments = current.comments + comment,
                            event = current.event?.copy(
                                commentCount = (current.event.commentCount) + 1
                            )
                        )
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(sending = false, actionError = e.message ?: "Не удалось отправить")
                    }
                }
        }
    }

    fun deleteComment(id: Int) {
        viewModelScope.launch {
            repository.deleteComment(id)
                .onSuccess {
                    _state.update { current ->
                        current.copy(
                            comments = current.comments.filterNot { it.id == id },
                            event = current.event?.copy(
                                commentCount = (current.event.commentCount - 1).coerceAtLeast(0)
                            )
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(actionError = e.message ?: "Не удалось удалить") }
                }
        }
    }

    fun deleteEvent() {
        viewModelScope.launch {
            repository.delete(eventId)
                .onSuccess { _deleted.emit(Unit) }
                .onFailure { e ->
                    _state.update { it.copy(actionError = e.message ?: "Не удалось удалить событие") }
                }
        }
    }

    fun sendReport(reason: String, comment: String?) {
        viewModelScope.launch {
            repository.report(eventId, reason, comment)
                .onSuccess {
                    _state.update { it.copy(actionError = null) }
                }
                .onFailure { e ->
                    _state.update { it.copy(actionError = e.message ?: "Не удалось отправить жалобу") }
                }
        }
    }

    fun clearActionError() {
        _state.update { it.copy(actionError = null) }
    }

    companion object {
        fun factory(repository: EventRepository, eventId: Int) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    EventDetailsViewModel(repository, eventId) as T
            }
    }
}