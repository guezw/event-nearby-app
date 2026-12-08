package ru.eventnearby.data.api

import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import ru.eventnearby.data.dto.ErrorResponse

class ApiException(message: String) : RuntimeException(message)

suspend fun HttpResponse.errorMessage(): String =
    runCatching { body<ErrorResponse>().message }
        .getOrElse { "Ошибка соединения (код ${status.value})" }