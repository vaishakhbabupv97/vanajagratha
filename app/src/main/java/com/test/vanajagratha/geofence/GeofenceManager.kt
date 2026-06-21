package com.test.vanajagratha.geofence

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices

class GeofenceManager(
    private val context: Context
) {

    private val geofencingClient: GeofencingClient =
        LocationServices.getGeofencingClient(context)

    private val geofencePendingIntent: PendingIntent by lazy {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
        PendingIntent.getBroadcast(
            context,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    fun hasLocationPermission(): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineGranted
    }

    fun addDangerZone(
        zone: DangerZone,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        if (!hasLocationPermission()) {
            onFailure(IllegalStateException("Location permission not granted"))
            return
        }

        val warningGeofence = Geofence.Builder()
            .setRequestId(GeofenceIds.warning(zone.zoneId))
            .setCircularRegion(
                zone.latitude,
                zone.longitude,
                zone.warningRadiusMeters
            )
            .setExpirationDuration(getExpirationDuration(zone))
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
            .build()

        val highGeofence = Geofence.Builder()
            .setRequestId(GeofenceIds.high(zone.zoneId))
            .setCircularRegion(
                zone.latitude,
                zone.longitude,
                zone.highRadiusMeters
            )
            .setExpirationDuration(getExpirationDuration(zone))
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
            .build()

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofence(warningGeofence)
            .addGeofence(highGeofence)
            .build()

        geofencingClient.addGeofences(request, geofencePendingIntent)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { error ->
                onFailure(Exception(error))
            }
    }

    fun removeDangerZone(
        zoneId: String,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        val ids = listOf(
            GeofenceIds.warning(zoneId),
            GeofenceIds.high(zoneId)
        )

        geofencingClient.removeGeofences(ids)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { error ->
                onFailure(Exception(error))
            }
    }

    fun removeAll(
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        geofencingClient.removeGeofences(geofencePendingIntent)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { error ->
                onFailure(Exception(error))
            }
    }

    private fun getExpirationDuration(zone: DangerZone): Long {
        if (zone.expiresAtMillis <= 0L) return Geofence.NEVER_EXPIRE

        val duration = zone.expiresAtMillis - System.currentTimeMillis()
        return if (duration > 0) duration else 1L
    }
}