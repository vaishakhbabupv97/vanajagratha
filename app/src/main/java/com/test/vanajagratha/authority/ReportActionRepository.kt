package com.test.vanajagratha.authority

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class ReportActionRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val actionsCollection = firestore.collection("report_actions")

    suspend fun saveOrUpdateAction(record: AuthorityActionRecord): Result<Unit> {
        return try {
            actionsCollection.document(record.reportId).set(record).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getAction(reportId: String): AuthorityActionRecord? {
        return try {
            val snapshot = actionsCollection.document(reportId).get().await()
            snapshot.toObject(AuthorityActionRecord::class.java)
        } catch (e: Exception) {
            null
        }
    }
}