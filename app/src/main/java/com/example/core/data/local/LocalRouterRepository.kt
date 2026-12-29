package com.example.core.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class LocalRouterRepository(private val db: AppDatabase) {
    val routers: Flow<List<RouterProfileEntity>> = db.routerProfileDao().observeAll()
    val activeRouter: Flow<RouterProfileEntity?> = db.routerProfileDao().observeActive()
    val devices: Flow<List<DeviceRecordEntity>> = db.deviceRecordDao().observeAll()
    val parentalRules: Flow<List<ParentalRuleEntity>> = db.parentalRuleDao().observeAll()
    val speedTests: Flow<List<SpeedTestEntity>> = db.speedTestDao().observeRecent()
    val usageSnapshots: Flow<List<UsageSnapshotEntity>> = db.usageSnapshotDao().observeRecent()
    val quotaConfig: Flow<QuotaConfigEntity> = db.quotaConfigDao().observeConfig().map { it ?: QuotaConfigEntity() }
    val auditLogs: Flow<List<AuditLogEntity>> = db.auditLogDao().observeRecent()

    suspend fun saveAndActivateRouter(profile: RouterProfileEntity): Long {
        db.routerProfileDao().clearActiveFlags()
        val id = db.routerProfileDao().insert(profile.copy(isActive = true, lastConnectedAt = System.currentTimeMillis()))
        logAction("router_connect", profile.gatewayIp, "success", "${profile.vendorId} ${profile.modelName}")
        return id
    }

    suspend fun activateRouter(id: Long) {
        db.routerProfileDao().clearActiveFlags()
        db.routerProfileDao().setActive(id)
    }

    suspend fun deleteRouter(id: Long) {
        db.routerProfileDao().deleteById(id)
    }

    suspend fun upsertDevice(device: DeviceRecordEntity) {
        db.deviceRecordDao().upsert(device)
    }

    suspend fun upsertDevices(devices: List<DeviceRecordEntity>) {
        if (devices.isNotEmpty()) {
            db.deviceRecordDao().upsertAll(devices)
        }
    }

    suspend fun getDevice(mac: String): DeviceRecordEntity? = db.deviceRecordDao().getByMac(mac)

    suspend fun deleteDevice(mac: String) = db.deviceRecordDao().deleteByMac(mac)

    suspend fun addParentalRule(rule: ParentalRuleEntity) {
        db.parentalRuleDao().insert(rule)
        logAction(
            action = "parental_rule_add",
            target = rule.deviceLabel,
            result = if (rule.appliedToRouter) "success" else "local_only",
            details = "${rule.startHour}:${"%02d".format(rule.startMinute)}-${rule.endHour}:${"%02d".format(rule.endMinute)}"
        )
    }

    suspend fun toggleParentalRule(id: Long, enabled: Boolean) {
        db.parentalRuleDao().setEnabled(id, enabled)
    }

    suspend fun deleteParentalRule(id: Long) {
        db.parentalRuleDao().deleteById(id)
    }

    suspend fun saveSpeedTest(result: SpeedTestEntity) {
        db.speedTestDao().insert(result)
        logAction("speed_test", result.endpointLabel, "success", "DL %.1f / UL %.1f Mbps".format(result.downloadMbps, result.uploadMbps))
    }

    suspend fun recordUsageSnapshot(snapshot: UsageSnapshotEntity) {
        db.usageSnapshotDao().insert(snapshot)
    }

    suspend fun saveQuotaConfig(config: QuotaConfigEntity) {
        db.quotaConfigDao().saveConfig(config)
    }

    suspend fun logAction(action: String, target: String, result: String, details: String) {
        db.auditLogDao().insert(
            AuditLogEntity(
                action = action,
                target = target,
                result = result,
                details = details
            )
        )
    }
}
