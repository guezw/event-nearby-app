package ru.eventnearby.ui.screens.picker

import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

private const val DEFAULT_LAT = 55.7558
private const val DEFAULT_LON = 37.6173

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerScreen(
    initial: Pair<Double, Double>?,
    onBack: () -> Unit,
    onConfirm: (Double, Double) -> Unit
) {
    val context = LocalContext.current

    var picked by remember {
        mutableStateOf(
            initial?.let { GeoPoint(it.first, it.second) }
                ?: GeoPoint(DEFAULT_LAT, DEFAULT_LON)
        )
    }
    var hasPick by remember { mutableStateOf(initial != null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Отметить на карте", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {

            Box(modifier = Modifier.weight(1f)) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        MapView(ctx).apply {
                            setTileSource(TileSourceFactory.MAPNIK)
                            setMultiTouchControls(true)
                            controller.setZoom(16.0)
                            controller.setCenter(picked)

                            overlays.add(
                                MapEventsOverlay(object : MapEventsReceiver {
                                    override fun singleTapConfirmedHelper(point: GeoPoint?): Boolean {
                                        point ?: return false
                                        picked = point
                                        hasPick = true
                                        return true
                                    }

                                    override fun longPressHelper(point: GeoPoint?): Boolean = false
                                })
                            )

                            val marker = Marker(this).apply {
                                position = picked
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                icon = pinDrawable(ctx)
                                title = "Новое событие"

                                setOnMarkerClickListener { _, _ -> false }
                            }
                            overlays.add(marker)
                        }
                    },
                    update = { map ->
                        val marker = map.overlays.filterIsInstance<Marker>().firstOrNull()
                        if (marker != null && marker.position != picked) {
                            marker.position = picked
                            map.invalidate()
                        }
                    }
                )

                Surface(
                    modifier = Modifier
                        .align(androidx.compose.ui.Alignment.TopCenter)
                        .padding(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = "Коснитесь карты, чтобы поставить метку",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (hasPick) {
                        String.format("Широта %.6f · Долгота %.6f", picked.latitude, picked.longitude)
                    } else {
                        "Метка не поставлена"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = { onConfirm(picked.latitude, picked.longitude) },
                    enabled = hasPick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Готово")
                }
            }
        }
    }
}

private fun pinDrawable(context: Context): Drawable {
    val density = context.resources.displayMetrics.density
    val size = (20 * density).toInt().coerceAtLeast(20)

    return GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(android.graphics.Color.parseColor("#5B4B8A"))
        setStroke((3 * density).toInt().coerceAtLeast(1), android.graphics.Color.WHITE)
        setSize(size, size)
        setBounds(0, 0, size, size)
    }
}