package ru.eventnearby.util

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale("ru"))

fun formatDistance(meters: Int?): String = when {
    meters == null -> ""
    meters < 1000 -> "$meters м"
    else -> String.format(Locale.US, "%.1f км", meters / 1000.0)
}

fun formatTimeLeft(expiresAtIso: String): String {
    val instant = runCatching { Instant.parse(expiresAtIso) }.getOrNull() ?: return ""
    val minutes = Duration.between(Instant.now(), instant).toMinutes()

    return when {
        minutes <= 0 -> "срок истёк"
        minutes < 60 -> "ещё $minutes мин"
        minutes < 24 * 60 -> "ещё ${minutes / 60} ч"
        else -> "ещё ${minutes / (24 * 60)} дн"
    }
}

fun formatDateTime(isoString: String): String {
    val instant = runCatching { Instant.parse(isoString) }.getOrNull() ?: return isoString
    return dateFormatter.format(instant.atZone(ZoneId.systemDefault()))
}

fun statusLabel(status: String): String = when (status) {
    "ACTIVE" -> "Активно"
    "ARCHIVED" -> "В архиве"
    "HIDDEN" -> "Скрыто"
    "DELETED" -> "Удалено"
    else -> status
}

fun reasonLabel(reason: String): String = when (reason) {
    "FALSE_INFO" -> "Недостоверная информация"
    "OBSCENE" -> "Неприемлемое содержание"
    "SPAM" -> "Реклама или спам"
    "OTHER" -> "Другое"
    else -> reason
}