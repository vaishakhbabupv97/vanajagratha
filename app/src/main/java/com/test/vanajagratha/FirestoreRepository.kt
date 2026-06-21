package com.test.vanajagratha

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class FirestoreRepository {

    private val firestore = FirebaseFirestore.getInstance()

    suspend fun saveUserToCloud(
        userId: String,
        fcmToken: String?,
        latitude: Double,
        longitude: Double
    ) {
        val geohash = GeoHashHelper.encode(latitude, longitude)

        val userMap = hashMapOf(
            "userId" to userId,
            "fcmToken" to (fcmToken ?: ""),
            "latitude" to latitude,
            "longitude" to longitude,
            "geohash" to geohash,
            "updatedAt" to System.currentTimeMillis(),
            "alertsEnabled" to true
        )

        firestore.collection("users")
            .document(userId)
            .set(userMap, SetOptions.merge())
            .await()
    }

    suspend fun saveReportToCloud(
        animalType: String,
        latitude: Double,
        longitude: Double,
        details: String,
        reportTimeMillis: Long,
        createdBy: String,
        syncStatus: String
    ) {
        val geohash = GeoHashHelper.encode(latitude, longitude)

        val reportMap = hashMapOf(
            "animalType" to animalType,
            "latitude" to latitude,
            "longitude" to longitude,
            "geohash" to geohash,
            "details" to details,
            "reportTimeMillis" to reportTimeMillis,
            "createdBy" to createdBy,
            "syncStatus" to syncStatus
        )

        firestore.collection("reports")
            .add(reportMap)
            .await()
    }
}