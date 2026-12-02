package com.keuangan.bulanan.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.keuangan.bulanan.BuildConfig
import com.keuangan.bulanan.data.model.MonthlyHistoryDto
import com.keuangan.bulanan.data.model.UserDto
import com.keuangan.bulanan.viewmodel.formatRupiah

@Composable
fun HistoryExportScreen(
    user: UserDto?,
    selectedMonth: String,
    themeMode: String,
    history: List<MonthlyHistoryDto>,
    onDownloadExcel: () -> Unit,
    onDownloadPdf: () -> Unit,
    onThemeChange: (String) -> Unit,
    onLinkGoogle: () -> Unit,
    onLogout: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Export Laporan ($selectedMonth)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = onDownloadExcel, modifier = Modifier.weight(1f)) {
                            Text("Download Excel")
                        }
                        OutlinedButton(onClick = onDownloadPdf, modifier = Modifier.weight(1f)) {
                            Text("Download PDF")
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tampilan & Akun", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Finansialku v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Pengguna: ${user?.name ?: "-"} (${user?.email ?: "-"})", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("system" to "Sistem", "light" to "Terang", "dark" to "Gelap").forEach { (mode, label) ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                label = { Text(label) }
                            )
                        }
                    }
                    if (user?.googleLinked == true) {
                        Text(
                            "Terhubung ke Google: ${user.email}",
                            color = Color(0xFF16A34A),
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        OutlinedButton(onClick = onLinkGoogle, modifier = Modifier.fillMaxWidth()) {
                            Text("Sambungkan dengan Akun Google")
                        }
                    }
                    Button(
                        onClick = onLogout,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Keluar / Ganti Akun")
                    }
                }
            }
        }

        item {
            Text("Riwayat Bulanan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (history.isEmpty()) {
            item { Text("Belum ada riwayat transaksi bulanan.") }
        } else {
            items(history, key = { it.month }) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(item.month, fontWeight = FontWeight.Bold)
                            Text("Saldo Akhir: ${formatRupiah(item.endingBalance)}", fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Masuk: ${formatRupiah(item.totalIncome)}", color = Color(0xFF16A34A), style = MaterialTheme.typography.bodySmall)
                            Text("Keluar: ${formatRupiah(item.totalExpense)}", color = Color(0xFFDC2626), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
