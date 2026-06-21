package com.test.vanajagratha.geofence

object GeofenceIds {

    fun warning(zoneId: String): String {
        return "warning_$zoneId"
    }

    fun high(zoneId: String): String {
        return "high_$zoneId"
    }

    fun isWarning(requestId: String): Boolean {
        return requestId.startsWith("warning_")
    }

    fun isHigh(requestId: String): Boolean {
        return requestId.startsWith("high_")
    }

    fun extractZoneId(requestId: String): String {
        return requestId
            .removePrefix("warning_")
            .removePrefix("high_")
    }
}