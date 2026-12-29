package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Cable
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.data.local.DeviceRecordEntity
import com.example.core.i18n.LocalAppStrings
import com.example.ui.components.GlassCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RoseDanger
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesScreen(
    devices: List<DeviceRecordEntity>,
    isScanning: Boolean,
    onScanNetwork: () -> Unit,
    onAddManualDevice: (mac: String, ip: String, name: String, type: String, conn: String) -> Unit,
    onRenameDevice: (mac: String, newName: String) -> Unit,
    onBlockToggle: (mac: String, blocked: Boolean) -> Unit,
    onPauseToggle: (mac: String, paused: Boolean) -> Unit,
    onOpenSpeedControl: () -> Unit,
    onOpenParental: () -> Unit,
    onSetUsageLimit: (mac: String, limitMb: Long) -> Unit
) {
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var selectedDevice by remember { mutableStateOf<DeviceRecordEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<DeviceRecordEntity?>(null) }
    var usageLimitTarget by remember { mutableStateOf<DeviceRecordEntity?>(null) }

    val filtered = remember(devices, query, filter) {
        devices.filter { d ->
            val matchFilter = when (filter) {
                "online" -> d.isOnline && !d.isBlocked
                "offline" -> !d.isOnline
                "blocked" -> d.isBlocked
                else -> true
            }
            val q = query.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                d.customName.lowercase().contains(q) ||
                d.hostname.lowercase().contains(q) ||
                d.ipAddress.lowercase().contains(q) ||
                d.macAddress.lowercase().contains(q)
            matchFilter && matchQuery
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.devicesTitle, style = MaterialTheme.typography.headlineSmall)
                    Text(strings.devicesSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(
                    onClick = onScanNetwork,
                    enabled = !isScanning,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("devices_scan_button")
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Icon(Icons.Rounded.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.size(6.dp))
                    Text(strings.scanNetworkBtn)
                }
            }

            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchDevices) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().testTag("devices_search_input")
            )

            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                listOf(
                    "all" to strings.filterAll,
                    "online" to strings.filterOnline,
                    "offline" to strings.filterOffline,
                    "blocked" to strings.filterBlocked
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Devices, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(48.dp))
                            Text(strings.noDevicesTitle, style = MaterialTheme.typography.titleMedium)
                            Text(strings.noDevicesBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(
                                onClick = { showAddDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                            ) {
                                Text(strings.addDeviceManual)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(filtered, key = { it.macAddress }) { dev ->
                        DeviceCard(
                            device = dev,
                            onClick = { selectedDevice = dev }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = ElectricBlue,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("devices_add_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.addDeviceManual)
        }
    }

    // Device Action Bottom Sheet
    selectedDevice?.let { dev ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedDevice = null },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(dev.customName.ifBlank { dev.hostname }, style = MaterialTheme.typography.titleLarge)
                Text(
                    "${dev.ipAddress} • ${dev.macAddress}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = CyanAccent
                )
                val formatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
                Text(
                    "${strings.lastSeen}: ${formatter.format(Date(dev.lastSeenAt))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SheetActionButton(strings.renameDevice, Icons.Rounded.Edit) {
                    renameTarget = dev
                    selectedDevice = null
                }
                SheetActionButton(
                    if (dev.isBlocked) strings.unblockDevice else strings.blockDevice,
                    if (dev.isBlocked) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                    tint = if (dev.isBlocked) EmeraldOnline else RoseDanger
                ) {
                    onBlockToggle(dev.macAddress, !dev.isBlocked)
                    selectedDevice = null
                }
                SheetActionButton(
                    if (dev.isPaused) strings.resumeInternet else strings.pauseInternet,
                    if (dev.isPaused) Icons.Rounded.PlayCircle else Icons.Rounded.PauseCircle,
                    tint = AmberWarning
                ) {
                    onPauseToggle(dev.macAddress, !dev.isPaused)
                    selectedDevice = null
                }
                SheetActionButton(strings.setSpeedLimit, Icons.Rounded.Speed, tint = CyanAccent) {
                    selectedDevice = null
                    onOpenSpeedControl()
                }
                SheetActionButton(strings.setUsageLimit, Icons.Rounded.Info, tint = CyanAccent) {
                    usageLimitTarget = dev
                    selectedDevice = null
                }
                SheetActionButton(strings.scheduleAccess, Icons.Rounded.Schedule, tint = EmeraldOnline) {
                    selectedDevice = null
                    onOpenParental()
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var ip by remember { mutableStateOf("192.168.1.") }
        var mac by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("phone") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(strings.addDeviceManual) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.renameDevice) }, singleLine = true)
                    OutlinedTextField(value = ip, onValueChange = { ip = it }, label = { Text("IP") }, singleLine = true)
                    OutlinedTextField(value = mac, onValueChange = { mac = it }, label = { Text("MAC (optional)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("phone", "laptop", "tv").forEach { t ->
                            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (ip.isNotBlank()) {
                        onAddManualDevice(mac, ip, name, type, "wifi")
                        showAddDialog = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    renameTarget?.let { dev ->
        var newName by remember { mutableStateOf(dev.customName.ifBlank { dev.hostname }) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(strings.renameDevice) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameDevice(dev.macAddress, newName)
                    renameTarget = null
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text(strings.cancel) } }
        )
    }

    usageLimitTarget?.let { dev ->
        var limitText by remember { mutableStateOf(if (dev.usageLimitMb > 0) dev.usageLimitMb.toString() else "5000") }
        AlertDialog(
            onDismissRequest = { usageLimitTarget = null },
            title = { Text(strings.setUsageLimit) },
            text = {
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it.filter(Char::isDigit) },
                    label = { Text("MB") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSetUsageLimit(dev.macAddress, limitText.toLongOrNull() ?: 0L)
                    usageLimitTarget = null
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { usageLimitTarget = null }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun DeviceCard(
    device: DeviceRecordEntity,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val statusColor = when {
        device.isBlocked -> RoseDanger
        device.isPaused -> AmberWarning
        device.isOnline -> EmeraldOnline
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusText = when {
        device.isBlocked -> strings.blockedLabel
        device.isPaused -> strings.pausedLabel
        device.isOnline -> strings.onlineLabel
        else -> strings.offlineLabel
    }
    val icon = when (device.deviceType) {
        "phone" -> Icons.Rounded.Smartphone
        "laptop" -> Icons.Rounded.Laptop
        "tv" -> Icons.Rounded.Tv
        "iot" -> Icons.Rounded.Router
        else -> Icons.Rounded.Devices
    }

    GlassCard(onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = statusColor, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.customName.ifBlank { device.hostname },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${device.ipAddress} • ${device.macAddress}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (device.downloadLimitMbps > 0 || device.usageLimitMb > 0) {
                    Text(
                        text = buildString {
                            if (device.downloadLimitMbps > 0) append("DL ${device.downloadLimitMbps.toInt()}M ")
                            if (device.usageLimitMb > 0) append("Cap ${device.usageLimitMb}MB")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = statusColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Icon(
                    imageVector = if (device.connectionType == "ethernet") Icons.Rounded.Cable else Icons.Rounded.Wifi,
                    contentDescription = device.connectionType,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SheetActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint)
            Text(label, style = MaterialTheme.typography.titleSmall, color = tint)
        }
    }
}
