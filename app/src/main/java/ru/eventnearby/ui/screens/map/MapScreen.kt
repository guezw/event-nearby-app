package ru.eventnearby.ui.screens.map

import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import ru.eventnearby.data.dto.EventDto
import ru.eventnearby.ui.components.CategoryFilterRow
import ru.eventnearby.ui.components.ErrorView
import ru.eventnearby.ui.screens.events.EventsViewModel
import ru.eventnearby.ui.theme.CategoryColors

@Composable
fun MapScreen(
    viewModel: EventsViewModel,
    userLocation: Pair<Double, Double>?,
    locationFocusToken: Int,
    onOpenEvent: (Int) -> Unit,
    onCreateEvent: () -> Unit,
    onOpenSearch: () -> Unit,
    onRequestLocation: () -> Unit,
    focusPoint: Pair<Double, Double>? = null,
    focusToken: Int = 0,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()

    val mapViewState = remember { mutableStateOf<MapView?>(null) }
    var lastFocusToken by remember { mutableStateOf(-1) }
    var lastEventFocusToken by remember { mutableStateOf(-1) }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    Box(modifier = modifier.fillMaxSize()) {

        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(14.0)
                    controller.setCenter(GeoPoint(55.7558, 37.6173))
                    mapViewState.value = this
                }
            },
            update = { map ->
                map.overlays.removeAll { it is Marker }

                val colorById = state.categories.associate {
                    it.id to CategoryColors.byHex(it.colorHex)
                }

                state.events.forEach { event ->
                    map.overlays.add(
                        buildMarker(
                            map = map,
                            context = context,
                            event = event,
                            color = colorById[event.categoryId]?.toArgb()
                                ?: CategoryColors.other.toArgb()
                        ) { onOpenEvent(event.id) }
                    )
                }

                // Центр на пользователе
                val location = userLocation
                if (location != null && lastFocusToken != locationFocusToken) {
                    lastFocusToken = locationFocusToken
                    map.controller.setZoom(16.0)
                    map.controller.animateTo(GeoPoint(location.first, location.second))
                }

                // Центр на конкретном событии — приходит с экрана события
                val point = focusPoint
                if (point != null && lastEventFocusToken != focusToken) {
                    lastEventFocusToken = focusToken
                    map.controller.setZoom(17.0)
                    map.controller.animateTo(GeoPoint(point.first, point.second))
                }

                map.invalidate()
            }
        )

        // Фильтры категорий поверх карты
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 8.dp)
        ) {
            CategoryFilterRow(
                categories = state.categories,
                selected = state.selectedCategories,
                onToggle = viewModel::toggleCategory,
                onClear = {
                    state.selectedCategories.toList().forEach(viewModel::toggleCategory)
                },
                elevation = 3.dp
            )
        }

        // Нижний ряд действий: поиск слева, создание справа
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            MapActionButton(
                icon = Icons.Default.Search,
                contentDescription = "Поиск событий",
                onClick = onOpenSearch
            )

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SmallFloatingActionButton(
                    onClick = onRequestLocation,
                    shape = CircleShape,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Моё местоположение",
                        modifier = Modifier.size(20.dp)
                    )
                }

                MapActionButton(
                    icon = Icons.Default.Add,
                    contentDescription = "Создать событие",
                    onClick = onCreateEvent
                )
            }
        }

        val error = state.error
        if (error != null && state.events.isEmpty() && !state.loading) {
            ErrorView(
                message = error,
                onRetry = { viewModel.refresh() },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            mapViewState.value?.onDetach()
            mapViewState.value = null
        }
    }
}

@Composable
private fun MapActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 6.dp,
            pressedElevation = 10.dp,
            focusedElevation = 6.dp,
            hoveredElevation = 8.dp
        ),
        modifier = Modifier.size(56.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(24.dp)
        )
    }
}

private fun buildMarker(
    map: MapView,
    context: Context,
    event: EventDto,
    color: Int,
    onClick: () -> Unit
): Marker = Marker(map).apply {
    position = GeoPoint(event.latitude, event.longitude)
    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
    icon = dotDrawable(context, color)
    title = event.title
    relatedObject = event.id
    setOnMarkerClickListener { _, _ ->
        onClick()
        true
    }
}

private fun dotDrawable(context: Context, color: Int): Drawable {
    val density = context.resources.displayMetrics.density
    val size = (16 * density).toInt().coerceAtLeast(16)
    val stroke = (2 * density).toInt().coerceAtLeast(1)

    return GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
        setStroke(stroke, android.graphics.Color.WHITE)
        setSize(size, size)
        setBounds(0, 0, size, size)
    }
}