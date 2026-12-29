package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.core.data.cloud.AppReleaseInfo
import com.example.core.data.cloud.AppStatsSummary
import com.example.core.data.cloud.CloudState
import com.example.core.data.local.DeviceRecordEntity
import com.example.core.data.local.QuotaConfigEntity
import com.example.core.data.local.RouterProfileEntity
import com.example.core.data.local.SpeedTestEntity
import com.example.core.data.local.UsageSnapshotEntity
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.network.DiscoveredNetworkInfo
import com.example.core.network.RouterCompatibilityEngine
import com.example.ui.components.GlassCard
import com.example.ui.components.MetricMiniCard
import com.example.ui.components.NetworkStatusGauge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RoseDanger

@Composable
fun DashboardScreen(
    activeRouter: RouterProfileEntity?,
    networkInfo: DiscoveredNetworkInfo,
    devices: List<DeviceRecordEntity>,
    latestSpeedTest: SpeedTestEntity?,
    usageSnapshots: List<UsageSnapshotEntity>,
    quotaConfig: QuotaConfigEntity,
    uptimeLabel: String?,
    isRefreshing: Boolean,
    appStatsState: CloudState<AppStatsSummary?>,
    latestReleaseState: CloudState<AppReleaseInfo?>,
    onRefresh: () -> Unit,
    onOpenDiscovery: () -> Unit,
    onOpenSpeedControl: () -> Unit,
    onOpenParental: () -> Unit,
    onOpenSpeedTest: () -> Unit,
    onOpenDevices: () -> Unit,
    onOpenUpdateUrl: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current
    val onlineCount = devices.count { it.isOnline && !it.isBlocked }
    val totalUsedGb = usageSnapshots.sumOf { it.downloadMb + it.uploadMb } / 1024.0
    val quotaPct = if (quotaConfig.totalQuotaGb > 0) (totalUsedGb / quotaConfig.totalQuotaGb).toFloat().coerceIn(0f, 1f) else 0f

    val availableRelease = (latestReleaseState as? CloudState.Success)?.data
        ?.takeIf { it.versionCode > BuildConfig.VERSION_CODE }

    val totalUsersCount = (appStatsState as? CloudState.Success)?.data?.totalUsers

    val vendorName = activeRouter?.let { RouterCompatibilityEngine.findById(it.vendorId).name }
        ?: RouterCompatibilityEngine.findById(networkInfo.detectedVendorId).name

    val gaugeProgress = when {
        networkInfo.hasInternet -> 0.92f
        networkInfo.isConnected -> 0.52f
        else -> 0.1f
    }
    val statusText = when {
        networkInfo.hasInternet -> strings.statusConnected
        networkInfo.isConnected -> strings.statusLocalOnly
        else -> strings.statusOffline
    }
    val statusColor = when {
        networkInfo.hasInternet -> EmeraldOnline
        networkInfo.isConnected -> AmberWarning
        else -> RoseDanger
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Brand Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.router_salahovich_brand),
                            contentDescription = strings.appTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        Column {
                            Text(
                                text = strings.appTitle,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strings.slogan,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (totalUsersCount != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CyanAccent.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.35f)),
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Groups, contentDescription = strings.routerUsersLabel, tint = CyanAccent, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = totalUsersCount.toString(),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CyanAccent
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onRefresh,
                            enabled = !isRefreshing,
                            modifier = Modifier.testTag("dashboard_refresh_button")
                        ) {
                            if (isRefreshing) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = CyanAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = strings.refresh, tint = CyanAccent)
                            }
                        }
                    }
                }
            }

            // Live In-App Update Banner (appears instantly when admin publishes a new release)
            item {
                AnimatedVisibility(visible = availableRelease != null) {
                    availableRelease?.let { release ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = ElectricBlue.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, CyanAccent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = CyanAccent)
                                    Text(
                                        text = "${strings.updateAvailableTitle} — v${release.versionName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                val notes = if (lang == AppLanguage.AR) release.changelogAr else release.changelogEn
                                if (notes.isNotBlank()) {
                                    Text(notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Button(
                                    onClick = { onOpenUpdateUrl(release.downloadUrl) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = CyanAccent, contentColor = MaterialTheme.colorScheme.background),
                                    modifier = Modifier.fillMaxWidth().testTag("dashboard_update_now_button")
                                ) {
                                    Text(strings.updateNowBtn, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Main Hero Status Gauge Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceVariant,
                                    ElectricBlue.copy(alpha = 0.22f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(statusColor)
                                    )
                                    Text(
                                        text = activeRouter?.displayName ?: vendorName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = activeRouter?.let { "${it.modelName} • ${it.firmwareVersion}" }
                                        ?: networkInfo.pageTitle.ifBlank { networkInfo.gatewayIp.ifBlank { strings.noRouterYetTitle } },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = statusColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = if (networkInfo.isWifi) strings.wifiOn else strings.wifiOff,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        NetworkStatusGauge(
                            progress = gaugeProgress,
                            statusTitle = statusText,
                            centerMetric = latestSpeedTest?.let { "%.1f".format(it.downloadMbps) } ?: if (networkInfo.wifiLinkSpeedMbps > 0) "${networkInfo.wifiLinkSpeedMbps}" else "—",
                            centerUnit = if (latestSpeedTest != null) "Mbps DL" else if (networkInfo.wifiLinkSpeedMbps > 0) "Link Mbps" else strings.notMeasuredYet,
                            accentColor = if (networkInfo.hasInternet) CyanAccent else statusColor,
                            isOnline = networkInfo.hasInternet
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(strings.localIp, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(networkInfo.localIp.ifBlank { "—" }, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.titleSmall)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(strings.gateway, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    activeRouter?.gatewayIp ?: networkInfo.gatewayIp.ifBlank { "—" },
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CyanAccent
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(strings.uptime, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(uptimeLabel ?: "—", fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }

            // First-run Router Setup Callout
            if (activeRouter == null) {
                item {
                    GlassCard(borderColor = CyanAccent.copy(alpha = 0.5f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.Router, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(32.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.noRouterYetTitle, style = MaterialTheme.typography.titleMedium)
                                Text(strings.noRouterYetBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = onOpenDiscovery,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            modifier = Modifier.fillMaxWidth().testTag("dashboard_connect_router_btn")
                        ) {
                            Text(strings.connectRouterBtn)
                        }
                    }
                }
            }

            // Speed & Device Metric Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricMiniCard(
                        label = strings.downloadSpeed,
                        value = latestSpeedTest?.let { "%.1f Mbps".format(it.downloadMbps) } ?: strings.notMeasuredYet,
                        icon = Icons.Rounded.ArrowDownward,
                        tint = CyanAccent,
                        monoValue = latestSpeedTest != null,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniCard(
                        label = strings.uploadSpeed,
                        value = latestSpeedTest?.let { "%.1f Mbps".format(it.uploadMbps) } ?: strings.notMeasuredYet,
                        icon = Icons.Rounded.ArrowUpward,
                        tint = ElectricBlueBright,
                        monoValue = latestSpeedTest != null,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricMiniCard(
                        label = strings.connectedDevices,
                        value = "$onlineCount",
                        icon = Icons.Rounded.Devices,
                        tint = EmeraldOnline,
                        monoValue = true,
                        modifier = Modifier.weight(1f)
                    )
                    MetricMiniCard(
                        label = strings.wifiStatus,
                        value = if (networkInfo.wifiSsid.isNotBlank()) networkInfo.wifiSsid else if (networkInfo.isWifi) "${networkInfo.wifiFrequencyMhz} MHz" else strings.wifiOff,
                        icon = if (networkInfo.isWifi) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        tint = if (networkInfo.isWifi) CyanAccent else AmberWarning,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Quota Status Card
            item {
                GlassCard(onClick = onOpenDevices) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.DataUsage, contentDescription = null, tint = CyanAccent)
                            Text(strings.quotaStatus, style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "%.1f / %.0f GB".format(totalUsedGb, quotaConfig.totalQuotaGb),
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelLarge,
                            color = CyanAccent
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { quotaPct },
                        color = when {
                            quotaPct >= 0.9f -> RoseDanger
                            quotaPct >= 0.75f -> AmberWarning
                            else -> CyanAccent
                        },
                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.quotaDisclaimer,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Quick Actions
            item {
                Text(
                    text = strings.quickActions,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickActionTile(strings.actionSpeedTest, Icons.Rounded.Speed, CyanAccent, onOpenSpeedTest, Modifier.weight(1f).testTag("qa_speed_test"))
                        QuickActionTile(strings.actionSpeedControl, Icons.Rounded.Lan, ElectricBlueBright, onOpenSpeedControl, Modifier.weight(1f).testTag("qa_speed_control"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        QuickActionTile(strings.actionParental, Icons.Rounded.Security, EmeraldOnline, onOpenParental, Modifier.weight(1f).testTag("qa_parental"))
                        QuickActionTile(strings.actionSetupRouter, Icons.Rounded.Router, AmberWarning, onOpenDiscovery, Modifier.weight(1f).testTag("qa_discovery"))
                    }
                }
            }

            // Footer padding
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(22.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
