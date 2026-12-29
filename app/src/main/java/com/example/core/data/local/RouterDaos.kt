package com.example.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RouterProfileDao {
    @Query("SELECT * FROM router_profiles ORDER BY isActive DESC, lastConnectedAt DESC")
    fun observeAll(): Flow<List<RouterProfileEntity>>

    @Query("SELECT * FROM router_profiles WHERE isActive = 1 LIMIT 1")
    fun observeActive(): Flow<RouterProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: RouterProfileEntity): Long

    @Query("UPDATE router_profiles SET isActive = 0")
    suspend fun clearActiveFlags()

    @Query("UPDATE router_profiles SET isActive = 1, lastConnectedAt = :timestamp WHERE id = :id")
    suspend fun setActive(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM router_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface DeviceRecordDao {
    @Query("SELECT * FROM devices ORDER BY isOnline DESC, lastSeenAt DESC")
    fun observeAll(): Flow<List<DeviceRecordEntity>>

    @Query("SELECT * FROM devices WHERE macAddress = :mac LIMIT 1")
    suspend fun getByMac(mac: String): DeviceRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(device: DeviceRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(devices: List<DeviceRecordEntity>)

    @Update
    suspend fun update(device: DeviceRecordEntity)

    @Query("DELETE FROM devices WHERE macAddress = :mac")
    suspend fun deleteByMac(mac: String)
}

@Dao
interface ParentalRuleDao {
    @Query("SELECT * FROM parental_rules ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ParentalRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: ParentalRuleEntity): Long

    @Query("UPDATE parental_rules SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM parental_rules WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SpeedTestDao {
    @Query("SELECT * FROM speed_tests ORDER BY timestamp DESC LIMIT 50")
    fun observeRecent(): Flow<List<SpeedTestEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(result: SpeedTestEntity)

    @Query("DELETE FROM speed_tests")
    suspend fun clearAll()
}

@Dao
interface UsageSnapshotDao {
    @Query("SELECT * FROM usage_snapshots ORDER BY dateEpochDay DESC, recordedAt DESC LIMIT 120")
    fun observeRecent(): Flow<List<UsageSnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snapshot: UsageSnapshotEntity)
}

@Dao
interface QuotaConfigDao {
    @Query("SELECT * FROM quota_config WHERE id = 1 LIMIT 1")
    fun observeConfig(): Flow<QuotaConfigEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveConfig(config: QuotaConfigEntity)
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC LIMIT 100")
    fun observeRecent(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: AuditLogEntity)

    @Query("DELETE FROM audit_logs")
    suspend fun clearAll()
}
