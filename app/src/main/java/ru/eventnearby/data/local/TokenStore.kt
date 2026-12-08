package ru.eventnearby.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "auth")

class TokenStore(private val context: Context) {

    @Volatile
    var cachedToken: String? = null
        private set

    @Volatile
    var cachedRole: String? = null
        private set

    val isAdmin: Boolean get() = cachedRole == "ADMIN"

    private val tokenKey = stringPreferencesKey("token")
    private val roleKey = stringPreferencesKey("role")

    suspend fun load() {
        val prefs = context.authDataStore.data.first()
        cachedToken = prefs[tokenKey]
        cachedRole = prefs[roleKey]
    }

    suspend fun save(token: String, role: String) {
        cachedToken = token
        cachedRole = role
        context.authDataStore.edit {
            it[tokenKey] = token
            it[roleKey] = role
        }
    }

    suspend fun clear() {
        cachedToken = null
        cachedRole = null
        context.authDataStore.edit {
            it.remove(tokenKey)
            it.remove(roleKey)
        }
    }
}