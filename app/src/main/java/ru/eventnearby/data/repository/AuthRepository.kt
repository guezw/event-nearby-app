package ru.eventnearby.data.repository

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.utils.EmptyContent.contentType
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import ru.eventnearby.data.api.errorMessage
import ru.eventnearby.data.api.ApiException
import ru.eventnearby.data.dto.AuthResponse
import ru.eventnearby.data.dto.AvatarRequest
import ru.eventnearby.data.dto.LoginRequest
import ru.eventnearby.data.dto.RegisterRequest
import ru.eventnearby.data.dto.UpdateProfileRequest
import ru.eventnearby.data.dto.UserDto
import ru.eventnearby.data.local.TokenStore

class AuthRepository(
    private val http: HttpClient,
    private val tokenStore: TokenStore
) {

    suspend fun login(email: String, password: String): Result<UserDto> = runCatching {
        val response = http.post("auth/login") {
            setBody(LoginRequest(email.trim().lowercase(), password))
        }
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())

        val body = response.body<AuthResponse>()
        tokenStore.save(body.token, body.user.role)
        body.user
    }

    suspend fun register(
        email: String,
        displayName: String,
        password: String
    ): Result<UserDto> = runCatching {
        val response = http.post("auth/register") {
            setBody(RegisterRequest(email.trim().lowercase(), displayName.trim(), password))
        }
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())

        val body = response.body<AuthResponse>()
        tokenStore.save(body.token, body.user.role)
        body.user
    }

    suspend fun me(): Result<UserDto> = runCatching {
        val response = http.get("auth/me")
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
        response.body<UserDto>()
    }

    suspend fun updateProfile(
        displayName: String? = null,
        password: String? = null
    ): Result<UserDto> = runCatching {
        val response = http.patch("auth/me") {
            setBody(UpdateProfileRequest(displayName, password))
        }
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
        response.body<UserDto>()
    }

    suspend fun logout() {
        tokenStore.clear()
    }
    suspend fun updateAvatar(base64: String): Result<UserDto> = runCatching {
        val response = http.patch("auth/me/avatar") {
            contentType(ContentType.Application.Json)
            setBody(AvatarRequest(base64))
        }
        if (!response.status.isSuccess()) throw ApiException(response.errorMessage())
        response.body()
    }
}