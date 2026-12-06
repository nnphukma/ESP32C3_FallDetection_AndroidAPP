package com.example.emergency

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Contract for playing an audible emergency alert sound on the phone.
 */
interface EmergencyAlarmPlayer {
    val isPlaying: StateFlow<Boolean>

    suspend fun startAlarm()
    suspend fun stopAlarm()
}

/**
 * Milestone 1 placeholder for alarm playback.
 */
class UnimplementedEmergencyAlarmPlayer : EmergencyAlarmPlayer {
    private val _isPlaying = MutableStateFlow(false)
    override val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    override suspend fun startAlarm() {
        // Sound playback will be implemented in the emergency response milestone.
        _isPlaying.value = false
    }

    override suspend fun stopAlarm() {
        _isPlaying.value = false
    }
}
