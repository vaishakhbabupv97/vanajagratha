package com.test.vanajagratha.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WildlifeDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: WildlifeReportEntity)

    @Query("SELECT * FROM wildlife_reports WHERE syncStatus = 'PENDING'")
    suspend fun getPendingReports(): List<WildlifeReportEntity>

    @Query("UPDATE wildlife_reports SET syncStatus = 'SYNCED' WHERE localId = :localId")
    suspend fun markReportSynced(localId: Int)

    @Query("SELECT * FROM wildlife_reports ORDER BY reportTimeMillis DESC")
    fun observeAllReports(): Flow<List<WildlifeReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDangerZone(zone: DangerZoneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDangerZones(zones: List<DangerZoneEntity>)

    @Update
    suspend fun updateDangerZone(zone: DangerZoneEntity)

    @Query("SELECT * FROM danger_zones WHERE zoneId = :zoneId LIMIT 1")
    suspend fun getDangerZoneById(zoneId: String): DangerZoneEntity?

    @Query("""
        SELECT * FROM danger_zones
        WHERE isActive = 1 AND expiresAtMillis > :currentTime
        ORDER BY lastReportedAtMillis DESC
    """)
    suspend fun getActiveDangerZones(currentTime: Long): List<DangerZoneEntity>

    @Query("""
        SELECT * FROM danger_zones
        WHERE isActive = 1 AND expiresAtMillis > :currentTime
        ORDER BY lastReportedAtMillis DESC
    """)
    fun observeActiveDangerZones(currentTime: Long): Flow<List<DangerZoneEntity>>

    @Query("DELETE FROM danger_zones WHERE expiresAtMillis <= :currentTime")
    suspend fun deleteExpiredZones(currentTime: Long)
}