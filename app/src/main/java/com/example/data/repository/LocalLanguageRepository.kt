package com.example.data.repository

import android.content.res.Resources
import com.example.domain.model.AppLanguage
import com.example.domain.repository.LanguageRepository
import com.example.storage.datastore.LanguagePreferenceDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Locale

class LocalLanguageRepository(
    private val dataStore: LanguagePreferenceDataStore,
    private val deviceLocaleProvider: () -> Locale = {
        val locales = Resources.getSystem().configuration.locales
        if (!locales.isEmpty) locales[0] else Locale.getDefault()
    }
) : LanguageRepository {

    override fun observeSelectedLanguage(): Flow<AppLanguage> {
        return dataStore.savedLanguageTagFlow.map { savedTag ->
            AppLanguage.fromTag(savedTag)
                ?: AppLanguage.resolveFromDeviceLocale(deviceLocaleProvider())
        }
    }

    override suspend fun setSelectedLanguage(language: AppLanguage) {
        dataStore.saveLanguageTag(language.tag)
    }
}
