package com.keuangan.bulanan.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.keuangan.bulanan.data.model.DailyPointDto
import com.keuangan.bulanan.data.model.MonthlyHistoryDto
import com.keuangan.bulanan.ui.theme.AppStrings
import com.keuangan.bulanan.viewmodel.formatRupiah
import kotlin.math.max

@Composable
fun MonthlyIncomeExpenseChart(
    days: List<DailyPointDto>,
    monthlyHistory: List<MonthlyHistoryDto>,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf("daily") }
    var selectedIndex by remember(days, monthlyHistory, mode) { mutableStateOf<Int?>(null) }

    val incomeColor = Color(0xFF22C55E)
    val expenseColor = Color(0xFFEF4444)
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    val highlightColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

    val monthlyChronological = remember(monthlyHistory) {
        monthlyHistory.sortedBy { it.month }.takeLast(12)
    }

    val weeklyBars = remember(days) {
        days.chunked(7).mapIndexed { idx, chunk ->
            val label = "M${idx + 1} (${shortDateLabel(chunk.first().date)}-${shortDateLabel(chunk.last().date)})"
            Triple(label, chunk.sumOf { it.income }, chunk.sumOf { it.expense })
        }
    }

    val bars: List<Triple<String, Double, Double>> = when (mode) {
        "daily" -> days.map { Triple(it.date, it.income, it.expense) }
        "weekly" -> weeklyBars
        else -> monthlyChronological.map { Triple(it.month, it.totalIncome, it.totalExpense) }
    }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = when (mode) {
                    "daily" -> strings.dailyChart
                    "weekly" -> strings.weeklyChart
                    else -> strings.monthlyChart
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = mode == "daily",
                    onClick = { mode = "daily" },
                    label = { Text(strings.perDay) }
                )
                FilterChip(
                    selected = mode == "weekly",
                    onClick = { mode = "weekly" },
                    label = { Text(strings.perWeek) }
                )
                FilterChip(
                    selected = mode == "monthly",
                    onClick = { mode = "monthly" },
                    label = { Text(strings.perMonth) }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendItem(color = incomeColor, label = strings.income)
                LegendItem(color = expenseColor, label = strings.expense)
            }

            // Detail box for tapped bar (or latest non-zero bar hint)
            val activeBar = selectedIndex?.let { bars.getOrNull(it) }
            if (activeBar != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "Detail Tanggal: ${activeBar.first}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Masuk: ${formatRupiah(activeBar.second)}", color = Color(0xFF16A34A), style = MaterialTheme.typography.bodySmall)
                            Text("Keluar: ${formatRupiah(activeBar.third)}", color = Color(0xFFDC2626), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            } else if (bars.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ketuk batang grafik untuk melihat tanggal & nominal rinci",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (bars.isEmpty()) {
                Text(
                    text = if (mode == "daily") "Belum ada data grafik harian" else "Belum ada data grafik bulanan",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                val maxVal = max(1.0, bars.maxOf { max(it.second, it.third) })

                Row(modifier = Modifier.fillMaxWidth()) {
                    // Y-Axis Nominal Labels
                    Column(
                        modifier = Modifier
                            .height(180.dp)
                            .padding(end = 6.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(compactRupiah(maxVal), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(compactRupiah(maxVal * 0.5), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Rp 0", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(180.dp)
                            .pointerInput(bars) {
                                detectTapGestures { offset ->
                                    val groupWidth = size.width.toFloat() / bars.size.coerceAtLeast(1)
                                    val idx = (offset.x / groupWidth).toInt().coerceIn(0, bars.lastIndex)
                                    selectedIndex = idx
                                }
                            }
                    ) {
                        val chartHeight = size.height - 10f
                        val groupWidth = size.width / bars.size.coerceAtLeast(1)
                        val barWidth = (groupWidth * 0.36f).coerceIn(2f, 26f)

                        for (i in 0..2) {
                            val y = chartHeight * (i / 2f)
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1f
                            )
                        }

                        bars.forEachIndexed { index, (_, inc, exp) ->
                            val baseX = index * groupWidth
                            if (selectedIndex == index) {
                                drawRect(
                                    color = highlightColor,
                                    topLeft = Offset(baseX, 0f),
                                    size = Size(groupWidth, chartHeight)
                                )
                            }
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
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 48.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(shortDateLabel(bars.first().first), style = MaterialTheme.typography.labelSmall)
                    if (bars.size > 2) {
                        Text(shortDateLabel(bars[bars.size / 2].first), style = MaterialTheme.typography.labelSmall)
                    }
                    if (bars.size > 1) {
                        Text(shortDateLabel(bars.last().first), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

private fun shortDateLabel(dateStr: String): String {
    return if (dateStr.length == 10) "${dateStr.substring(8, 10)}/${dateStr.substring(5, 7)}" else dateStr
}

private fun compactRupiah(value: Double): String {
    return when {
        value >= 1_000_000_000 -> "Rp %.1fM".format(value / 1_000_000_000.0)
        value >= 1_000_000 -> "Rp %.1fjt".format(value / 1_000_000.0)
        value >= 1_000 -> "Rp %.0frb".format(value / 1_000.0)
        else -> "Rp %.0f".format(value)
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
