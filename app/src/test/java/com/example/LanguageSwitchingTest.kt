package com.example

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.example.data.repository.LocalEmergencyContactRepository
import com.example.data.repository.LocalLanguageRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.EmergencyContact
import com.example.storage.datastore.EmergencyContactDataStore
import com.example.storage.datastore.LanguagePreferenceDataStore
import com.example.ui.components.TimestampFormatter
import java.io.File
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LanguageSwitchingTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `first launch uses English when device locale is English`() = runTest {
        val dsScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = dsScope,
                produceFile = { File(tempFolder.newFolder(), "prefs.preferences_pb") }
            )
            val repo = LocalLanguageRepository(
                dataStore = LanguagePreferenceDataStore(dataStore),
                deviceLocaleProvider = { Locale.ENGLISH }
            )

            assertEquals(AppLanguage.ENGLISH, repo.observeSelectedLanguage().first())
        } finally {
            dsScope.coroutineContext[Job]?.cancelAndJoin()
        }
    }

    @Test
    fun `first launch uses Vietnamese when device locale is Vietnamese`() = runTest {
        val dsScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = dsScope,
                produceFile = { File(tempFolder.newFolder(), "prefs.preferences_pb") }
            )
            val repo = LocalLanguageRepository(
                dataStore = LanguagePreferenceDataStore(dataStore),
                deviceLocaleProvider = { Locale.forLanguageTag("vi-VN") }
            )

            assertEquals(AppLanguage.VIETNAMESE, repo.observeSelectedLanguage().first())
        } finally {
            dsScope.coroutineContext[Job]?.cancelAndJoin()
        }
    }

    @Test
    fun `first launch falls back to English for unsupported device locale`() = runTest {
        val dsScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = dsScope,
                produceFile = { File(tempFolder.newFolder(), "prefs.preferences_pb") }
            )
            val repo = LocalLanguageRepository(
                dataStore = LanguagePreferenceDataStore(dataStore),
                deviceLocaleProvider = { Locale.FRENCH }
            )

            assertEquals(AppLanguage.ENGLISH, repo.observeSelectedLanguage().first())
        } finally {
            dsScope.coroutineContext[Job]?.cancelAndJoin()
        }
    }

    @Test
    fun `manual language preference persists across restart and overrides device locale`() = runTest {
        val file = File(tempFolder.newFolder(), "persisted.preferences_pb")

        // Session 1: English device, user saves contact and switches language to Vietnamese
        val scope1 = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val savedContact = EmergencyContact("Nguyen Van A", "+84912345678", 1_700_000_000_000L)
        try {
            val ds1 = PreferenceDataStoreFactory.create(
                scope = scope1,
                produceFile = { File(file.absolutePath) }
            )
            val langRepo1 = LocalLanguageRepository(
                dataStore = LanguagePreferenceDataStore(ds1),
                deviceLocaleProvider = { Locale.ENGLISH }
            )
            val contactRepo1 = LocalEmergencyContactRepository(EmergencyContactDataStore(ds1))

            contactRepo1.saveContact(savedContact)
            langRepo1.setSelectedLanguage(AppLanguage.VIETNAMESE)

            assertEquals(AppLanguage.VIETNAMESE, langRepo1.observeSelectedLanguage().first())
        } finally {
            scope1.coroutineContext[Job]?.cancelAndJoin()
        }

        // Session 2 (new DataStore instance simulating app restart, device locale changed to French)
        val scope2 = CoroutineScope(Dispatchers.IO + SupervisorJob())
        try {
            val ds2 = PreferenceDataStoreFactory.create(
                scope = scope2,
                produceFile = { File(file.absolutePath) }
            )
            val langRepo2 = LocalLanguageRepository(
                dataStore = LanguagePreferenceDataStore(ds2),
                deviceLocaleProvider = { Locale.FRENCH }
            )
            val contactRepo2 = LocalEmergencyContactRepository(EmergencyContactDataStore(ds2))

            assertEquals(AppLanguage.VIETNAMESE, langRepo2.observeSelectedLanguage().first())
            assertEquals(savedContact, contactRepo2.observeContact().first())

            // Switching back to English and clearing contact preserves language choice
            langRepo2.setSelectedLanguage(AppLanguage.ENGLISH)
            contactRepo2.clearContact()

            assertEquals(AppLanguage.ENGLISH, langRepo2.observeSelectedLanguage().first())
            assertEquals(null, contactRepo2.observeContact().first())
        } finally {
            scope2.coroutineContext[Job]?.cancelAndJoin()
        }
    }

    @Test
    fun `timestamp formatter adapts format between English and Vietnamese`() {
        val timestamp = 1_700_000_000_000L
        val enFormatted = TimestampFormatter.format(timestamp, Locale.ENGLISH)
        val viFormatted = TimestampFormatter.format(timestamp, Locale.forLanguageTag("vi"))

        assertTrue(enFormatted.contains(","))
        assertTrue(viFormatted.contains("/"))
    }
}
