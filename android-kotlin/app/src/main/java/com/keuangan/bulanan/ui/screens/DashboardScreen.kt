package com.keuangan.bulanan.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.keuangan.bulanan.ui.components.MonthlyIncomeExpenseChart
import com.keuangan.bulanan.ui.theme.AppStrings
import com.keuangan.bulanan.viewmodel.UiState
import com.keuangan.bulanan.viewmodel.formatRupiah

@Composable
fun DashboardScreen(state: UiState, strings: AppStrings) {
    val summary = state.summary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Saldo Utama
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(strings.totalBalance, style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatRupiah(summary?.totalBalance ?: 0.0),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${state.selectedMonth}: ${formatRupiah(summary?.monthNet ?: 0.0)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = strings.income,
                value = formatRupiah(summary?.monthIncome ?: 0.0),
                accent = Color(0xFF16A34A),
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = strings.expense,
                value = formatRupiah(summary?.monthExpense ?: 0.0),
                accent = Color(0xFFDC2626),
                modifier = Modifier.weight(1f)
            )
        }

        StatCard(
            title = "${strings.purchasePlanTotal} (${summary?.plannedCount ?: 0})",
            value = formatRupiah(summary?.plannedTotal ?: 0.0),
            accent = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth()
        )

        MonthlyIncomeExpenseChart(
            days = state.dailyPoints,
            monthlyHistory = state.monthlyHistory,
            strings = strings
        )

        if (state.categories.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Ringkasan Kategori (${state.selectedMonth})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    state.categories.take(6).forEach { cat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${cat.category} (${if (cat.type == "income") "Masuk" else "Keluar"})")
                            Text(formatRupiah(cat.total), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}
