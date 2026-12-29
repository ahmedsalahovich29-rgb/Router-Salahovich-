package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.network.DiscoveredNetworkInfo
import com.example.core.network.RouterCompatibilityEngine
import com.example.ui.components.CapabilityBadge
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingDiscoveryScreen(
    networkInfo: DiscoveredNetworkInfo,
    onBack: () -> Unit,
    onRediscover: (String?) -> Unit,
    onVerifyAndSave: (displayName: String, vendorId: String, model: String, gatewayIp: String, user: String, pass: String) -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val lang = LocalAppLanguage.current

    var selectedVendorId by remember(networkInfo.detectedVendorId) { mutableStateOf(networkInfo.detectedVendorId) }
    var gatewayIp by remember(networkInfo.gatewayIp) { mutableStateOf(networkInfo.gatewayIp.ifBlank { "192.168.1.1" }) }
    var modelName by remember { mutableStateOf(networkInfo.pageTitle.take(40)) }
    var username by remember { mutableStateOf("admin") }
    var password by remember { mutableStateOf("") }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> onRediscover(gatewayIp) }

    val vendorSpec = RouterCompatibilityEngine.findById(selectedVendorId)
    val caps = RouterCompatibilityEngine.getCapabilities(selectedVendorId, networkInfo.detectedProtocol)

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
                Text(strings.discoveryTitle, style = MaterialTheme.typography.headlineSmall)
            }
        }

        // Step 1: Permissions
        item {
            GlassCard {
                Text(strings.discoveryStepPerm, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        permLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(strings.requestLocationPerm)
                }
            }
        }

        // Step 2: Detect Gateway & Brand
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.discoveryStepDetect, style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = { onRediscover(gatewayIp) }) {
                        Icon(Icons.Rounded.Radar, contentDescription = strings.refresh, tint = CyanAccent)
                    }
                }
                Text(
                    "${strings.detectedGateway}: ${networkInfo.gatewayIp.ifBlank { "—" }} • Ports: ${networkInfo.openPorts.joinToString(", ").ifBlank { "none" }}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent
                )
                Spacer(Modifier.height(8.dp))
                Text(strings.selectVendor, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RouterCompatibilityEngine.supportedVendors.forEach { spec ->
                        FilterChip(
                            selected = selectedVendorId == spec.id,
                            onClick = {
                                selectedVendorId = spec.id
                                if (gatewayIp.isBlank()) gatewayIp = spec.defaultGateways.first()
                            },
                            label = { Text(spec.name) }
                        )
                    }
                }
            }
        }

        // Compatibility Report
        item {
            GlassCard {
                Text(strings.compatibilityReport, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (lang == AppLanguage.AR) caps.protocolNoteAr else caps.protocolNoteEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CapabilityBadge("Devices", caps.supportsDeviceList)
                    CapabilityBadge("Block", caps.supportsBlockDevice)
                    CapabilityBadge("Speed/QoS", caps.supportsSpeedLimit)
                    CapabilityBadge("Wi-Fi", caps.supportsWifiSettings)
                    CapabilityBadge("Guest", caps.supportsGuestNetwork)
                    CapabilityBadge("Reboot", caps.supportsReboot)
                }
            }
        }

        // Step 3: Manual IP + Credentials
        item {
            GlassCard {
                Text(strings.discoveryStepAuth, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = gatewayIp,
                    onValueChange = { gatewayIp = it },
                    label = { Text(strings.manualIpLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = { Text(strings.routerModelOptional) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text(strings.adminUserLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(strings.adminPassLabel) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        onVerifyAndSave(vendorSpec.name, selectedVendorId, modelName, gatewayIp, username, password)
                        onBack()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier.fillMaxWidth().testTag("discovery_save_button")
                ) {
                    Icon(Icons.Rounded.Router, contentDescription = null)
                    Spacer(Modifier.padding(4.dp))
                    Text(strings.testAndConnectBtn)
                }
            }
        }
    }
}
