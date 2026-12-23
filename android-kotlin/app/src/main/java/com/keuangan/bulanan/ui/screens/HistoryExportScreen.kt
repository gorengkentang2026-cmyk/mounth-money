package com.keuangan.bulanan.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.keuangan.bulanan.data.model.MonthlyHistoryDto
import com.keuangan.bulanan.data.model.UserDto
import com.keuangan.bulanan.ui.theme.AppStrings
import com.keuangan.bulanan.viewmodel.formatRupiah

@Composable
fun HistoryExportScreen(
    user: UserDto?,
    strings: AppStrings,
    selectedMonth: String,
    lastDailyBackupDate: String,
    history: List<MonthlyHistoryDto>,
    onDownloadExcel: () -> Unit,
    onDownloadPdf: () -> Unit,
    onBackupToDrive: (Uri) -> Unit,
    onRestoreFromDrive: (Uri) -> Unit,
    onResetHistory: () -> Unit
) {
    var showResetHistoryConfirm by remember { mutableStateOf(false) }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onBackupToDrive(uri)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreFromDrive(uri)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Export & Backup
        item {
            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${strings.exportReport} ($selectedMonth)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = onDownloadExcel, modifier = Modifier.weight(1f)) {
                            Text(strings.downloadExcel)
                        }
                        OutlinedButton(onClick = onDownloadPdf, modifier = Modifier.weight(1f)) {
                            Text(strings.downloadPdf)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { backupLauncher.launch("finansialku_backup_${user?.email ?: "data"}.json") },
                            modifier = Modifier.weight(1f)
                        ) { Text(strings.backupDriveBtn) }
                        OutlinedButton(
                            onClick = { restoreLauncher.launch(arrayOf("application/json")) },
                            modifier = Modifier.weight(1f)
                        ) { Text(strings.restoreBackupBtn) }
                    }
                    Text(
                        text = "${strings.autoBackupActive}${if (lastDailyBackupDate.isNotBlank()) " ($lastDailyBackupDate)" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF16A34A)
                    )
                    OutlinedButton(
                        onClick = { showResetHistoryConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(strings.resetHistoryBtn)
                    }
                }
            }
        }

        item {
            Text(strings.monthlyHistory, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }

        if (history.isEmpty()) {
            item { Text(strings.emptyHistory) }
        } else {
            items(history, key = { it.month }) { item ->
                val ratio = if (item.totalIncome > 0) (item.totalExpense / item.totalIncome).toFloat().coerceIn(0f, 1f) else 0f
                val isNetPos = item.net >= 0
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                    Text(
                                        text = item.month,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = "${item.transactionCount} trx",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(strings.endingBalance, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatRupiah(item.endingBalance), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (ratio <= 0.75f) Color(0xFF16A34A) else Color(0xFFDC2626),
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("↗ ${formatRupiah(item.totalIncome)}", color = Color(0xFF16A34A), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text("↘ ${formatRupiah(item.totalExpense)}", color = Color(0xFFDC2626), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = (if (isNetPos) "+" else "") + formatRupiah(item.net),
                                color = if (isNetPos) Color(0xFF16A34A) else Color(0xFFDC2626),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showResetHistoryConfirm) {
        AlertDialog(
            onDismissRequest = { showResetHistoryConfirm = false },
            title = { Text("Reset Semua Riwayat?") },
            text = { Text("Apakah Anda yakin ingin menghapus SELURUH riwayat transaksi dan planning secara permanen? Tindakan ini tidak dapat dibatalkan.") },
            confirmButton = {
                Button(
                    onClick = {
                        showResetHistoryConfirm = false
                        onResetHistory()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Ya, Bersihkan Semua") }
            },
            dismissButton = {
                TextButton(onClick = { showResetHistoryConfirm = false }) { Text(strings.cancel) }
            }
        )
    }
}
