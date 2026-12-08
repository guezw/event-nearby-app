package ru.eventnearby.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddRoad
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.graphics.vector.ImageVector

object CategoryIcons {

    /** Основной путь: slug из колонки icon_name. */
    fun byIconName(iconName: String?): ImageVector = when (iconName?.lowercase()?.trim()) {
        "food" -> Icons.Default.Restaurant
        "event" -> Icons.Default.Celebration
        "market" -> Icons.Default.Storefront
        "warning" -> Icons.Default.Warning
        "road" -> Icons.Default.AddRoad
        else -> Icons.Default.Place
    }

    /**
     * Запасной путь: у EventDto есть только categoryName.
     * Проверки идут от узких к общим, чтобы «среда» не попала в «еду».
     */
    fun byName(name: String?): ImageVector {
        val key = name?.lowercase()?.trim().orEmpty()
        return when {
            key.isEmpty() -> Icons.Default.Place
            key.contains("дорог") || key.contains("городск") -> Icons.Default.AddRoad
            key.contains("происшеств") -> Icons.Default.Warning
            key.contains("ярмарк") || key.contains("распродаж") -> Icons.Default.Storefront
            key.contains("мероприят") -> Icons.Default.Celebration
            key.contains("угощ") || key.contains("еда") || key.contains("еды") ||
                    key.contains("еду") || key.contains("кухн") -> Icons.Default.Restaurant
            else -> Icons.Default.Place
        }
    }
}