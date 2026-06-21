package com.test.vanajagratha.authority

data class AuthorityActionRecord(
    val reportId: String = "",
    val reporterEmail: String = "",
    val reporterMobile: String = "",
    val animalType: String = "",
    val sightingLatitude: Double = 0.0,
    val sightingLongitude: Double = 0.0,
    val sightingDetails: String = "",
    val assignedTo: String = "",
    val assignedBy: String = "",
    val responseLocationLabel: String = "",
    val taskStatus: String = "PENDING",
    val actionDescription: String = "",
    val completed: Boolean = false,
    val updatedAt: Long = 0L,
    val createdAt: Long = 0L
)