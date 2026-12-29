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
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.data.local.SpeedTestEntity
import com.example.core.i18n.LocalAppStrings
import com.example.core.network.SpeedTestProgress
import com.example.ui.components.GlassCard
import com.example.ui.components.MetricMiniCard
import com.example.ui.components.NetworkStatusGauge
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun InternetTestScreen(
    state: SpeedTestProgress,
    history: List<SpeedTestEntity>,
    onBack: () -> Unit,
    onStartTest: () -> Unit
) {
    BackHandler { onBack() }
    val strings = LocalAppStrings.current
    val isRunning = state.stage in listOf("ping", "download", "upload")
    val formatter = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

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
                Text(strings.speedTestTitle, style = MaterialTheme.typography.headlineSmall)
            }
        }

        item {
            GlassCard {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NetworkStatusGauge(
                        progress = if (isRunning) state.progress else (state.downloadMbps / 100.0).toFloat().coerceIn(0f, 1f),
                        statusTitle = if (isRunning) state.stage.uppercase() else if (state.stage == "done") "DONE" else "READY",
                        centerMetric = if (state.currentMbps > 0) "%.1f".format(state.currentMbps) else "—",
                        centerUnit = "Mbps",
                        accentColor = CyanAccent,
                        isOnline = state.stage != "error"
                    )
                    if (isRunning) {
                        LinearProgressIndicator(
                            progress = { state.progress },
                            color = CyanAccent,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp))
                        )
                    }
                    state.errorMessage?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = onStartTest,
                        enabled = !isRunning,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("speed_test_start_btn")
                    ) {
                        Icon(Icons.Rounded.Speed, contentDescription = null)
                        Spacer(Modifier.padding(4.dp))
                        Text(if (isRunning) strings.testingNow else strings.startSpeedTest)
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricMiniCard(strings.pingMs, if (state.pingMs > 0) "%.0f ms".format(state.pingMs) else "—", Icons.Rounded.Timer, CyanAccent, true, Modifier.weight(1f))
                MetricMiniCard(strings.jitterMs, if (state.jitterMs > 0) "%.1f ms".format(state.jitterMs) else "—", Icons.Rounded.Waves, AmberWarning, true, Modifier.weight(1f))
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricMiniCard(strings.packetLossPct, if (state.stage == "done") "%.0f%%".format(state.packetLossPct) else "—", Icons.Rounded.NetworkCheck, EmeraldOnline, true, Modifier.weight(1f))
                MetricMiniCard(strings.stabilityScore, if (state.stabilityScore > 0) "${state.stabilityScore}%" else "—", Icons.Rounded.Speed, CyanAccent, true, Modifier.weight(1f))
            }
        }

        item { Text(strings.testHistory, style = MaterialTheme.typography.titleMedium) }

        if (history.isEmpty()) {
            item {
                GlassCard {
                    Text(strings.noTestHistory, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(history, key = { it.id }) { row ->
                GlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(
                                "↓ %.1f Mbps  •  ↑ %.1f Mbps".format(row.downloadMbps, row.uploadMbps),
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.titleSmall,
                                color = CyanAccent
                            )
                            Text(
                                "Ping %.0f ms • Jitter %.1f ms • Stability ${row.stabilityScore}%".format(row.pingMs, row.jitterMs),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(formatter.format(Date(row.timestamp)), fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
