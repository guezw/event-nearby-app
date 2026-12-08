package ru.eventnearby

import android.content.Context
import ru.eventnearby.data.api.ApiClient
import ru.eventnearby.data.local.LocationProvider
import ru.eventnearby.data.local.TokenStore
import ru.eventnearby.data.repository.AuthRepository
import ru.eventnearby.data.repository.EventRepository
import ru.eventnearby.data.local.AppSettingsStore

class AppContainer(context: Context) {
    val tokenStore = TokenStore(context)
    private val http = ApiClient.create(tokenStore)
    val authRepository = AuthRepository(http, tokenStore)
    val eventRepository = EventRepository(http)
    val locationProvider = LocationProvider(context)
    val settingsStore = AppSettingsStore(context)
}