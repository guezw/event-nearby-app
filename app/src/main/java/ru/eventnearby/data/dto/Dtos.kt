package ru.eventnearby.data.dto

import kotlinx.serialization.Serializable

@Serializable
data class ErrorResponse(val message: String)

@Serializable
data class RegisterRequest(
    val email: String,
    val displayName: String,
    val password: String
)

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class UpdateProfileRequest(
    val displayName: String? = null,
    val password: String? = null
)

@Serializable
data class AvatarRequest(val avatar: String)

@Serializable
data class UserDto(
    val id: Int,
    val email: String,
    val displayName: String,
    val role: String,
    val isBlocked: Boolean,
    val createdAt: String,
    val eventCount: Int = 0,
    val avatar: String? = null,
    )

@Serializable
data class AuthResponse(val token: String, val user: UserDto)

@Serializable
data class CategoryDto(
    val id: Int,
    val name: String,
    val colorHex: String,
    val iconName: String
)

@Serializable
data class EventDto(
    val id: Int,
    val title: String,
    val description: String,
    val categoryId: Int,
    val categoryName: String,
    val latitude: Double,
    val longitude: Double,
    val status: String,
    val expiresAt: String,
    val createdAt: String,
    val authorId: Int,
    val authorName: String,
    val authorAvatar: String? = null,
    val distanceMeters: Int? = null,
    val isFavorite: Boolean = false,
    val commentCount: Int = 0
)

@Serializable
data class CreateEventRequest(
    val title: String,
    val description: String,
    val categoryId: Int,
    val latitude: Double,
    val longitude: Double,
    val expiresAt: String
)

@Serializable
data class UpdateEventRequest(
    val title: String? = null,
    val description: String? = null,
    val categoryId: Int? = null,
    val expiresAt: String? = null
)

@Serializable
data class CommentDto(
    val id: Int,
    val eventId: Int,
    val authorId: Int,
    val authorName: String,
    val text: String,
    val createdAt: String
)

@Serializable
data class CreateCommentRequest(val text: String)

@Serializable
data class CreateReportRequest(val reason: String, val comment: String? = null)

@Serializable
data class ReportDto(
    val id: Int,
    val eventId: Int,
    val eventTitle: String,
    val reporterId: Int,
    val reporterName: String,
    val reason: String,
    val comment: String? = null,
    val status: String,
    val createdAt: String
)

@Serializable
data class UpdateReportRequest(val status: String)

@Serializable
data class UpdateEventStatusRequest(val status: String, val reason: String? = null)

@Serializable
data class AdminUserDto(
    val id: Int,
    val email: String,
    val displayName: String,
    val role: String,
    val isBlocked: Boolean,
    val createdAt: String,
    val eventCount: Int,
    val reportCount: Int
)

@Serializable
data class BlockUserRequest(val blocked: Boolean)

@Serializable
data class SearchHistoryDto(val id: Int, val query: String, val createdAt: String)