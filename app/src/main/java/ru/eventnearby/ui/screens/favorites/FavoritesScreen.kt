package ru.eventnearby.ui.screens.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HeartBroken
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.eventnearby.data.dto.CategoryDto
import ru.eventnearby.data.dto.EventDto
import ru.eventnearby.data.repository.EventRepository
import ru.eventnearby.ui.components.ConfirmDialog
import ru.eventnearby.ui.components.EmptyView
import ru.eventnearby.ui.components.ErrorView
import ru.eventnearby.ui.components.EventCard
import ru.eventnearby.ui.components.LoadingView
import ru.eventnearby.ui.theme.CategoryColors

data class FavoritesUiState(
    val loading: Boolean = true,
    val error: String? = null,
    val items: List<EventDto> = emptyList(),
    val categories: List<CategoryDto> = emptyList()
)

class FavoritesViewModel(private val repository: EventRepository) : ViewModel() {

    private val _state = MutableStateFlow(FavoritesUiState())
    val state: StateFlow<FavoritesUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }

            val categories = repository.categories().getOrDefault(_state.value.categories)
            repository.favorites()
                .onSuccess { list ->
                    _state.update {
                        it.copy(
                            loading = false,
                            items = list,
                            categories = categories,
                            error = null
                        )
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(
                            loading = false,
                            error = e.message ?: "Не удалось загрузить избранное"
                        )
                    }
                }
        }
    }

    fun remove(event: EventDto) {
        viewModelScope.launch {
            repository.setFavorite(event.id, false).onSuccess {
                _state.update { current ->
                    current.copy(items = current.items.filterNot { it.id == event.id })
                }
            }
        }
    }

    companion object {
        fun factory(repository: EventRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                FavoritesViewModel(repository) as T
        }
    }
}

@Composable
fun FavoritesScreen(
    viewModel: FavoritesViewModel,
    onOpenEvent: (Int) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pendingRemoval by remember { mutableStateOf<EventDto?>(null) }

    LaunchedEffect(Unit) { viewModel.load() }

    val lifecycleOwner = LocalLifecycleOwner.current
    var firstResume by remember { mutableStateOf(true) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (firstResume) firstResume = false else viewModel.load()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(modifier = Modifier.fillMaxSize()) {

        FavoritesHeader(count = state.items.size)

        Box(modifier = Modifier.weight(1f)) {
            when {
                state.loading && state.items.isEmpty() -> LoadingView()

                state.error != null && state.items.isEmpty() -> ErrorView(
                    message = state.error!!,
                    onRetry = { viewModel.load() }
                )

                state.items.isEmpty() -> EmptyView(
                    title = "В избранном пусто",
                    hint = "Откройте событие и нажмите на сердечко — оно появится здесь"
                )

                else -> LazyColumn(
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 4.dp,
                        bottom = 20.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.items, key = { it.id }) { event ->
                        val color = state.categories
                            .firstOrNull { it.id == event.categoryId }
                            ?.let { CategoryColors.byHex(it.colorHex) }
                            ?: CategoryColors.byName(event.categoryName)

                        EventCard(
                            event = event,
                            categoryColor = color,
                            onClick = { onOpenEvent(event.id) },
                            onFavoriteClick = { pendingRemoval = event }
                        )
                    }
                }
            }
        }
    }

    pendingRemoval?.let { event ->
        ConfirmDialog(
            icon = Icons.Default.HeartBroken,
            title = "Убрать из избранного?",
            message = "«${event.title}» исчезнет из этого списка. " +
                    "Само событие останется на карте и в ленте.",
            confirmText = "Убрать",
            onConfirm = {
                viewModel.remove(event)
                pendingRemoval = null
            },
            onDismiss = { pendingRemoval = null }
        )
    }
}

@Composable
private fun FavoritesHeader(count: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 14.dp)
    ) {
        Text(
            text = "Избранное",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = if (count == 0) "Сохранённые события появятся здесь"
            else "$count ${eventWord(count)}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun eventWord(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    return when {
        mod100 in 11..14 -> "событий"
        mod10 == 1 -> "событие"
        mod10 in 2..4 -> "события"
        else -> "событий"
    }
}