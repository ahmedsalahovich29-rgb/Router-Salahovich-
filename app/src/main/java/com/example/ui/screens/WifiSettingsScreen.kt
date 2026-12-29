package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.network.DiscoveredNetworkInfo
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WifiSettingsScreen(
    networkInfo: DiscoveredNetworkInfo,
    onApplyWifi: (ssid: String, password: String, hidden: Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    var enable24 by remember { mutableStateOf(true) }
    var enable5 by remember { mutableStateOf(true) }
    var ssid by remember(networkInfo.wifiSsid) { mutableStateOf(networkInfo.wifiSsid) }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var hideNetwork by remember { mutableStateOf(false) }
    var selectedChannel by remember { mutableStateOf("Auto") }
    var securityMode by remember { mutableStateOf("WPA2/WPA3") }
    var guestEnabled by remember { mutableStateOf(false) }
    var guestPassword by remember { mutableStateOf("") }
    var showConfirmDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(strings.wifiTitle, style = MaterialTheme.typography.headlineSmall)
                Text(strings.wifiCapabilityNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.wifiEnable24, style = MaterialTheme.typography.titleSmall)
                    Switch(checked = enable24, onCheckedChange = { enable24 = it })
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.wifiEnable5, style = MaterialTheme.typography.titleSmall)
                    Switch(checked = enable5, onCheckedChange = { enable5 = it })
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = ssid,
                    onValueChange = { ssid = it },
                    label = { Text(strings.ssidLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(strings.passwordLabel) },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = "Toggle password visibility"
                            )
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.hideNetwork, style = MaterialTheme.typography.titleSmall)
                    Switch(checked = hideNetwork, onCheckedChange = { hideNetwork = it })
                }
            }
        }

        item {
            GlassCard {
                Text(strings.channelLabel, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Auto", "1", "6", "11", "36", "44").forEach { ch ->
                        FilterChip(selected = selectedChannel == ch, onClick = { selectedChannel = ch }, label = { Text(ch) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(strings.securityModeLabel, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("WPA2/WPA3", "WPA2-PSK", "WPA3-SAE").forEach { sec ->
                        FilterChip(selected = securityMode == sec, onClick = { securityMode = sec }, label = { Text(sec) })
                    }
                }
            }
        }

        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.guestNetworkTitle, style = MaterialTheme.typography.titleMedium, color = CyanAccent)
                    Switch(checked = guestEnabled, onCheckedChange = { guestEnabled = it })
                }
                if (guestEnabled) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = guestPassword,
                        onValueChange = { guestPassword = it },
                        label = { Text(strings.guestPasswordLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Button(
                onClick = { showConfirmDialog = true },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("wifi_apply_button")
            ) {
                Icon(Icons.Rounded.Wifi, contentDescription = null)
                Spacer(Modifier.padding(4.dp))
                Text(strings.applyWifiChanges)
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            title = { Text(strings.confirmDisconnectTitle) },
            text = { Text(strings.confirmDisconnectBody) },
            confirmButton = {
                Button(onClick = {
                    showConfirmDialog = false
                    onApplyWifi(ssid.trim(), password, hideNetwork)
                }) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
