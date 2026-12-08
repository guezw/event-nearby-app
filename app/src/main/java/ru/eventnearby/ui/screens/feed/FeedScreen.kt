package ru.eventnearby.ui.screens.feed

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.eventnearby.ui.components.EmptyView
import ru.eventnearby.ui.components.ErrorView
import ru.eventnearby.ui.components.EventCard
import ru.eventnearby.ui.components.FeedHeader
import ru.eventnearby.ui.components.LoadingView
import ru.eventnearby.ui.screens.events.EventsViewModel
import ru.eventnearby.ui.theme.CategoryColors

@Composable
fun FeedScreen(
    viewModel: EventsViewModel,
    onOpenEvent: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    Column(modifier = modifier.fillMaxSize()) {

        FeedHeader(
            eventCount = state.events.size,
            categories = state.categories,
            selectedCategories = state.selectedCategories,
            onToggleCategory = viewModel::toggleCategory,
            onClearCategories = {
                state.selectedCategories.toList().forEach(viewModel::toggleCategory)
            },
            onOpenSearch = onOpenSearch
        )

        Box(modifier = Modifier.weight(1f)) {
            when {
                state.loading && state.events.isEmpty() -> LoadingView()

                state.error != null && state.events.isEmpty() -> ErrorView(
                    message = state.error!!,
                    onRetry = { viewModel.refresh() }
                )

                state.events.isEmpty() -> EmptyView(
                    title = if (state.selectedCategories.isEmpty())
                        "Поблизости пока ничего нет"
                    else "В этих категориях пусто",
                    hint = if (state.selectedCategories.isEmpty())
                        "Увеличьте радиус в настройках или создайте событие сами"
                    else "Снимите фильтры или выберите другую категорию"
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
                    items(state.events, key = { it.id }) { event ->
                        val color = state.categories
                            .firstOrNull { it.id == event.categoryId }
                            ?.let { CategoryColors.byHex(it.colorHex) }
                            ?: CategoryColors.byName(event.categoryName)

                        EventCard(
                            event = event,
                            categoryColor = color,
                            onClick = { onOpenEvent(event.id) },
                            onFavoriteClick = { viewModel.toggleFavorite(event) }
                        )
                    }
                }
            }
        }
    }
}