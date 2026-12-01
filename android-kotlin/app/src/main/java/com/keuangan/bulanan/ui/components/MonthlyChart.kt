package com.keuangan.bulanan.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.keuangan.bulanan.data.model.DailyPointDto
import com.keuangan.bulanan.data.model.MonthlyHistoryDto
import kotlin.math.max

@Composable
fun MonthlyIncomeExpenseChart(
    days: List<DailyPointDto>,
    monthlyHistory: List<MonthlyHistoryDto>,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf("daily") } // "daily" or "monthly"
    val incomeColor = Color(0xFF22C55E)
    val expenseColor = Color(0xFFEF4444)
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)

    val monthlyChronological = remember(monthlyHistory) {
        monthlyHistory.sortedBy { it.month }.takeLast(12)
    }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (mode == "daily") "Grafik Per Hari" else "Grafik Per Bulan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = mode == "daily",
                        onClick = { mode = "daily" },
                        label = { Text("Per Hari") }
                    )
                    FilterChip(
                        selected = mode == "monthly",
                        onClick = { mode = "monthly" },
                        label = { Text("Per Bulan") }
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendItem(color = incomeColor, label = "Pemasukan")
                LegendItem(color = expenseColor, label = "Pengeluaran")
            }
            Spacer(modifier = Modifier.height(12.dp))

            val bars: List<Triple<String, Double, Double>> = if (mode == "daily") {
                days.map { Triple(it.day.toString(), it.income, it.expense) }
            } else {
                monthlyChronological.map { Triple(it.month, it.totalIncome, it.totalExpense) }
            }

            if (bars.isEmpty()) {
                Text(
                    text = if (mode == "daily") "Belum ada data grafik harian" else "Belum ada data grafik bulanan",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                val maxVal = max(1.0, bars.maxOf { max(it.second, it.third) })
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    val chartHeight = size.height - 16f
                    val groupWidth = size.width / bars.size.coerceAtLeast(1)
                    val barWidth = (groupWidth * 0.36f).coerceIn(2f, 28f)

                    for (i in 0..3) {
                        val y = chartHeight * (i / 3f)
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                    }

                    bars.forEachIndexed { index, (_, inc, exp) ->
                        val baseX = index * groupWidth
                        val incH = ((inc / maxVal) * chartHeight).toFloat()
                        val expH = ((exp / maxVal) * chartHeight).toFloat()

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
                    if (mode == "daily") {
                        Text("Tgl 1", style = MaterialTheme.typography.labelSmall)
                        Text("Tgl ${bars.size / 2}", style = MaterialTheme.typography.labelSmall)
                        Text("Tgl ${bars.size}", style = MaterialTheme.typography.labelSmall)
                    } else {
                        Text(bars.first().first, style = MaterialTheme.typography.labelSmall)
                        if (bars.size > 2) {
                            Text(bars[bars.size / 2].first, style = MaterialTheme.typography.labelSmall)
                        }
                        if (bars.size > 1) {
                            Text(bars.last().first, style = MaterialTheme.typography.labelSmall)
                        }
                    }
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
