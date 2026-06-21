package com.test.vanajagratha.data.model

data class WildlifeReport(
    val reportId: String = "",
    val animalType: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val locality: String = "",
    val createdAtMillis: Long = 0L
)