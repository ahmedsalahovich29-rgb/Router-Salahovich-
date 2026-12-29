package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.core.data.local.DeviceRecordEntity
import com.example.core.i18n.LocalAppStrings
import com.example.ui.components.GlassCard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeedControlScreen(
    devices: List<DeviceRecordEntity>,
    onBack: () -> Unit,
    onApplyLimit: (mac: String, dlMbps: Float, ulMbps: Float) -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    var selectedMac by remember(devices) { mutableStateOf(devices.firstOrNull()?.macAddress.orEmpty()) }
    val selectedDevice = devices.firstOrNull { it.macAddress == selectedMac }
    var downloadMbps by remember(selectedMac) { mutableFloatStateOf(selectedDevice?.downloadLimitMbps ?: 10f) }
    var uploadMbps by remember(selectedMac) { mutableFloatStateOf(selectedDevice?.uploadLimitMbps ?: 5f) }

    LazyColumn(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(strings.speedControlTitle, style = MaterialTheme.typography.headlineSmall)
            }
        }

        item {
            GlassCard(borderColor = AmberWarning.copy(alpha = 0.5f)) {
                Text(strings.qosNotice, style = MaterialTheme.typography.bodySmall, color = AmberWarning)
            }
        }

        item {
            GlassCard {
                Text(strings.selectDevice, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (devices.isEmpty()) {
                    Text(strings.noDevicesTitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        devices.forEach { dev ->
                            FilterChip(
                                selected = selectedMac == dev.macAddress,
                                onClick = { selectedMac = dev.macAddress },
                                label = { Text(dev.customName.ifBlank { dev.hostname }) }
                            )
                        }
                    }
                }
            }
        }

        if (selectedDevice != null) {
            item {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.downloadLimitMbps, style = MaterialTheme.typography.titleSmall)
                        Text("${downloadMbps.toInt()} Mbps", fontFamily = JetBrainsMonoFontFamily, color = CyanAccent)
                    }
                    Slider(
                        value = downloadMbps,
                        onValueChange = { downloadMbps = it },
                        valueRange = 0f..200f
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.uploadLimitMbps, style = MaterialTheme.typography.titleSmall)
                        Text("${uploadMbps.toInt()} Mbps", fontFamily = JetBrainsMonoFontFamily, color = CyanAccent)
                    }
                    Slider(
                        value = uploadMbps,
                        onValueChange = { uploadMbps = it },
                        valueRange = 0f..100f
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onApplyLimit(selectedDevice.macAddress, downloadMbps, uploadMbps) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Speed, contentDescription = null)
                        Spacer(Modifier.padding(4.dp))
                        Text(strings.applySpeedLimit)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            downloadMbps = 0f
                            uploadMbps = 0f
                            onApplyLimit(selectedDevice.macAddress, 0f, 0f)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.removeLimit)
                    }
                }
            }
        }
    }
}
