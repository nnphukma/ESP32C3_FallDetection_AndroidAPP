package com.example.storage.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.EmergencyContact
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal val Context.emergencyContactDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "emergency_contact_config"
)

/**
 * Preferences DataStore wrapper for persisting the single primary emergency contact locally.
 */
class EmergencyContactDataStore internal constructor(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.emergencyContactDataStore)

    private object Keys {
        val CONTACT_NAME = stringPreferencesKey("contact_name")
        val CONTACT_PHONE = stringPreferencesKey("contact_phone")
        val UPDATED_AT = longPreferencesKey("updated_at_epoch_millis")
    }

    val contactFlow: Flow<EmergencyContact?> = dataStore.data.map { prefs ->
        val name = prefs[Keys.CONTACT_NAME]?.takeIf { it.isNotBlank() }
        val phone = prefs[Keys.CONTACT_PHONE]?.takeIf { it.isNotBlank() }
        if (name != null && phone != null) {
            EmergencyContact(
                name = name,
                phoneNumber = phone,
                updatedAtEpochMillis = prefs[Keys.UPDATED_AT] ?: 0L
            )
        } else {
            null
        }
    }

    suspend fun saveContact(contact: EmergencyContact) {
        dataStore.edit { prefs ->
            prefs[Keys.CONTACT_NAME] = contact.name
            prefs[Keys.CONTACT_PHONE] = contact.phoneNumber
            prefs[Keys.UPDATED_AT] = contact.updatedAtEpochMillis
        }
    }

    suspend fun clearContact() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.CONTACT_NAME)
            prefs.remove(Keys.CONTACT_PHONE)
            prefs.remove(Keys.UPDATED_AT)
        }
    }
}
