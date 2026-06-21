package com.test.vanajagratha.data.repository

import com.test.vanajagratha.data.local.DangerZoneEntity
import com.test.vanajagratha.data.local.WildlifeDao
import com.test.vanajagratha.data.local.WildlifeReportEntity
import kotlinx.coroutines.flow.Flow

class WildlifeRepository(
    private val dao: WildlifeDao
) {
    suspend fun saveReportLocally(report: WildlifeReportEntity) {
        dao.insertReport(report)
    }

    suspend fun getPendingReports(): List<WildlifeReportEntity> {
        return dao.getPendingReports()
    }

    suspend fun markReportSynced(localId: Int) {
        dao.markReportSynced(localId)
    }

    fun observeAllReports(): Flow<List<WildlifeReportEntity>> {
        return dao.observeAllReports()
    }

    suspend fun saveDangerZone(zone: DangerZoneEntity) {
        dao.insertDangerZone(zone)
    }

    suspend fun saveDangerZones(zones: List<DangerZoneEntity>) {
        dao.insertDangerZones(zones)
    }

    suspend fun updateDangerZone(zone: DangerZoneEntity) {
        dao.updateDangerZone(zone)
    }

    suspend fun getDangerZoneById(zoneId: String): DangerZoneEntity? {
        return dao.getDangerZoneById(zoneId)
    }

    suspend fun getActiveDangerZones(currentTime: Long): List<DangerZoneEntity> {
        return dao.getActiveDangerZones(currentTime)
    }

    fun observeActiveDangerZones(currentTime: Long): Flow<List<DangerZoneEntity>> {
        return dao.observeActiveDangerZones(currentTime)
    }

    suspend fun cleanupExpiredZones(currentTime: Long) {
        dao.deleteExpiredZones(currentTime)
    }
}