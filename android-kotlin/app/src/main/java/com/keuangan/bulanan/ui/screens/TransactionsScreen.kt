package com.keuangan.bulanan.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.keuangan.bulanan.data.model.TransactionDto
import com.keuangan.bulanan.ui.components.ThousandSeparatorVisualTransformation
import com.keuangan.bulanan.ui.theme.AppStrings
import com.keuangan.bulanan.viewmodel.formatRupiah
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    transactions: List<TransactionDto>,
    strings: AppStrings,
    onAddTransaction: (type: String, title: String, category: String, amount: Double, date: String) -> Unit,
    onUpdateTransaction: (id: Int, type: String, title: String, category: String, amount: Double, date: String) -> Unit,
    onDeleteTransaction: (Int) -> Unit
) {
    var showAddSheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<TransactionDto?>(null) }
    var deletingTx by remember { mutableStateOf<TransactionDto?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var filterType by remember { mutableStateOf("all") }
    val context = LocalContext.current

    val filtered = remember(transactions, searchQuery, filterType) {
        transactions.filter { tx ->
            val matchesType = filterType == "all" || tx.type == filterType
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                tx.title.lowercase().contains(q) ||
                tx.category.lowercase().contains(q) ||
                tx.txDate.contains(q)
            matchesType && matchesSearch
        }
    }

    val totalIn = remember(filtered) { filtered.filter { it.type == "income" }.sumOf { it.amount } }
    val totalOut = remember(filtered) { filtered.filter { it.type == "expense" }.sumOf { it.amount } }
    val groupedByDate = remember(filtered) { filtered.groupBy { it.txDate } }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingTx = null
                    showAddSheet = true
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(strings.addTransaction) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF16A34A).copy(alpha = 0.12f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(strings.income, style = MaterialTheme.typography.labelSmall, color = Color(0xFF16A34A))
                        Text(formatRupiah(totalIn), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF16A34A))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFDC2626).copy(alpha = 0.12f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(strings.expense, style = MaterialTheme.typography.labelSmall, color = Color(0xFFDC2626))
                        Text(formatRupiah(totalOut), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text(strings.searchPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filterType == "all",
                    onClick = { filterType = "all" },
                    label = { Text("${strings.allFilter} (${transactions.size})") }
                )
                FilterChip(
                    selected = filterType == "income",
                    onClick = { filterType = "income" },
                    label = { Text(strings.income) }
                )
                FilterChip(
                    selected = filterType == "expense",
                    onClick = { filterType = "expense" },
                    label = { Text(strings.expense) }
                )
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(strings.emptyTransactions, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    groupedByDate.forEach { (dateStr, dayList) ->
                        val dayNet = dayList.sumOf { if (it.type == "income") it.amount else -it.amount }
                        item(key = "hdr_$dateStr") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dateStr,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = (if (dayNet >= 0) "+" else "") + formatRupiah(dayNet),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (dayNet >= 0) Color(0xFF16A34A) else Color(0xFFDC2626)
                                )
                            }
                        }

                        items(dayList, key = { it.id }) { tx ->
                            val isIncome = tx.type == "income"
                            val accent = if (isIncome) Color(0xFF16A34A) else Color(0xFFDC2626)
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isIncome) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(tx.title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = tx.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = (if (isIncome) "+" else "-") + formatRupiah(tx.amount),
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = accent
                                    )
                                    IconButton(
                                        onClick = {
                                            editingTx = tx
                                            showAddSheet = true
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Edit",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { deletingTx = tx },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Hapus",
                                            modifier = Modifier.size(18.dp),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val presetCategories: List<Pair<String, ImageVector>> = listOf(
            "Keperluan Rumah Tangga" to Icons.Default.Home,
            "Tagihan Rutin" to Icons.Default.Receipt,
            "Jajan" to Icons.Default.Fastfood,
            "Makan di Luar" to Icons.Default.Restaurant,
            "Transportasi" to Icons.Default.DirectionsCar,
            "Hiburan" to Icons.Default.Movie,
            "Suami" to Icons.Default.Person,
            "Istri" to Icons.Default.Person,
            "Orang Tua" to Icons.Default.People,
            "Keagamaan" to Icons.Default.Favorite,
            "Sekolah" to Icons.Default.School,
            "Gaji / Penghasilan" to Icons.Default.Work,
            "Lainnya" to Icons.Default.Edit
        )
        val presetNames = presetCategories.map { it.first }
        val initTx = editingTx
        val initIsPreset = initTx != null && presetNames.contains(initTx.category) && initTx.category != "Lainnya"
        var type by remember(initTx) { mutableStateOf(initTx?.type ?: "expense") }
        var title by remember(initTx) { mutableStateOf(initTx?.title ?: "") }
        var selectedPreset by remember(initTx) {
            mutableStateOf(
                when {
                    initTx == null -> "Keperluan Rumah Tangga"
                    initIsPreset -> initTx.category
                    else -> "Lainnya"
                }
            )
        }
        var customCategory by remember(initTx) {
            mutableStateOf(if (initTx != null && !initIsPreset) initTx.category else "")
        }
        var amountDigits by remember(initTx) {
            mutableStateOf(if (initTx != null) initTx.amount.toLong().toString() else "")
        }
        var txDate by remember(initTx) { mutableStateOf(initTx?.txDate ?: LocalDate.now().toString()) }

        ModalBottomSheet(
            onDismissRequest = {
                editingTx = null
                showAddSheet = false
            },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initTx != null) strings.editTransaction else strings.addTransaction,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = {
                        editingTx = null
                        showAddSheet = false
                    }) {
                        Icon(Icons.Default.Close, contentDescription = strings.cancel)
                    }
                }

                // Pilihan Pengeluaran / Pemasukan (Kotak Biru Muda saat aktif)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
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

                // Nominal Besar + Tombol Cepat Nominal
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = amountDigits,
                            onValueChange = { input ->
                                val clean = input.filter(Char::isDigit).take(13)
                                amountDigits = clean.trimStart('0').ifEmpty { if (clean.isNotEmpty()) "0" else "" }
                            },
                            label = { Text("Nominal (Rp)") },
                            prefix = { Text("Rp ", fontWeight = FontWeight.Bold) },
                            visualTransformation = ThousandSeparatorVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(25_000L to "+25rb", 50_000L to "+50rb", 100_000L to "+100rb", 500_000L to "+500rb").forEach { (addVal, label) ->
                                OutlinedButton(
                                    onClick = {
                                        val cur = amountDigits.toLongOrNull() ?: 0L
                                        amountDigits = (cur + addVal).toString()
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f).height(34.dp)
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.titleLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Grid Kategori 2 Kolom (Tanpa Geser Samping)
                Text(
                    text = strings.selectCategory,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presetCategories.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { (catName, icon) ->
                                val isSel = selectedPreset == catName
                                Surface(
                                    onClick = { selectedPreset = catName },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSel) Color(0xFFBAE6FD) else MaterialTheme.colorScheme.surface,
                                    contentColor = if (isSel) Color(0xFF0F172A) else MaterialTheme.colorScheme.onSurface,
                                    border = BorderStroke(
                                        width = if (isSel) 2.dp else 1.dp,
                                        color = if (isSel) Color(0xFF0284C7) else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier.weight(1f).height(46.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = catName,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (selectedPreset == "Lainnya") {
                    OutlinedTextField(
                        value = customCategory,
                        onValueChange = { customCategory = it },
                        label = { Text(strings.customCategoryLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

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
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${strings.dateLabel}: $txDate")
                }

                Button(
                    onClick = {
                        val amount = amountDigits.toDoubleOrNull() ?: 0.0
                        val finalCategory = if (selectedPreset == "Lainnya") {
                            customCategory.ifBlank { "Lainnya" }
                        } else {
                            selectedPreset
                        }
                        if (title.isNotBlank() && amount > 0) {
                            if (initTx != null) {
                                onUpdateTransaction(initTx.id, type, title, finalCategory, amount, txDate)
                            } else {
                                onAddTransaction(type, title, finalCategory, amount, txDate)
                            }
                            editingTx = null
                            showAddSheet = false
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(strings.save, fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    val txToDelete = deletingTx
    if (txToDelete != null) {
        AlertDialog(
            onDismissRequest = { deletingTx = null },
            title = { Text(strings.deleteTxTitle) },
            text = {
                Text("Apakah Anda yakin ingin menghapus transaksi \"${txToDelete.title}\" (${formatRupiah(txToDelete.amount)}) pada ${txToDelete.txDate}?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTransaction(txToDelete.id)
                        deletingTx = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Ya, Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { deletingTx = null }) { Text(strings.cancel) }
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
    val selectedFill = Color(0xFFBAE6FD)
    val selectedBorder = Color(0xFF0284C7)
    val selectedText = Color(0xFF0F172A)

    Surface(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(10.dp),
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
