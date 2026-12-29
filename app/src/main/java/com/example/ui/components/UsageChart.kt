package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.ElectricBlueBright

data class UsageBarPoint(
    val label: String,
    val downloadMb: Double,
    val uploadMb: Double
)

@Composable
fun UsageBarChart(
    points: List<UsageBarPoint>,
    modifier: Modifier = Modifier
) {
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    val maxVal = (points.maxOfOrNull { it.downloadMb + it.uploadMb } ?: 1.0).coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .padding(horizontal = 4.dp)
        ) {
            // Horizontal guide lines
            for (i in 0..3) {
                val y = size.height * (i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            if (points.isEmpty()) return@Canvas

            val slotWidth = size.width / points.size.toFloat()
            val barWidth = (slotWidth * 0.56f).coerceAtMost(28.dp.toPx())

            points.forEachIndexed { idx, pt ->
                val total = (pt.downloadMb + pt.uploadMb).toFloat()
                val frac = (total / maxVal.toFloat()).coerceIn(0.03f, 1f)
                val barHeight = size.height * frac
                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                val y = size.height - barHeight

                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(CyanAccent, ElectricBlueBright)),
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
        if (points.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                points.takeLast(7).forEach { pt ->
                    Text(
                        text = pt.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
