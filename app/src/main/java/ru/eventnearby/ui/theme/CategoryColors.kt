package ru.eventnearby.ui.theme

import androidx.compose.ui.graphics.Color

object CategoryColors {

    val other = Color(0xFF0E7C66)
    val food = Color(0xFFC98A0B)
    val event = Color(0xFF2F6690)
    val market = Color(0xFFC2542B)
    val warning = Color(0xFFB3261E)
    val road = Color(0xFF4A5A63)

    /**
     * Значение color_hex из базы → цвет Compose.
     * Принимает "#2F6690", "2F6690", "#FF2F6690".
     */
    fun byHex(hex: String?): Color {
        val cleaned = hex?.trim()?.removePrefix("#").orEmpty()
        return when (cleaned.length) {
            6 -> runCatching { Color(("FF$cleaned").toLong(16)) }.getOrElse { other }
            8 -> runCatching { Color(cleaned.toLong(16)) }.getOrElse { other }
            else -> other
        }
    }

    /**
     * Запасной путь, когда hex не пришёл.
     * Ключи — slug'и из колонки icon_name.
     */
    fun byIconName(iconName: String?): Color = when (iconName?.lowercase()?.trim()) {
        "food" -> food
        "event" -> event
        "market" -> market
        "warning" -> warning
        "road" -> road
        else -> other
    }

    /** Крайний случай: только русское название категории. */
    fun byName(name: String?): Color {
        val key = name?.lowercase()?.trim().orEmpty()
        return when {
            key.contains("дорог") || key.contains("городск") -> road
            key.contains("происшеств") -> warning
            key.contains("ярмарк") || key.contains("распродаж") -> market
            key.contains("мероприят") -> event
            key.contains("угощ") || key.contains("еда") || key.contains("еды") ||
                    key.contains("еду") || key.contains("кухн") -> food
            else -> other
        }
    }
}