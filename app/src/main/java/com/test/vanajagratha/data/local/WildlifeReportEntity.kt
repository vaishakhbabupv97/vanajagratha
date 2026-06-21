package com.test.vanajagratha.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wildlife_reports")
data class WildlifeReportEntity(
    @PrimaryKey(autoGenerate = true)
    val localId: Int = 0,
    val animalType: String,
    val latitude: Double,
    val longitude: Double,
    val details: String,
    val photoPath: String? = null,
    val areaType: String = "UNKNOWN",
    val reportTimeMillis: Long,
    val syncStatus: String = "PENDING"
)