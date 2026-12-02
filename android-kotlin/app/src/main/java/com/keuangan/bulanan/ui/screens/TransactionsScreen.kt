package com.keuangan.bulanan.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.keuangan.bulanan.data.model.TransactionDto
import com.keuangan.bulanan.ui.components.ThousandSeparatorVisualTransformation
import com.keuangan.bulanan.ui.theme.AppStrings
import com.keuangan.bulanan.viewmodel.formatRupiah
import java.time.LocalDate

@Composable
fun TransactionsScreen(
    transactions: List<TransactionDto>,
    strings: AppStrings,
    onAddTransaction: (type: String, title: String, category: String, amount: Double, date: String) -> Unit,
    onDeleteTransaction: (Int) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Transaksi")
            }
        }
    ) { padding ->
        if (transactions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Belum ada transaksi di bulan ini")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(transactions, key = { it.id }) { tx ->
                    val isIncome = tx.type == "income"
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.title, fontWeight = FontWeight.Bold)
                                Text(
                                    "${tx.txDate} • ${tx.category}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = (if (isIncome) "+" else "-") + formatRupiah(tx.amount),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isIncome) Color(0xFF16A34A) else Color(0xFFDC2626)
                                )
                                IconButton(onClick = { onDeleteTransaction(tx.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Hapus")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        val presetCategories = listOf(
            "Keperluan Rumah Tangga",
            "Tagihan Rutin",
            "Transportasi",
            "Hiburan",
            "Keagamaan",
            "Sekolah",
            "Gaji / Penghasilan",
            "Lainnya"
        )
        var type by remember { mutableStateOf("expense") }
        var title by remember { mutableStateOf("") }
        var selectedPreset by remember { mutableStateOf("Keperluan Rumah Tangga") }
        var customCategory by remember { mutableStateOf("") }
        var amountDigits by remember { mutableStateOf("") }
        var txDate by remember { mutableStateOf(LocalDate.now().toString()) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(strings.addTransaction) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TypeToggleButton(
                            label = strings.expense,
                            selected = type == "expense",
                            onClick = { type = "expense" },
                            modifier = Modifier.weight(1f)
                        )
                        TypeToggleButton(
                            label = strings.income,
                            selected = type == "income",
                            onClick = { type = "income" },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Judul") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Kategori:", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(presetCategories) { cat ->
                            FilterChip(
                                selected = selectedPreset == cat,
                                onClick = { selectedPreset = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                    if (selectedPreset == "Lainnya") {
                        OutlinedTextField(
                            value = customCategory,
                            onValueChange = { customCategory = it },
                            label = { Text("Keterangan / Kategori Lainnya") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = amountDigits,
                        onValueChange = { input ->
                            val clean = input.filter(Char::isDigit).take(13)
                            amountDigits = clean.trimStart('0').ifEmpty { if (clean.isNotEmpty()) "0" else "" }
                        },
                        label = { Text("Nominal (Rp)") },
                        prefix = { Text("Rp ") },
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = {
                            val d = runCatching { LocalDate.parse(txDate) }.getOrElse { LocalDate.now() }
                            DatePickerDialog(
                                context,
                                { _, y, m, day -> txDate = LocalDate.of(y, m + 1, day).toString() },
                                d.year,
                                d.monthValue - 1,
                                d.dayOfMonth
                            ).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(txDate)
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amount = amountDigits.toDoubleOrNull() ?: 0.0
                    val finalCategory = if (selectedPreset == "Lainnya") {
                        customCategory.ifBlank { "Lainnya" }
                    } else {
                        selectedPreset
                    }
                    if (title.isNotBlank() && amount > 0) {
                        onAddTransaction(type, title, finalCategory, amount, txDate)
                        showAddDialog = false
                    }
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun TypeToggleButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedFill = Color(0xFFBAE6FD) // Biru muda
    val selectedBorder = Color(0xFF0284C7) // Kotak tegas biru
    val selectedText = Color(0xFF0F172A)

    Surface(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) selectedFill else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) selectedText else MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            width = if (selected) 2.5.dp else 1.dp,
            color = if (selected) selectedBorder else MaterialTheme.colorScheme.outline
        ),
        shadowElevation = if (selected) 0.dp else 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}
