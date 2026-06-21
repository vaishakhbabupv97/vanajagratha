package com.test.vanajagratha.geofence

data class DangerZone(
    val zoneId: String = "",
    val reportId: String = "",
    val animalType: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val geohash: String = "",
    val warningRadiusMeters: Float = 2000f,
    val highRadiusMeters: Float = 500f,
    val createdAtMillis: Long = 0L,
    val expiresAtMillis: Long = 0L,
    val status: String = "ACTIVE"
) {
    fun isActive(now: Long = System.currentTimeMillis()): Boolean {
        return status == "ACTIVE" && (expiresAtMillis == 0L || expiresAtMillis > now)
    }
}