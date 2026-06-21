package com.test.vanajagratha.authority

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await

class AuthorityAuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    suspend fun signIn(email: String, password: String): Result<String> {
        return try {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            Result.success(result.user?.email ?: email)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun signOut() {
        auth.signOut()
    }

    fun currentUserEmail(): String? = auth.currentUser?.email
}