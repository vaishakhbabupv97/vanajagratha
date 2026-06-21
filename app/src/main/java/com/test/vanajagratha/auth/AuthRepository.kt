package com.test.vanajagratha.auth

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    suspend fun signIn(email: String, password: String): Result<UserProfile> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            val uid = authResult.user?.uid ?: return Result.failure(Exception("No user id"))

            val snapshot = firestore.collection("OFFICERS")
                .whereEqualTo("uid", uid)
                .limit(1)
                .get()
                .await()

            if (snapshot.isEmpty) {
                auth.signOut()
                return Result.failure(Exception("Not authorized"))
            }

            val document = snapshot.documents.first()

            val profile = document.toObject(UserProfile::class.java)
                ?: return Result.failure(Exception("Officer profile not found"))

            val isActive = document.getBoolean("isActive") ?: false
            if (!isActive) {
                auth.signOut()
                return Result.failure(Exception("Account disabled"))
            }

            Result.success(profile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getCurrentUserProfile(): UserProfile {
        val user = auth.currentUser ?: throw IllegalStateException("No signed in user")

        val snapshot = firestore.collection("OFFICERS")
            .whereEqualTo("uid", user.uid)
            .limit(1)
            .get()
            .await()

        if (snapshot.isEmpty) {
            auth.signOut()
            throw IllegalStateException("Not authorized")
        }

        val document = snapshot.documents.first()

        val profile = document.toObject(UserProfile::class.java)
            ?: throw IllegalStateException("Officer profile not found")

        val isActive = document.getBoolean("isActive") ?: false
        if (!isActive) {
            auth.signOut()
            throw IllegalStateException("Account disabled")
        }

        return profile
    }

    fun currentUserId(): String? = auth.currentUser?.uid

    fun isLoggedIn(): Boolean = auth.currentUser != null

    fun signOut() {
        auth.signOut()
    }
}