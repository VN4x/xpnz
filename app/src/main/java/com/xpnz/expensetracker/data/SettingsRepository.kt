package com.xpnz.expensetracker.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

class SettingsRepository(private val context: Context) {
    private val serverUrlKey = stringPreferencesKey("server_url")
    private val authTokenKey = stringPreferencesKey("auth_token")
    private val userEmailKey = stringPreferencesKey("user_email")

    val serverUrl: Flow<String> = context.dataStore.data.map {
        it[serverUrlKey] ?: ""
    }

    val authToken: Flow<String?> = context.dataStore.data.map { it[authTokenKey] }

    val userEmail: Flow<String?> = context.dataStore.data.map { it[userEmailKey] }

    suspend fun setServerUrl(url: String) {
        context.dataStore.edit { it[serverUrlKey] = url.trimEnd('/') }
    }

    suspend fun setAuth(token: String?, email: String?) {
        context.dataStore.edit {
            if (token != null) it[authTokenKey] = token else it.remove(authTokenKey)
            if (email != null) it[userEmailKey] = email else it.remove(userEmailKey)
        }
    }

    suspend fun clearAuth() = setAuth(null, null)
}
