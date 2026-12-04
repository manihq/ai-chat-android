package com.maniramesh.aichat.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.authDataStore: DataStore<Preferences> by preferencesDataStore(name = "auth")

/** Keeps the JWT (and the user's name for the sidebar) across app restarts using DataStore. */
class TokenStore(context: Context) {

    private val dataStore = context.applicationContext.authDataStore

    /** Emits the token whenever it changes; `null` means logged out. */
    val token: Flow<String?> = dataStore.data.map { it[KEY_TOKEN] }

    val userName: Flow<String?> = dataStore.data.map { it[KEY_USER_NAME] }

    suspend fun currentToken(): String? = token.first()

    suspend fun save(token: String, userName: String) {
        dataStore.edit {
            it[KEY_TOKEN] = token
            it[KEY_USER_NAME] = userName
        }
    }

    suspend fun clear() {
        dataStore.edit { it.clear() }
    }

    /**
     * Clears the session only if [token] is still the stored one. A late 401 for an
     * old token must not log out a user who has since logged in again.
     */
    suspend fun clearIfCurrent(token: String) {
        dataStore.edit {
            if (it[KEY_TOKEN] == token) it.clear()
        }
    }

    private companion object {
        val KEY_TOKEN = stringPreferencesKey("access_token")
        val KEY_USER_NAME = stringPreferencesKey("user_name")
    }
}
