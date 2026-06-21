package com.test.vanajagratha.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "danger_zones")
data class DangerZoneEntity(
    @PrimaryKey
    val zoneId: String,
    val animalType: String,
    val centerLat: Double,
    val centerLng: Double,
    val radiusMeters: Double,
    val reportCount: Int,
    val riskLevel: String,
    val confidenceLevel: String,
    val firstReportedAtMillis: Long,
    val lastReportedAtMillis: Long,
    val expiresAtMillis: Long,
    val isActive: Boolean,
    val alertMessage: String
)