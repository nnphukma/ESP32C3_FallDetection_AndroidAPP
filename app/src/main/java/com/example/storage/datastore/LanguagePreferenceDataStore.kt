package com.example.storage.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Persists the user's manually selected language tag inside the existing Preferences DataStore.
 */
class LanguagePreferenceDataStore internal constructor(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.emergencyContactDataStore)

    private object Keys {
        val APP_LANGUAGE_TAG = stringPreferencesKey("app_language_tag")
    }

    val savedLanguageTagFlow: Flow<String?> = dataStore.data.map { prefs ->
        prefs[Keys.APP_LANGUAGE_TAG]?.takeIf { it.isNotBlank() }
    }

    suspend fun saveLanguageTag(tag: String) {
        dataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE_TAG] = tag
        }
    }
}
