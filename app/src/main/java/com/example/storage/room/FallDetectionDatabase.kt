package com.example.storage.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [EmergencyEventEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FallDetectionDatabase : RoomDatabase() {
    abstract fun emergencyEventDao(): EmergencyEventDao

    companion object {
        @Volatile
        private var INSTANCE: FallDetectionDatabase? = null

        fun getInstance(context: Context): FallDetectionDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FallDetectionDatabase::class.java,
                    "fall_detection_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
