package com.test.vanajagratha.profile

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

data class CitizenProfile(
    val email: String = "",
    val mobile: String = ""
) {
    val isRegistered: Boolean
        get() = email.isNotBlank() && mobile.isNotBlank()
}

private val Context.dataStore by preferencesDataStore(name = "citizen_profile")

class CitizenProfileRepository(private val context: Context) {

    private object Keys {
        val EMAIL = stringPreferencesKey("email")
        val MOBILE = stringPreferencesKey("mobile")
    }

    val profileFlow: Flow<CitizenProfile> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences: Preferences ->
            CitizenProfile(
                email = preferences[Keys.EMAIL] ?: "",
                mobile = preferences[Keys.MOBILE] ?: ""
            )
        }

    suspend fun saveProfile(email: String, mobile: String) {
        context.dataStore.edit { preferences ->
            preferences[Keys.EMAIL] = email.trim()
            preferences[Keys.MOBILE] = mobile.trim()
        }
    }

    suspend fun updateEmail(email: String) {
        context.dataStore.edit { preferences ->
            preferences[Keys.EMAIL] = email.trim()
        }
    }

    suspend fun updateMobile(mobile: String) {
        context.dataStore.edit { preferences ->
            preferences[Keys.MOBILE] = mobile.trim()
        }
    }

    suspend fun clearProfile() {
        context.dataStore.edit { preferences ->
            preferences.remove(Keys.EMAIL)
            preferences.remove(Keys.MOBILE)
        }
    }
}