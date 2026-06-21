package com.test.vanajagratha.alert

import android.content.Context
import android.location.Location
import android.widget.Toast
import com.test.vanajagratha.data.local.DatabaseProvider
import com.test.vanajagratha.data.repository.WildlifeRepository

class LocationAlertChecker(
    context: Context
) {
    private val appContext = context.applicationContext
    private val repository = WildlifeRepository(
        DatabaseProvider.getDatabase(appContext).wildlifeDao()
    )

    suspend fun checkLocation(latitude: Double, longitude: Double) {
        val activeZones = repository.getActiveDangerZones(System.currentTimeMillis())

        activeZones.forEach { zone ->
            val results = FloatArray(1)
            Location.distanceBetween(
                latitude,
                longitude,
                zone.centerLat,
                zone.centerLng,
                results
            )

            val distanceMeters = results[0]

            if (distanceMeters <= zone.radiusMeters) {
                Toast.makeText(
                    appContext,
                    zone.alertMessage,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}