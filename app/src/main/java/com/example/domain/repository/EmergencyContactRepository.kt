package com.example.domain.repository

import com.example.domain.model.EmergencyContact
import kotlinx.coroutines.flow.Flow

interface EmergencyContactRepository {
    fun observeContact(): Flow<EmergencyContact?>
    suspend fun saveContact(contact: EmergencyContact)
    suspend fun clearContact()
}
