package com.keuangan.bulanan.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.keuangan.bulanan.data.model.PurchasePlanDto
import com.keuangan.bulanan.ui.components.ThousandSeparatorVisualTransformation
import com.keuangan.bulanan.viewmodel.formatRupiah

@Composable
fun PlanningScreen(
    plans: List<PurchasePlanDto>,
    onAddPlan: (itemName: String, price: Double, priority: String) -> Unit,
    onUpdatePlan: (planId: Int, itemName: String, price: Double, priority: String, status: String) -> Unit,
    onMarkPurchased: (Int) -> Unit,
    onDeletePlan: (Int) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingPlan by remember { mutableStateOf<PurchasePlanDto?>(null) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                editingPlan = null
                showAddDialog = true
            }) {
                Icon(Icons.Default.Add, contentDescription = "Tambah Planning")
            }
        }
    ) { padding ->
        if (plans.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Belum ada planning pembelian bulan ini")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(plans, key = { it.id }) { plan ->
                    val isPurchased = plan.status == "purchased"
                    val statusLabel = if (isPurchased) "Sudah Dibeli" else "Menunggu"
                    val statusBg = if (isPurchased) Color(0xFFDCFCE7) else Color(0xFFFEF3C7)
                    val statusFg = if (isPurchased) Color(0xFF166534) else Color(0xFF92400E)

                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(plan.itemName, fontWeight = FontWeight.Bold)
                                Text(
                                    "${formatRupiah(plan.estimatedPrice)} • Prioritas: ${plan.priority}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(shape = RoundedCornerShape(8.dp), color = statusBg) {
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = statusFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Row {
                                if (!isPurchased) {
                                    IconButton(onClick = { onMarkPurchased(plan.id) }) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Tandai Sudah Dibeli",
                                            tint = Color(0xFF16A34A)
                                        )
                                    }
                                }
                                IconButton(onClick = {
                                    editingPlan = plan
                                    showAddDialog = true
                                }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit")
                                }
                                IconButton(onClick = { onDeletePlan(plan.id) }) {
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
        val initPlan = editingPlan
        var itemName by remember(initPlan) { mutableStateOf(initPlan?.itemName ?: "") }
        var priceText by remember(initPlan) {
            mutableStateOf(if (initPlan != null) initPlan.estimatedPrice.toLong().toString() else "")
        }
        var priority by remember(initPlan) { mutableStateOf(initPlan?.priority ?: "medium") }
        var status by remember(initPlan) { mutableStateOf(initPlan?.status ?: "planned") }

        AlertDialog(
            onDismissRequest = {
                editingPlan = null
                showAddDialog = false
            },
            title = { Text(if (initPlan != null) "Edit Planning Pembelian" else "Tambah Planning Pembelian") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it },
                        label = { Text("Nama Barang / Kebutuhan") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { input ->
                            val clean = input.filter(Char::isDigit).take(13)
                            priceText = clean.trimStart('0').ifEmpty { if (clean.isNotEmpty()) "0" else "" }
                        },
                        label = { Text("Estimasi Harga (Rp)") },
                        prefix = { Text("Rp ") },
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("high" to "Tinggi", "medium" to "Sedang", "low" to "Rendah").forEach { (key, label) ->
                            FilterChip(
                                selected = priority == key,
                                onClick = { priority = key },
                                label = { Text(label) }
                            )
                        }
                    }
                    if (initPlan != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = status == "planned",
                                onClick = { status = "planned" },
                                label = { Text("Menunggu") }
                            )
                            FilterChip(
                                selected = status == "purchased",
                                onClick = { status = "purchased" },
                                label = { Text("Sudah Dibeli") }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    if (itemName.isNotBlank() && price > 0) {
                        if (initPlan != null) {
                            onUpdatePlan(initPlan.id, itemName, price, priority, status)
                        } else {
                            onAddPlan(itemName, price, priority)
                        }
                        editingPlan = null
                        showAddDialog = false
                    }
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = {
                    editingPlan = null
                    showAddDialog = false
                }) { Text("Batal") }
            }
        )
    }
}
