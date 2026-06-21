package com.test.vanajagratha.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        WildlifeReportEntity::class,
        DangerZoneEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun wildlifeDao(): WildlifeDao
}