package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.data.local.QuotaConfigEntity
import com.example.core.data.local.UsageSnapshotEntity
import com.example.core.i18n.LocalAppStrings
import com.example.ui.components.GlassCard
import com.example.ui.components.UsageBarChart
import com.example.ui.components.UsageBarPoint
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.RoseDanger
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun UsageScreen(
    snapshots: List<UsageSnapshotEntity>,
    quotaConfig: QuotaConfigEntity,
    onSaveQuota: (totalGb: Double, cycleDay: Int, a50: Boolean, a75: Boolean, a90: Boolean, a100: Boolean) -> Unit,
    onLogUsage: (downloadMb: Double, uploadMb: Double) -> Unit
) {
    val strings = LocalAppStrings.current
    var range by remember { mutableStateOf("weekly") }
    var showEditQuota by remember { mutableStateOf(false) }
    var showLogDialog by remember { mutableStateOf(false) }

    val totalDlGb = snapshots.sumOf { it.downloadMb } / 1024.0
    val totalUlGb = snapshots.sumOf { it.uploadMb } / 1024.0
    val totalUsedGb = totalDlGb + totalUlGb
    val remainingGb = (quotaConfig.totalQuotaGb - totalUsedGb).coerceAtLeast(0.0)
    val pct = if (quotaConfig.totalQuotaGb > 0) (totalUsedGb / quotaConfig.totalQuotaGb).toFloat().coerceIn(0f, 1f) else 0f

    val today = LocalDate.now()
    val cycleStart = remember(quotaConfig.cycleStartDay, today) {
        val day = quotaConfig.cycleStartDay.coerceIn(1, 28)
        val candidate = today.withDayOfMonth(day)
        if (candidate.isAfter(today)) candidate.minusMonths(1) else candidate
    }
    val renewalDate = cycleStart.plusMonths(1)
    val dateFmt = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }

    val chartPoints = remember(snapshots, range) {
        val daysCount = when (range) {
            "daily" -> 1
            "weekly" -> 7
            else -> 30
        }
        val grouped = snapshots.groupBy { it.dateEpochDay }
        (daysCount - 1 downTo 0).map { offset ->
            val d = today.minusDays(offset.toLong())
            val rows = grouped[d.toEpochDay()].orEmpty()
            UsageBarPoint(
                label = "${d.dayOfMonth}/${d.monthValue}",
                downloadMb = rows.sumOf { it.downloadMb },
                uploadMb = rows.sumOf { it.uploadMb }
            )
        }
    }

    LazyColumn(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.usageTitle, style = MaterialTheme.typography.headlineSmall)
                OutlinedButton(
                    onClick = { showEditQuota = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("usage_edit_quota_btn")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null)
                    Spacer(Modifier.padding(2.dp))
                    Text(strings.editQuotaBtn)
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
                    Column {
                        Text(strings.remainingQuota, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "%.2f GB".format(remainingGb),
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.headlineMedium,
                            color = CyanAccent
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${strings.totalUsage}: %.2f GB".format(totalUsedGb), style = MaterialTheme.typography.labelLarge)
                        Text(
                            "↓ %.2f GB  •  ↑ %.2f GB".format(totalDlGb, totalUlGb),
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { pct },
                    color = when {
                        pct >= 0.9f -> RoseDanger
                        pct >= 0.75f -> AmberWarning
                        else -> CyanAccent
                    },
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${strings.cycleStart}: ${cycleStart.format(dateFmt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${strings.renewalDate}: ${renewalDate.format(dateFmt)}", style = MaterialTheme.typography.bodySmall, color = CyanAccent)
                }
                Spacer(Modifier.height(8.dp))
                Text(strings.quotaDisclaimer, style = MaterialTheme.typography.bodySmall, color = AmberWarning)
            }
        }

        item {
            GlassCard {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("daily" to strings.daily, "weekly" to strings.weekly, "monthly" to strings.monthly).forEach { (k, label) ->
                        FilterChip(selected = range == k, onClick = { range = k }, label = { Text(label) })
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (snapshots.isEmpty()) {
                    Text(strings.noUsageData, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    UsageBarChart(points = chartPoints.takeLast(7))
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { showLogDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    modifier = Modifier.fillMaxWidth().testTag("usage_log_reading_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.padding(4.dp))
                    Text(strings.logUsageEntry)
                }
            }
        }

        item {
            GlassCard {
                Text(strings.quotaAlertsTitle, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                AlertToggleRow("50%", quotaConfig.alert50) { onSaveQuota(quotaConfig.totalQuotaGb, quotaConfig.cycleStartDay, it, quotaConfig.alert75, quotaConfig.alert90, quotaConfig.alert100) }
                AlertToggleRow("75%", quotaConfig.alert75) { onSaveQuota(quotaConfig.totalQuotaGb, quotaConfig.cycleStartDay, quotaConfig.alert50, it, quotaConfig.alert90, quotaConfig.alert100) }
                AlertToggleRow("90%", quotaConfig.alert90) { onSaveQuota(quotaConfig.totalQuotaGb, quotaConfig.cycleStartDay, quotaConfig.alert50, quotaConfig.alert75, it, quotaConfig.alert100) }
                AlertToggleRow("100%", quotaConfig.alert100) { onSaveQuota(quotaConfig.totalQuotaGb, quotaConfig.cycleStartDay, quotaConfig.alert50, quotaConfig.alert75, quotaConfig.alert90, it) }
            }
        }
    }

    if (showEditQuota) {
        var gb by remember { mutableStateOf(quotaConfig.totalQuotaGb.toInt().toString()) }
        var day by remember { mutableStateOf(quotaConfig.cycleStartDay.toString()) }
        AlertDialog(
            onDismissRequest = { showEditQuota = false },
            title = { Text(strings.editQuotaBtn) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = gb, onValueChange = { gb = it.filter(Char::isDigit) }, label = { Text(strings.totalQuotaGb) }, singleLine = true)
                    OutlinedTextField(value = day, onValueChange = { day = it.filter(Char::isDigit) }, label = { Text(strings.cycleStartDay) }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveQuota(
                        gb.toDoubleOrNull() ?: quotaConfig.totalQuotaGb,
                        day.toIntOrNull() ?: quotaConfig.cycleStartDay,
                        quotaConfig.alert50, quotaConfig.alert75, quotaConfig.alert90, quotaConfig.alert100
                    )
                    showEditQuota = false
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showEditQuota = false }) { Text(strings.cancel) } }
        )
    }

    if (showLogDialog) {
        var dlMb by remember { mutableStateOf("") }
        var ulMb by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            title = { Text(strings.logUsageEntry) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = dlMb, onValueChange = { dlMb = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("${strings.downloadUsage} (MB)") }, singleLine = true)
                    OutlinedTextField(value = ulMb, onValueChange = { ulMb = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("${strings.uploadUsage} (MB)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onLogUsage(dlMb.toDoubleOrNull() ?: 0.0, ulMb.toDoubleOrNull() ?: 0.0)
                    showLogDialog = false
                }) { Text(strings.save) }
            },
            dismissButton = { TextButton(onClick = { showLogDialog = false }) { Text(strings.cancel) } }
        )
    }
}

@Composable
private fun AlertToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.titleSmall)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
