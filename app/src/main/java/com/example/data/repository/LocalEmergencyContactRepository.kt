package com.example.data.repository

import com.example.domain.model.EmergencyContact
import com.example.domain.repository.EmergencyContactRepository
import com.example.storage.datastore.EmergencyContactDataStore
import kotlinx.coroutines.flow.Flow

class LocalEmergencyContactRepository(
    private val dataStore: EmergencyContactDataStore
) : EmergencyContactRepository {

    override fun observeContact(): Flow<EmergencyContact?> = dataStore.contactFlow

    override suspend fun saveContact(contact: EmergencyContact) {
        dataStore.saveContact(contact)
    }

    override suspend fun clearContact() {
        dataStore.clearContact()
    }
}
