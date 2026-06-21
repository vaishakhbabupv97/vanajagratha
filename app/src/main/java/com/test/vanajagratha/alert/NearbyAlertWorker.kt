package com.test.vanajagratha.alert

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.android.gms.location.LocationServices
import com.google.firebase.firestore.FirebaseFirestore
import com.test.vanajagratha.data.model.WildlifeReport
import com.test.vanajagratha.notification.NotificationHelper
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlin.coroutines.resume

class NearbyAlertWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val context = applicationContext
            val prefs = context.getSharedPreferences("alert_prefs", Context.MODE_PRIVATE)

            val alertsEnabled = prefs.getBoolean("alerts_enabled", true)
            if (!alertsEnabled) return Result.success()

            val radiusMeters = prefs.getInt("alert_radius_meters", 5000)

            if (!hasLocationPermission(context)) {
                return Result.success()
            }

            val currentLocation = getCurrentLocation(context) ?: return Result.retry()
            val cutoffMillis = System.currentTimeMillis() - (60 * 60 * 1000)

            val snapshot = FirebaseFirestore.getInstance()
                .collection("reports")
                .whereGreaterThan("createdAtMillis", cutoffMillis)
                .get()
                .await()

            for (doc in snapshot.documents) {
                val baseReport = doc.toObject(WildlifeReport::class.java) ?: continue
                val report = baseReport.copy(reportId = doc.id)

                val alreadyAlerted = prefs.getBoolean("alerted_${report.reportId}", false)
                if (alreadyAlerted) continue

                val distanceMeters = calculateDistanceMeters(
                    currentLocation.latitude,
                    currentLocation.longitude,
                    report.latitude,
                    report.longitude
                )

                if (distanceMeters <= radiusMeters) {
                    NotificationHelper.showAlert(context, report, distanceMeters)
                    prefs.edit()
                        .putBoolean("alerted_${report.reportId}", true)
                        .apply()
                }
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fine || coarse
    }

    private fun calculateDistanceMeters(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double
    ): Int {
        val results = FloatArray(1)
        Location.distanceBetween(startLat, startLng, endLat, endLng, results)
        return results[0].toInt()
    }

    @SuppressLint("MissingPermission")
    private suspend fun getCurrentLocation(context: Context): Location? =
        suspendCancellableCoroutine { continuation ->
            val fusedLocationClient =
                LocationServices.getFusedLocationProviderClient(context)

            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    continuation.resume(location)
                }
                .addOnFailureListener {
                    continuation.resume(null)
                }
        }
}