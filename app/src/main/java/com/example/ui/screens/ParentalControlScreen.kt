package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.unit.dp
import com.example.core.data.local.DeviceRecordEntity
import com.example.core.data.local.ParentalRuleEntity
import com.example.core.i18n.LocalAppStrings
import com.example.ui.components.GlassCard
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ParentalControlScreen(
    rules: List<ParentalRuleEntity>,
    devices: List<DeviceRecordEntity>,
    onBack: () -> Unit,
    onAddRule: (mac: String, label: String, startH: Int, startM: Int, endH: Int, endM: Int, blockDns: Boolean, note: String) -> Unit,
    onToggleRule: (id: Long, enabled: Boolean) -> Unit,
    onDeleteRule: (id: Long) -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(strings.parentalTitle, style = MaterialTheme.typography.headlineSmall)
            }
        }

        item {
            GlassCard {
                Text(strings.parentalDisclaimer, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.padding(4.dp))
                    Text(strings.addRuleBtn)
                }
            }
        }

        item {
            Text(strings.parentalLogTitle, style = MaterialTheme.typography.titleMedium)
        }

        if (rules.isEmpty()) {
            item {
                GlassCard {
                    Text(strings.noParentalRules, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(rules, key = { it.id }) { rule ->
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rule.deviceLabel, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${"%02d:%02d".format(rule.startHour, rule.startMinute)} → ${"%02d:%02d".format(rule.endHour, rule.endMinute)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent
                            )
                            if (rule.blockAdultDns) {
                                Text(strings.blockAdultDns, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(checked = rule.enabled, onCheckedChange = { onToggleRule(rule.id, it) })
                            IconButton(onClick = { onDeleteRule(rule.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var label by remember { mutableStateOf(devices.firstOrNull()?.let { it.customName.ifBlank { it.hostname } } ?: "") }
        var startHour by remember { mutableStateOf("23") }
        var endHour by remember { mutableStateOf("07") }
        var blockDns by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(strings.addRuleBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text(strings.selectDevice) }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = startHour, onValueChange = { startHour = it.filter(Char::isDigit) }, label = { Text("Start H") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = endHour, onValueChange = { endHour = it.filter(Char::isDigit) }, label = { Text("End H") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.blockAdultDns, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(checked = blockDns, onCheckedChange = { blockDns = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val mac = devices.firstOrNull { it.customName == label || it.hostname == label }?.macAddress ?: "RULE:${System.currentTimeMillis()}"
                    onAddRule(
                        mac, label,
                        (startHour.toIntOrNull() ?: 23).coerceIn(0, 23), 0,
                        (endHour.toIntOrNull() ?: 7).coerceIn(0, 23), 0,
                        blockDns, ""
                    )
                    showAddDialog = false
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text(strings.cancel) } }
        )
    }
}
