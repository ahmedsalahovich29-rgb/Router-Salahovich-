package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.core.data.cloud.AppReleaseInfo
import com.example.core.data.cloud.AppStatsSummary
import com.example.core.data.cloud.CloudRepository
import com.example.core.data.cloud.CloudState
import com.example.core.data.local.AuditLogEntity
import com.example.core.data.local.RouterProfileEntity
import com.example.core.data.local.UserPrefs
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.AppThemeMode
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.network.RouterCompatibilityEngine
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    isAdmin: Boolean,
    prefs: UserPrefs,
    routers: List<RouterProfileEntity>,
    auditLogs: List<AuditLogEntity>,
    appStatsState: CloudState<AppStatsSummary?>,
    latestReleaseState: CloudState<AppReleaseInfo?>,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetTheme: (AppThemeMode) -> Unit,
    onEnablePin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onUpdateNotify: (newDevice: Boolean?, quota: Boolean?, outage: Boolean?, updates: Boolean?) -> Unit,
    onOpenDiscovery: () -> Unit,
    onActivateRouter: (Long) -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenUpdateUrl: (String) -> Unit,
    onPublishRelease: (versionCode: Long, versionName: String, ar: String, en: String, url: String, force: Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    var showPinDialog by remember { mutableStateOf(false) }
    var showMatrixDialog by remember { mutableStateOf(false) }
    var showLogsDialog by remember { mutableStateOf(false) }

    val totalUsers = (appStatsState as? CloudState.Success)?.data?.totalUsers
    val latestRelease = (latestReleaseState as? CloudState.Success)?.data
    val hasNewUpdate = latestRelease != null && latestRelease.versionCode > BuildConfig.VERSION_CODE

    LazyColumn(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Text(strings.settingsTitle, style = MaterialTheme.typography.headlineSmall) }

        // App Community Stats & Direct In-App Update Hub
        item {
            GlassCard(borderColor = CyanAccent.copy(alpha = 0.55f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = CyanAccent)
                    Text(strings.appCommunityTitle, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(strings.totalAppUsers, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = totalUsers?.toString() ?: "—",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.headlineMedium,
                            color = CyanAccent
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${strings.currentVersionLabel}: v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                        Text(
                            "${strings.latestVersionLabel}: " + (latestRelease?.let { "v${it.versionName} (${it.versionCode})" } ?: "v${BuildConfig.VERSION_NAME}"),
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (hasNewUpdate) EmeraldOnline else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (hasNewUpdate && latestRelease != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldOnline.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, EmeraldOnline.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${strings.updateAvailableTitle}: v${latestRelease.versionName}",
                                style = MaterialTheme.typography.titleSmall,
                                color = EmeraldOnline
                            )
                            val notes = if (lang == AppLanguage.AR) latestRelease.changelogAr else latestRelease.changelogEn
                            if (notes.isNotBlank()) Text(notes, style = MaterialTheme.typography.bodySmall)
                            Button(
                                onClick = { onOpenUpdateUrl(latestRelease.downloadUrl) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = MaterialTheme.colorScheme.background),
                                modifier = Modifier.fillMaxWidth().testTag("settings_update_now_btn")
                            ) {
                                Icon(Icons.Rounded.SystemUpdate, contentDescription = null)
                                Spacer(Modifier.padding(4.dp))
                                Text(strings.updateNowBtn, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
                OutlinedButton(
                    onClick = onCheckUpdates,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_check_updates_btn")
                ) {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null)
                    Spacer(Modifier.padding(4.dp))
                    Text(strings.checkUpdatesBtn)
                }
            }
        }

        // Verified Admin Release Publisher (only visible to owner Ahmed Salahovich!)
        if (isAdmin) {
            item {
                AdminReleasePublisherCard(
                    currentVersionCode = BuildConfig.VERSION_CODE,
                    onPublish = onPublishRelease
                )
            }
        }

        // Router Management
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Router, contentDescription = null, tint = CyanAccent)
                    Text(strings.routerManagement, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                routers.forEach { r ->
                    Surface(
                        onClick = { onActivateRouter(r.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (r.isActive) ElectricBlue.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(r.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(r.gatewayIp, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall, color = CyanAccent)
                            }
                            if (r.isActive) Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = EmeraldOnline)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onOpenDiscovery, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)) {
                        Text(strings.switchOrDiscoverRouter)
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { showMatrixDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(strings.compatibilityMatrixTitle)
                }
            }
        }

        // Language & Theme
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = CyanAccent)
                    Text(strings.languageTitle, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = prefs.language == AppLanguage.AR, onClick = { onSetLanguage(AppLanguage.AR) }, label = { Text("العربية (RTL)") })
                    FilterChip(selected = prefs.language == AppLanguage.EN, onClick = { onSetLanguage(AppLanguage.EN) }, label = { Text("English (LTR)") })
                }
                Spacer(Modifier.height(10.dp))
                Text(strings.themeTitle, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = prefs.themeMode == AppThemeMode.DARK, onClick = { onSetTheme(AppThemeMode.DARK) }, label = { Text(strings.themeDark) })
                    FilterChip(selected = prefs.themeMode == AppThemeMode.LIGHT, onClick = { onSetTheme(AppThemeMode.LIGHT) }, label = { Text(strings.themeLight) })
                    FilterChip(selected = prefs.themeMode == AppThemeMode.SYSTEM, onClick = { onSetTheme(AppThemeMode.SYSTEM) }, label = { Text(strings.themeSystem) })
                }
            }
        }

        // Security & Logs
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = EmeraldOnline)
                    Text(strings.securityTitle, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                Text(strings.privacySummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.appPinLock, style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = prefs.pinEnabled,
                        onCheckedChange = { enable ->
                            if (enable) showPinDialog = true else onDisablePin()
                        }
                    )
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = { showLogsDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.History, contentDescription = null)
                    Spacer(Modifier.padding(4.dp))
                    Text(strings.auditLogsTitle)
                }
            }
        }

        // Notifications
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Notifications, contentDescription = null, tint = CyanAccent)
                    Text(strings.notificationsTitle, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(6.dp))
                NotifyRow(strings.notifyNewDevice, prefs.notifyNewDevice) { onUpdateNotify(it, null, null, null) }
                NotifyRow(strings.notifyQuota, prefs.notifyQuota) { onUpdateNotify(null, it, null, null) }
                NotifyRow(strings.notifyOutage, prefs.notifyOutage) { onUpdateNotify(null, null, it, null) }
                NotifyRow(strings.notifyUpdates, prefs.notifyUpdates) { onUpdateNotify(null, null, null, it) }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth().testTag("settings_sign_out_btn")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.padding(4.dp))
                Text(strings.signOutBtn, color = MaterialTheme.colorScheme.error)
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(strings.setPinTitle) },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 4) pin = it.filter(Char::isDigit) },
                    singleLine = true,
                    label = { Text("PIN") }
                )
            },
            confirmButton = {
                Button(
                    enabled = pin.length == 4,
                    onClick = {
                        onEnablePin(pin)
                        showPinDialog = false
                    }
                ) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text(strings.cancel) } }
        )
    }

    if (showMatrixDialog) {
        AlertDialog(
            onDismissRequest = { showMatrixDialog = false },
            title = { Text(strings.compatibilityMatrixTitle) },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(RouterCompatibilityEngine.supportedVendors) { v ->
                        Column {
                            Text("${v.name} (${v.primaryProtocol.displayName})", style = MaterialTheme.typography.titleSmall, color = CyanAccent)
                            Text(v.testedModels.joinToString(", "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showMatrixDialog = false }) { Text(strings.close) } }
        )
    }

    if (showLogsDialog) {
        AlertDialog(
            onDismissRequest = { showLogsDialog = false },
            title = { Text(strings.auditLogsTitle) },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(auditLogs) { log ->
                        Column {
                            Text("${log.action} • ${log.result}", style = MaterialTheme.typography.labelMedium, color = CyanAccent)
                            Text("${log.target}: ${log.details}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLogsDialog = false }) { Text(strings.close) } }
        )
    }
}

@Composable
private fun AdminReleasePublisherCard(
    currentVersionCode: Int,
    onPublish: (Long, String, String, String, String, Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    var versionCodeText by remember { mutableStateOf((currentVersionCode + 1).toString()) }
    var versionName by remember { mutableStateOf("1.1.0") }
    var changelogAr by remember { mutableStateOf("") }
    var changelogEn by remember { mutableStateOf("") }
    var downloadUrl by remember { mutableStateOf(CloudRepository.DEFAULT_UPDATE_HUB_URL) }
    var forceUpdate by remember { mutableStateOf(false) }

    GlassCard(borderColor = EmeraldOnline.copy(alpha = 0.6f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Publish, contentDescription = null, tint = EmeraldOnline)
            Text(strings.publishUpdateTitle, style = MaterialTheme.typography.titleMedium, color = EmeraldOnline)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = versionCodeText,
                onValueChange = { versionCodeText = it.filter(Char::isDigit) },
                label = { Text(strings.newVersionCodeLabel) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = versionName,
                onValueChange = { versionName = it },
                label = { Text(strings.newVersionNameLabel) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = changelogAr,
            onValueChange = { changelogAr = it },
            label = { Text(strings.changelogArLabel) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = changelogEn,
            onValueChange = { changelogEn = it },
            label = { Text(strings.changelogEnLabel) },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = downloadUrl,
            onValueChange = { downloadUrl = it },
            label = { Text(strings.downloadUrlLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(strings.forceUpdateToggle, style = MaterialTheme.typography.bodySmall)
            Switch(checked = forceUpdate, onCheckedChange = { forceUpdate = it })
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = {
                val code = versionCodeText.toLongOrNull() ?: return@Button
                onPublish(code, versionName, changelogAr, changelogEn, downloadUrl, forceUpdate)
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOnline, contentColor = MaterialTheme.colorScheme.background),
            modifier = Modifier.fillMaxWidth().testTag("admin_publish_release_btn")
        ) {
            Text(strings.publishReleaseBtn, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun NotifyRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
