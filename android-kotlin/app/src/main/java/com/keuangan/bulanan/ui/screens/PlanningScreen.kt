package com.keuangan.bulanan.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
    onUpdatePlan: (planId: Int, itemName: String, price: Double, priority: String) -> Unit,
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
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(plan.itemName, fontWeight = FontWeight.Bold)
                                Text(
                                    "${formatRupiah(plan.estimatedPrice)} • Prioritas: ${plan.priority} • ${plan.status}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                if (plan.status == "planned") {
                                    IconButton(onClick = { onMarkPurchased(plan.id) }) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Tandai Terbeli")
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
                }
            },
            confirmButton = {
                Button(onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    if (itemName.isNotBlank() && price > 0) {
                        if (initPlan != null) {
                            onUpdatePlan(initPlan.id, itemName, price, priority)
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
