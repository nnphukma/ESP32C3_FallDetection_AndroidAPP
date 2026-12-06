package com.example.location

import com.example.domain.model.GpsAvailabilityStatus

/**
 * Snapshot of the phone's GPS coordinates when an emergency event is processed.
 */
data class LocationSnapshot(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val availability: GpsAvailabilityStatus
)

/**
 * Contract for obtaining the phone's current GPS coordinates during an emergency.
 */
interface LocationProvider {
    suspend fun getCurrentLocation(): LocationSnapshot
}

/**
 * Milestone 1 placeholder that does not invoke platform location APIs yet.
 */
class UnimplementedLocationProvider : LocationProvider {
    override suspend fun getCurrentLocation(): LocationSnapshot {
        return LocationSnapshot(
            latitude = null,
            longitude = null,
            availability = GpsAvailabilityStatus.NOT_REQUESTED
        )
    }
}
