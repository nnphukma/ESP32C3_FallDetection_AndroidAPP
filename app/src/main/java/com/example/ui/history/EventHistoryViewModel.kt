package com.example.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.domain.model.EmergencyEvent
import com.example.domain.repository.EventHistoryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class EventHistoryViewModel(
    eventHistoryRepository: EventHistoryRepository
) : ViewModel() {

    val events: StateFlow<List<EmergencyEvent>> = eventHistoryRepository.observeEvents()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    class Factory(
        private val eventHistoryRepository: EventHistoryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return EventHistoryViewModel(eventHistoryRepository) as T
        }
    }
}
