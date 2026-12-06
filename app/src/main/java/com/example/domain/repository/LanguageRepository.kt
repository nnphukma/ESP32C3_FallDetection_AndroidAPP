package com.example.domain.repository

import com.example.domain.model.AppLanguage
import kotlinx.coroutines.flow.Flow

interface LanguageRepository {
    fun observeSelectedLanguage(): Flow<AppLanguage>
    suspend fun setSelectedLanguage(language: AppLanguage)
}
