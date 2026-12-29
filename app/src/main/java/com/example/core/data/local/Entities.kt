package com.example.core.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "router_profiles")
data class RouterProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val displayName: String,
    val vendorId: String,
    val modelName: String,
    val firmwareVersion: String,
    val gatewayIp: String,
    val protocolType: String,
    val username: String,
    val encryptedPasswordB64: String,
    val passwordIvB64: String,
    val isActive: Boolean = false,
    val lastConnectedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "devices")
data class DeviceRecordEntity(
    @PrimaryKey val macAddress: String,
    val routerId: Long,
    val hostname: String,
    val customName: String,
    val ipAddress: String,
    val deviceType: String, // phone, laptop, tv, console, iot, unknown
    val connectionType: String, // wifi, ethernet
    val isOnline: Boolean = true,
    val isBlocked: Boolean = false,
    val isPaused: Boolean = false,
    val downloadLimitMbps: Float = 0f,
    val uploadLimitMbps: Float = 0f,
    val usageLimitMb: Long = 0L,
    val currentRateKbps: Long = 0L,
    val dailyUsageMb: Double = 0.0,
    val lastSeenAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "parental_rules")
data class ParentalRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val macAddress: String,
    val deviceLabel: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val blockAdultDns: Boolean = true,
    val enabled: Boolean = true,
    val appliedToRouter: Boolean = false,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "speed_tests")
data class SpeedTestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val downloadMbps: Double,
    val uploadMbps: Double,
    val pingMs: Double,
    val jitterMs: Double,
    val packetLossPct: Double,
    val stabilityScore: Int,
    val endpointLabel: String
)

@Entity(tableName = "usage_snapshots")
data class UsageSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val downloadMb: Double,
    val uploadMb: Double,
    val source: String, // tr064, openwrt, manual
    val recordedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quota_config")
data class QuotaConfigEntity(
    @PrimaryKey val id: Int = 1,
    val totalQuotaGb: Double = 250.0,
    val cycleStartDay: Int = 1,
    val alert50: Boolean = true,
    val alert75: Boolean = true,
    val alert90: Boolean = true,
    val alert100: Boolean = true,
    val lastAlertMilestone: Int = 0,
    val isIspVerified: Boolean = false
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val action: String,
    val target: String,
    val result: String, // success, unsupported, failed, local_only
    val details: String
)
