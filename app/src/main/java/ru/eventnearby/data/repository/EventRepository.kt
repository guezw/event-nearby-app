package ru.eventnearby.data.repository

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.isSuccess
import ru.eventnearby.data.api.ApiException
import ru.eventnearby.data.api.errorMessage
import ru.eventnearby.data.dto.CategoryDto
import ru.eventnearby.data.dto.CommentDto
import ru.eventnearby.data.dto.CreateCommentRequest
import ru.eventnearby.data.dto.CreateEventRequest
import ru.eventnearby.data.dto.CreateReportRequest
import ru.eventnearby.data.dto.EventDto
import ru.eventnearby.data.dto.SearchHistoryDto
import ru.eventnearby.data.dto.UpdateEventRequest
import ru.eventnearby.data.dto.AdminUserDto
import ru.eventnearby.data.dto.BlockUserRequest
import ru.eventnearby.data.dto.ReportDto
import ru.eventnearby.data.dto.UpdateEventStatusRequest
import ru.eventnearby.data.dto.UpdateReportRequest


class EventRepository(private val http: HttpClient) {

    suspend fun categories(): Result<List<CategoryDto>> = runCatching {
        val response = http.get("categories")
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
        response.body()
    }

    suspend fun events(
        latitude: Double?,
        longitude: Double?,
        radiusKm: Double,
        categoryIds: List<Int>,
        query: String
    ): Result<List<EventDto>> = runCatching {
        val response = http.get("events") {
            latitude?.let { parameter("lat", it) }
            longitude?.let { parameter("lon", it) }
            parameter("radius", radiusKm)
            if (categoryIds.isNotEmpty()) parameter("categories", categoryIds.joinToString(","))
            if (query.length >= 2) parameter("q", query)
        }
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
        response.body()
    }

    suspend fun event(id: Int): Result<EventDto> = runCatching {
        val response = http.get("events/$id")
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
        response.body()
    }

    suspend fun create(request: CreateEventRequest): Result<EventDto> = runCatching {
        val response = http.post("events") { setBody(request) }
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
        response.body()
    }

    suspend fun update(id: Int, request: UpdateEventRequest): Result<EventDto> = runCatching {
        val response = http.patch("events/$id") { setBody(request) }
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
        response.body()
    }

    suspend fun delete(id: Int): Result<Unit> = runCatching {
        val response = http.delete("events/$id")
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
    }

    suspend fun setFavorite(id: Int, favorite: Boolean): Result<Unit> = runCatching {
        val response = if (favorite) http.put("events/$id/favorite") else http.delete("events/$id/favorite")
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
    }

    suspend fun favorites(): Result<List<EventDto>> = runCatching {
        val response = http.get("favorites")
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
        response.body()
    }

    suspend fun comments(id: Int): Result<List<CommentDto>> = runCatching {
        val response = http.get("events/$id/comments")
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
        response.body()
    }

    suspend fun addComment(id: Int, text: String): Result<CommentDto> = runCatching {
        val response = http.post("events/$id/comments") {
            setBody(CreateCommentRequest(text))
        }
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
        response.body()
    }

    suspend fun deleteComment(id: Int): Result<Unit> = runCatching {
        val response = http.delete("comments/$id")
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
    }

    suspend fun report(id: Int, reason: String, comment: String?): Result<Unit> = runCatching {
        val response = http.post("events/$id/report") {
            setBody(CreateReportRequest(reason, comment))
        }
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
    }

    suspend fun searchHistory(): Result<List<SearchHistoryDto>> = runCatching {
        val response = http.get("search/history")
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
        response.body()
    }

    suspend fun clearHistory(): Result<Unit> = runCatching {
        val response = http.delete("search/history")
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
    }
    suspend fun adminEvents(): Result<List<EventDto>> = runCatching {
        val response = http.get("admin/events")
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
        response.body()
    }

    suspend fun updateEventStatus(
        id: Int,
        status: String,
        reason: String? = null
    ): Result<Unit> = runCatching {
        val response = http.patch("admin/events/$id/status") {
            setBody(UpdateEventStatusRequest(status, reason))
        }
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
    }

    suspend fun adminReports(): Result<List<ReportDto>> = runCatching {
        val response = http.get("admin/reports")
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
        response.body()
    }

    suspend fun resolveReport(id: Int, status: String): Result<Unit> = runCatching {
        val response = http.patch("admin/reports/$id") {
            setBody(UpdateReportRequest(status))
        }
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
    }

    suspend fun adminUsers(): Result<List<AdminUserDto>> = runCatching {
        val response = http.get("admin/users")
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
        response.body()
    }

    suspend fun blockUser(id: Int, blocked: Boolean): Result<Unit> = runCatching {
        val response = http.patch("admin/users/$id/block") {
            setBody(BlockUserRequest(blocked))
        }
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
    }
}