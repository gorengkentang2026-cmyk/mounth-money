package com.keuangan.bulanan.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.keuangan.bulanan.data.model.DailyPointDto
import kotlin.math.max

@Composable
fun MonthlyIncomeExpenseChart(
    days: List<DailyPointDto>,
    modifier: Modifier = Modifier
) {
    val incomeColor = Color(0xFF22C55E)
    val expenseColor = Color(0xFFEF4444)
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Grafik Pemasukan & Pengeluaran (1 Bulan)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendItem(color = incomeColor, label = "Pemasukan")
                LegendItem(color = expenseColor, label = "Pengeluaran")
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (days.isEmpty()) {
                Text("Belum ada data grafik bulan ini", style = MaterialTheme.typography.bodySmall)
            } else {
                val maxVal = max(
                    1.0,
                    days.maxOf { max(it.income, it.expense) }
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    val chartHeight = size.height - 16f
                    val groupWidth = size.width / days.size.coerceAtLeast(1)
                    val barWidth = (groupWidth * 0.36f).coerceAtLeast(2f)

                    // Horizontal guide lines
                    for (i in 0..3) {
                        val y = chartHeight * (i / 3f)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                    }

                    days.forEachIndexed { index, point ->
                        val baseX = index * groupWidth
                        val incH = ((point.income / maxVal) * chartHeight).toFloat()
                        val expH = ((point.expense / maxVal) * chartHeight).toFloat()

                        if (incH > 0f) {
                            drawRect(
                                color = incomeColor,
                                topLeft = Offset(baseX + groupWidth * 0.1f, chartHeight - incH),
                                size = Size(barWidth, incH)
                            )
                        }
                        if (expH > 0f) {
                            drawRect(
                                color = expenseColor,
                                topLeft = Offset(baseX + groupWidth * 0.5f, chartHeight - expH),
                                size = Size(barWidth, expH)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Tgl 1", style = MaterialTheme.typography.labelSmall)
                    Text("Tgl ${days.size / 2}", style = MaterialTheme.typography.labelSmall)
                    Text("Tgl ${days.size}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(2.dp))
        )
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}
