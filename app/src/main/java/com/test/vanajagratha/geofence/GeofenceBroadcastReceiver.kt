package com.test.vanajagratha.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingEvent
import com.test.vanajagratha.notification.GeofenceNotificationHelper

class GeofenceBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val geofencingEvent = GeofencingEvent.fromIntent(intent)

        if (geofencingEvent == null) {
            Log.e(TAG, "GeofencingEvent is null")
            return
        }

        if (geofencingEvent.hasError()) {
            val errorMessage = GeofenceStatusCodes.getStatusCodeString(geofencingEvent.errorCode)
            Log.e(TAG, "Geofence error: $errorMessage")
            return
        }

        val transition = geofencingEvent.geofenceTransition
        if (transition != Geofence.GEOFENCE_TRANSITION_ENTER) {
            Log.d(TAG, "Ignoring transition: $transition")
            return
        }

        val triggeringGeofences = geofencingEvent.triggeringGeofences ?: emptyList()
        if (triggeringGeofences.isEmpty()) {
            Log.d(TAG, "No triggering geofences found")
            return
        }

        val notificationHelper = GeofenceNotificationHelper(context)

        triggeringGeofences.forEach { geofence ->
            val requestId = geofence.requestId
            val zoneId = GeofenceIds.extractZoneId(requestId)

            when {
                GeofenceIds.isHigh(requestId) -> {
                    notificationHelper.showHighAlertNotification(zoneId)
                    Log.d(TAG, "High alert triggered for zoneId=$zoneId")
                }

                GeofenceIds.isWarning(requestId) -> {
                    notificationHelper.showWarningAlertNotification(zoneId)
                    Log.d(TAG, "Warning alert triggered for zoneId=$zoneId")
                }

                else -> {
                    Log.d(TAG, "Unknown geofence requestId=$requestId")
                }
            }
        }
    }

    companion object {
        private const val TAG = "GeofenceReceiver"
    }
}