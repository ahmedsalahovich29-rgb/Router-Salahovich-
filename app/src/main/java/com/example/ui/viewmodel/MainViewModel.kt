package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.core.data.cloud.AppReleaseInfo
import com.example.core.data.cloud.AppStatsSummary
import com.example.core.data.cloud.CloudRepository
import com.example.core.data.cloud.CloudState
import com.example.core.data.local.AuditLogEntity
import com.example.core.data.local.DeviceRecordEntity
import com.example.core.data.local.LocalRouterRepository
import com.example.core.data.local.ParentalRuleEntity
import com.example.core.data.local.PreferencesManager
import com.example.core.data.local.QuotaConfigEntity
import com.example.core.data.local.RouterProfileEntity
import com.example.core.data.local.SpeedTestEntity
import com.example.core.data.local.UsageSnapshotEntity
import com.example.core.data.local.UserPrefs
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppThemeMode
import com.example.core.network.DiscoveredNetworkInfo
import com.example.core.network.NetworkDiscoveryModule
import com.example.core.network.RouterAdapterRegistry
import com.example.core.network.RouterCompatibilityEngine
import com.example.core.network.RouterProtocol
import com.example.core.network.SpeedTestEngine
import com.example.core.network.SpeedTestProgress
import com.example.core.notifications.SmartNotificationManager
import com.example.core.security.EncryptedPayload
import com.example.core.security.KeystoreCrypto
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainViewModel(
    private val currentUserId: String,
    private val localRepo: LocalRouterRepository,
    private val cloudRepo: CloudRepository,
    private val prefsManager: PreferencesManager,
    private val discovery: NetworkDiscoveryModule,
    private val speedTestEngine: SpeedTestEngine,
    private val notifier: SmartNotificationManager
) : ViewModel() {

    private companion object {
        const val TAG = "MainVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    val isAdmin: Boolean = cloudRepo.isCurrentUserAdmin()

    val prefs: StateFlow<UserPrefs> = prefsManager.prefs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        UserPrefs()
    )

    val routers: StateFlow<List<RouterProfileEntity>> = localRepo.routers.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList()
    )

    val activeRouter: StateFlow<RouterProfileEntity?> = localRepo.activeRouter.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null
    )

    val devices: StateFlow<List<DeviceRecordEntity>> = localRepo.devices.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList()
    )

    val parentalRules: StateFlow<List<ParentalRuleEntity>> = localRepo.parentalRules.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList()
    )

    val speedTests: StateFlow<List<SpeedTestEntity>> = localRepo.speedTests.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList()
    )

    val usageSnapshots: StateFlow<List<UsageSnapshotEntity>> = localRepo.usageSnapshots.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList()
    )

    val quotaConfig: StateFlow<QuotaConfigEntity> = localRepo.quotaConfig.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), QuotaConfigEntity()
    )

    val auditLogs: StateFlow<List<AuditLogEntity>> = localRepo.auditLogs.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList()
    )

    val appStatsState: StateFlow<CloudState<AppStatsSummary?>> = cloudRepo.observeAppStats()
        .map<AppStatsSummary?, CloudState<AppStatsSummary?>> { CloudState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing app stats", fsError ?: error)
            emit(CloudState.Error((fsError ?: error).localizedMessage ?: "Stats unavailable"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CloudState.Loading)

    val latestReleaseState: StateFlow<CloudState<AppReleaseInfo?>> = cloudRepo.observeLatestRelease()
        .map<AppReleaseInfo?, CloudState<AppReleaseInfo?>> { CloudState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing latest release", fsError ?: error)
            emit(CloudState.Error((fsError ?: error).localizedMessage ?: "Updates unavailable"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CloudState.Loading)

    private val _networkInfo = MutableStateFlow(DiscoveredNetworkInfo())
    val networkInfo: StateFlow<DiscoveredNetworkInfo> = _networkInfo.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isScanningLan = MutableStateFlow(false)
    val isScanningLan: StateFlow<Boolean> = _isScanningLan.asStateFlow()

    private val _speedTestState = MutableStateFlow(SpeedTestProgress(stage = "idle"))
    val speedTestState: StateFlow<SpeedTestProgress> = _speedTestState.asStateFlow()

    private val _uptimeLabel = MutableStateFlow<String?>(null)
    val uptimeLabel: StateFlow<String?> = _uptimeLabel.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var lastUpdateNotifiedCode = 0L

    init {
        viewModelScope.launch {
            val initialLang = runCatching { prefsManager.prefs.first().language.code }.getOrDefault("ar")
            cloudRepo.syncUserAndRegisterInstall(initialLang)
        }
        refreshNetwork()
        viewModelScope.launch {
            latestReleaseState.collect { state ->
                if (state is CloudState.Success) {
                    val release = state.data ?: return@collect
                    if (release.versionCode > BuildConfig.VERSION_CODE &&
                        release.versionCode != lastUpdateNotifiedCode &&
                        prefs.value.notifyUpdates
                    ) {
                        lastUpdateNotifiedCode = release.versionCode
                        val isAr = prefs.value.language == AppLanguage.AR
                        notifier.notify(
                            SmartNotificationManager.CHANNEL_UPDATES,
                            9001,
                            if (isAr) "تحديث جديد: ${release.versionName}" else "Update available: ${release.versionName}",
                            if (isAr) release.changelogAr.ifBlank { "اضغط لفتح التحديث الجديد مباشرة." }
                            else release.changelogEn.ifBlank { "Tap to update to the latest version." }
                        )
                    }
                }
            }
        }
    }

    fun refreshNetwork(customGatewayIp: String? = null) {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                val info = discovery.discoverCurrentNetwork(customGatewayIp)
                _networkInfo.value = info
                val router = activeRouter.value
                if (router != null) {
                    val protocol = RouterProtocol.entries.firstOrNull { it.name == router.protocolType }
                        ?: RouterProtocol.HTTP_ADMIN_PROBE
                    val password = KeystoreCrypto.decrypt(
                        EncryptedPayload(router.encryptedPasswordB64, router.passwordIvB64)
                    )
                    val snapshot = RouterAdapterRegistry.getAdapter(protocol)
                        .verifyConnection(router.gatewayIp, router.username, password)
                    snapshot.uptimeSeconds?.let { sec ->
                        val days = sec / 86400
                        val hrs = (sec % 86400) / 3600
                        val mins = (sec % 3600) / 60
                        _uptimeLabel.value = if (days > 0) "${days}d ${hrs}h ${mins}m" else "${hrs}h ${mins}m"
                    }
                }
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun verifyAndSaveRouter(
        displayName: String,
        vendorId: String,
        modelName: String,
        gatewayIp: String,
        username: String,
        password: String
    ) {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                val info = discovery.discoverCurrentNetwork(gatewayIp.trim())
                _networkInfo.value = info
                val protocol = when {
                    info.openWrtAvailable -> RouterProtocol.OPENWRT_UBUS
                    info.tr064Available -> RouterProtocol.TR064
                    else -> RouterCompatibilityEngine.findById(vendorId).primaryProtocol
                }
                val probe = RouterAdapterRegistry.getAdapter(protocol)
                    .verifyConnection(gatewayIp.trim(), username.trim(), password)
                val encrypted = KeystoreCrypto.encrypt(password)
                val vendor = RouterCompatibilityEngine.findById(vendorId)
                val finalModel = modelName.trim().ifBlank { probe.modelName.ifBlank { vendor.name } }
                val profile = RouterProfileEntity(
                    displayName = displayName.trim().ifBlank { vendor.name },
                    vendorId = vendor.id,
                    modelName = finalModel,
                    firmwareVersion = probe.firmwareVersion.ifBlank { "Unknown" },
                    gatewayIp = gatewayIp.trim(),
                    protocolType = protocol.name,
                    username = username.trim(),
                    encryptedPasswordB64 = encrypted.ciphertextBase64,
                    passwordIvB64 = encrypted.ivBase64,
                    isActive = true
                )
                localRepo.saveAndActivateRouter(profile)
                val isAr = prefs.value.language == AppLanguage.AR
                val statusMsg = if (probe.reachable) {
                    if (isAr) "تم حفظ الراوتر بنجاح (${probe.statusMessage})" else "Router saved (${probe.statusMessage})"
                } else {
                    if (isAr) "تم حفظ الإعدادات محلياً — تعذر الوصول للبوابة الآن" else "Saved locally — gateway currently unreachable"
                }
                _snackbarEvents.emit(statusMsg)
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun activateRouter(id: Long) {
        viewModelScope.launch {
            localRepo.activateRouter(id)
            refreshNetwork()
        }
    }

    fun scanLanForDevices() {
        if (_isScanningLan.value) return
        viewModelScope.launch {
            _isScanningLan.value = true
            try {
                val gw = activeRouter.value?.gatewayIp?.ifBlank { _networkInfo.value.gatewayIp }
                    ?: _networkInfo.value.gatewayIp.ifBlank { "192.168.1.1" }
                val hits = discovery.scanLocalSubnetHosts(gw)
                val routerId = activeRouter.value?.id ?: 0L
                val existing = devices.value.associateBy { it.ipAddress }
                val now = System.currentTimeMillis()
                hits.forEach { ip ->
                    if (!existing.containsKey(ip)) {
                        val syntheticMac = "LAN:${ip.replace('.', ':')}"
                        localRepo.upsertDevice(
                            DeviceRecordEntity(
                                macAddress = syntheticMac,
                                routerId = routerId,
                                hostname = if (ip == gw) "Router Gateway" else "Host $ip",
                                customName = if (ip == gw) "الراوتر الرئيسي" else "",
                                ipAddress = ip,
                                deviceType = if (ip == gw) "iot" else "unknown",
                                connectionType = "wifi",
                                isOnline = true,
                                lastSeenAt = now
                            )
                        )
                    } else {
                        existing[ip]?.let { dev ->
                            localRepo.upsertDevice(dev.copy(isOnline = true, lastSeenAt = now))
                        }
                    }
                }
                val isAr = prefs.value.language == AppLanguage.AR
                _snackbarEvents.emit(
                    if (isAr) "تم العثور على ${hits.size} عنوان مستجيب على الشبكة المحلية"
                    else "Found ${hits.size} responsive hosts on the local subnet"
                )
                localRepo.logAction("lan_scan", gw, "success", "${hits.size} hosts responsive")
            } finally {
                _isScanningLan.value = false
            }
        }
    }

    fun saveManualDevice(
        mac: String,
        ip: String,
        customName: String,
        deviceType: String,
        connectionType: String
    ) {
        viewModelScope.launch {
            val cleanMac = mac.trim().uppercase().ifBlank { "DEV:${System.currentTimeMillis()}" }
            localRepo.upsertDevice(
                DeviceRecordEntity(
                    macAddress = cleanMac,
                    routerId = activeRouter.value?.id ?: 0L,
                    hostname = customName.trim().ifBlank { ip.trim() },
                    customName = customName.trim(),
                    ipAddress = ip.trim(),
                    deviceType = deviceType,
                    connectionType = connectionType,
                    isOnline = true,
                    lastSeenAt = System.currentTimeMillis()
                )
            )
            if (customName.isNotBlank()) {
                cloudRepo.backupDeviceAlias(KeystoreCrypto.hashMac(cleanMac), customName.trim())
            }
        }
    }

    fun renameDevice(mac: String, newName: String) {
        viewModelScope.launch {
            val dev = localRepo.getDevice(mac) ?: return@launch
            localRepo.upsertDevice(dev.copy(customName = newName.trim()))
            if (newName.isNotBlank()) {
                cloudRepo.backupDeviceAlias(KeystoreCrypto.hashMac(mac), newName.trim())
            }
            localRepo.logAction("device_rename", mac, "success", newName.trim())
        }
    }

    fun toggleBlockDevice(mac: String, blocked: Boolean) {
        viewModelScope.launch {
            val dev = localRepo.getDevice(mac) ?: return@launch
            val router = activeRouter.value
            val isAr = prefs.value.language == AppLanguage.AR
            if (router != null) {
                val protocol = RouterProtocol.entries.firstOrNull { it.name == router.protocolType }
                    ?: RouterProtocol.HTTP_ADMIN_PROBE
                val password = KeystoreCrypto.decrypt(
                    EncryptedPayload(router.encryptedPasswordB64, router.passwordIvB64)
                )
                val result = RouterAdapterRegistry.getAdapter(protocol)
                    .setDeviceBlocked(router.gatewayIp, router.username, password, mac, blocked)
                localRepo.upsertDevice(dev.copy(isBlocked = blocked))
                localRepo.logAction(
                    if (blocked) "device_block" else "device_unblock",
                    dev.customName.ifBlank { mac },
                    if (result.executedOnRouter) "success" else if (!result.supported) "unsupported" else "failed",
                    if (isAr) result.messageAr else result.messageEn
                )
                _snackbarEvents.emit(if (isAr) result.messageAr else result.messageEn)
            } else {
                localRepo.upsertDevice(dev.copy(isBlocked = blocked))
                _snackbarEvents.emit(
                    if (isAr) "تم التحديد محلياً فقط — اربط راوتر متوافق للتنفيذ الفعلي."
                    else "Marked locally only — connect a supported router to execute."
                )
            }
        }
    }

    fun togglePauseDevice(mac: String, paused: Boolean) {
        viewModelScope.launch {
            val dev = localRepo.getDevice(mac) ?: return@launch
            localRepo.upsertDevice(dev.copy(isPaused = paused))
            val isAr = prefs.value.language == AppLanguage.AR
            localRepo.logAction(
                if (paused) "device_pause" else "device_resume",
                dev.customName.ifBlank { mac },
                "local_only",
                "Requires router parental/pause API"
            )
            _snackbarEvents.emit(
                if (isAr) "تم حفظ حالة الإيقاف المؤقت محلياً (يعتمد التنفيذ الفعلي على دعم الراوتر)."
                else "Pause state recorded locally (live execution depends on router API support)."
            )
        }
    }

    fun setDeviceSpeedLimit(mac: String, downloadMbps: Float, uploadMbps: Float) {
        viewModelScope.launch {
            val dev = localRepo.getDevice(mac) ?: return@launch
            val router = activeRouter.value
            val isAr = prefs.value.language == AppLanguage.AR
            localRepo.upsertDevice(dev.copy(downloadLimitMbps = downloadMbps, uploadLimitMbps = uploadMbps))
            if (router != null) {
                val protocol = RouterProtocol.entries.firstOrNull { it.name == router.protocolType }
                    ?: RouterProtocol.HTTP_ADMIN_PROBE
                val password = KeystoreCrypto.decrypt(
                    EncryptedPayload(router.encryptedPasswordB64, router.passwordIvB64)
                )
                val res = RouterAdapterRegistry.getAdapter(protocol)
                    .applySpeedLimit(router.gatewayIp, router.username, password, mac, downloadMbps, uploadMbps)
                localRepo.logAction(
                    "speed_limit",
                    dev.customName.ifBlank { mac },
                    if (res.executedOnRouter) "success" else "unsupported",
                    "DL $downloadMbps / UL $uploadMbps Mbps"
                )
                _snackbarEvents.emit(if (isAr) res.messageAr else res.messageEn)
            } else {
                _snackbarEvents.emit(
                    if (isAr) "تم حفظ حد السرعة محلياً." else "Speed limit target saved locally."
                )
            }
        }
    }

    fun setDeviceUsageLimit(mac: String, limitMb: Long) {
        viewModelScope.launch {
            val dev = localRepo.getDevice(mac) ?: return@launch
            localRepo.upsertDevice(dev.copy(usageLimitMb = limitMb))
            localRepo.logAction("usage_limit", dev.customName.ifBlank { mac }, "local_only", "$limitMb MB")
        }
    }

    fun applyWifiSettings(ssid: String, wifiPassword: String, hidden: Boolean) {
        viewModelScope.launch {
            val router = activeRouter.value
            val isAr = prefs.value.language == AppLanguage.AR
            if (router == null) {
                _snackbarEvents.emit(
                    if (isAr) "اربط راوتراً أولاً قبل تعديل إعدادات Wi-Fi."
                    else "Connect a router first before changing Wi-Fi settings."
                )
                return@launch
            }
            val protocol = RouterProtocol.entries.firstOrNull { it.name == router.protocolType }
                ?: RouterProtocol.HTTP_ADMIN_PROBE
            val password = KeystoreCrypto.decrypt(
                EncryptedPayload(router.encryptedPasswordB64, router.passwordIvB64)
            )
            val res = RouterAdapterRegistry.getAdapter(protocol)
                .applyWifiSettings(router.gatewayIp, router.username, password, ssid, wifiPassword, hidden)
            localRepo.logAction(
                "wifi_update",
                ssid,
                if (res.executedOnRouter) "success" else "unsupported",
                if (isAr) res.messageAr else res.messageEn
            )
            _snackbarEvents.emit(if (isAr) res.messageAr else res.messageEn)
        }
    }

    fun addParentalRule(
        mac: String,
        label: String,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        blockAdultDns: Boolean,
        note: String
    ) {
        viewModelScope.launch {
            localRepo.addParentalRule(
                ParentalRuleEntity(
                    macAddress = mac,
                    deviceLabel = label.trim().ifBlank { mac },
                    startHour = startHour,
                    startMinute = startMinute,
                    endHour = endHour,
                    endMinute = endMinute,
                    blockAdultDns = blockAdultDns,
                    appliedToRouter = false,
                    note = note.trim()
                )
            )
        }
    }

    fun toggleParentalRule(id: Long, enabled: Boolean) {
        viewModelScope.launch { localRepo.toggleParentalRule(id, enabled) }
    }

    fun deleteParentalRule(id: Long) {
        viewModelScope.launch { localRepo.deleteParentalRule(id) }
    }

    fun runInternetSpeedTest() {
        if (_speedTestState.value.stage in listOf("ping", "download", "upload")) return
        viewModelScope.launch {
            val result = speedTestEngine.runTest { progress ->
                _speedTestState.value = progress
            }
            result.onSuccess { done ->
                localRepo.saveSpeedTest(
                    SpeedTestEntity(
                        downloadMbps = done.downloadMbps,
                        uploadMbps = done.uploadMbps,
                        pingMs = done.pingMs,
                        jitterMs = done.jitterMs,
                        packetLossPct = done.packetLossPct,
                        stabilityScore = done.stabilityScore,
                        endpointLabel = "Cloudflare Speed"
                    )
                )
            }
        }
    }

    fun saveQuotaConfig(totalGb: Double, cycleStartDay: Int, a50: Boolean, a75: Boolean, a90: Boolean, a100: Boolean) {
        viewModelScope.launch {
            localRepo.saveQuotaConfig(
                quotaConfig.value.copy(
                    totalQuotaGb = totalGb.coerceIn(1.0, 50_000.0),
                    cycleStartDay = cycleStartDay.coerceIn(1, 28),
                    alert50 = a50,
                    alert75 = a75,
                    alert90 = a90,
                    alert100 = a100
                )
            )
            checkQuotaAlerts()
        }
    }

    fun logManualUsage(downloadMb: Double, uploadMb: Double) {
        viewModelScope.launch {
            val today = LocalDate.now().toEpochDay()
            localRepo.recordUsageSnapshot(
                UsageSnapshotEntity(
                    dateEpochDay = today,
                    downloadMb = downloadMb.coerceAtLeast(0.0),
                    uploadMb = uploadMb.coerceAtLeast(0.0),
                    source = "manual"
                )
            )
            localRepo.logAction("usage_log", "manual", "success", "DL $downloadMb / UL $uploadMb MB")
            checkQuotaAlerts()
        }
    }

    private suspend fun checkQuotaAlerts() {
        if (!prefs.value.notifyQuota) return
        val cfg = quotaConfig.value
        val totalMb = usageSnapshots.value.sumOf { it.downloadMb + it.uploadMb }
        val pct = if (cfg.totalQuotaGb > 0) ((totalMb / 1024.0) / cfg.totalQuotaGb) * 100.0 else 0.0
        val milestone = when {
            pct >= 100 && cfg.alert100 -> 100
            pct >= 90 && cfg.alert90 -> 90
            pct >= 75 && cfg.alert75 -> 75
            pct >= 50 && cfg.alert50 -> 50
            else -> 0
        }
        if (milestone > cfg.lastAlertMilestone) {
            localRepo.saveQuotaConfig(cfg.copy(lastAlertMilestone = milestone))
            val isAr = prefs.value.language == AppLanguage.AR
            notifier.notify(
                SmartNotificationManager.CHANNEL_QUOTA,
                8000 + milestone,
                if (isAr) "تنبيه الباقة: وصلت إلى $milestone%" else "Quota Alert: $milestone% Used",
                if (isAr) "استهلاكك المسجل محلياً بلغ %.1f GB من %.0f GB.".format(totalMb / 1024.0, cfg.totalQuotaGb)
                else "Locally tracked usage reached %.1f GB of %.0f GB.".format(totalMb / 1024.0, cfg.totalQuotaGb)
            )
        }
    }

    fun checkForUpdatesManually() {
        viewModelScope.launch {
            val isAr = prefs.value.language == AppLanguage.AR
            val res = cloudRepo.fetchLatestReleaseOnce()
            res.onSuccess { release ->
                if (release == null || release.versionCode <= BuildConfig.VERSION_CODE) {
                    _snackbarEvents.emit(
                        if (isAr) "أنت تستخدم أحدث إصدار (${BuildConfig.VERSION_NAME})."
                        else "You are on the latest version (${BuildConfig.VERSION_NAME})."
                    )
                } else {
                    _snackbarEvents.emit(
                        if (isAr) "يوجد تحديث جديد: ${release.versionName}"
                        else "New update available: ${release.versionName}"
                    )
                }
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "Failed to check updates")
            }
        }
    }

    fun publishNewRelease(
        versionCode: Long,
        versionName: String,
        changelogAr: String,
        changelogEn: String,
        downloadUrl: String,
        forceUpdate: Boolean
    ) {
        viewModelScope.launch {
            val isAr = prefs.value.language == AppLanguage.AR
            val res = cloudRepo.publishRelease(
                versionCode = versionCode,
                versionName = versionName,
                changelogAr = changelogAr,
                changelogEn = changelogEn,
                downloadUrl = downloadUrl,
                forceUpdate = forceUpdate
            )
            res.onSuccess {
                _snackbarEvents.emit(
                    if (isAr) "تم نشر التحديث بنجاح لجميع المستخدمين!"
                    else "Release published to all users!"
                )
            }.onFailure { err ->
                _snackbarEvents.emit(err.localizedMessage ?: "Publish failed")
            }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            prefsManager.setLanguage(language)
            cloudRepo.syncUserAndRegisterInstall(language.code)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { prefsManager.setThemeMode(mode) }
    }

    fun enablePinLock(pin: String) {
        viewModelScope.launch {
            val hash = KeystoreCrypto.hashPin(pin)
            prefsManager.setPinLock(true, hash)
            localRepo.logAction("security_pin", "app_lock", "success", "PIN lock enabled")
        }
    }

    fun disablePinLock() {
        viewModelScope.launch {
            prefsManager.setPinLock(false, "")
            localRepo.logAction("security_pin", "app_lock", "success", "PIN lock disabled")
        }
    }

    fun updateNotificationPrefs(
        newDevice: Boolean? = null,
        quota: Boolean? = null,
        outage: Boolean? = null,
        updates: Boolean? = null
    ) {
        viewModelScope.launch {
            prefsManager.updateNotificationSetting(newDevice, quota, outage, updates)
        }
    }
}
