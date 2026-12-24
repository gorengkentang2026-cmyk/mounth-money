package com.keuangan.bulanan.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.keuangan.bulanan.data.model.PurchasePlanDto
import com.keuangan.bulanan.ui.components.ThousandSeparatorVisualTransformation
import com.keuangan.bulanan.ui.theme.AppStrings
import com.keuangan.bulanan.viewmodel.formatRupiah
import kotlin.math.roundToInt

@Composable
fun PlanningScreen(
    plans: List<PurchasePlanDto>,
    strings: AppStrings,
    onAddPlan: (itemName: String, price: Double, priority: String) -> Unit,
    onUpdatePlan: (planId: Int, itemName: String, price: Double, priority: String, status: String) -> Unit,
    onMarkPurchased: (Int) -> Unit,
    onDeletePlan: (Int) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingPlan by remember { mutableStateOf<PurchasePlanDto?>(null) }
    var statusFilter by remember { mutableStateOf("all") } // "all", "planned", "purchased"

    val waitingPlans = remember(plans) { plans.filter { it.status != "purchased" } }
    val purchasedPlans = remember(plans) { plans.filter { it.status == "purchased" } }
    val waitingTotal = remember(waitingPlans) { waitingPlans.sumOf { it.estimatedPrice } }
    val purchasedTotal = remember(purchasedPlans) { purchasedPlans.sumOf { it.estimatedPrice } }
    val progress = if (plans.isNotEmpty()) purchasedPlans.size.toFloat() / plans.size else 0f

    val filteredPlans = remember(plans, statusFilter) {
        when (statusFilter) {
            "planned" -> waitingPlans
            "purchased" -> purchasedPlans
            else -> plans
        }
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingPlan = null
                    showAddDialog = true
                },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(strings.addPlan) }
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
            // Top Summary Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFD97706).copy(alpha = 0.14f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${strings.waitingStatus} (${waitingPlans.size})", style = MaterialTheme.typography.labelSmall, color = Color(0xFFB45309))
                        Text(formatRupiah(waitingTotal), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF16A34A).copy(alpha = 0.14f),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("${strings.purchasedStatus} (${purchasedPlans.size})", style = MaterialTheme.typography.labelSmall, color = Color(0xFF15803D))
                        Text(formatRupiah(purchasedTotal), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF15803D))
                    }
                }
            }

            // Progress Realisasi Planning
            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(strings.realizationProgress, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        Text("${(progress * 100).roundToInt()}% (${purchasedPlans.size}/${plans.size})", style = MaterialTheme.typography.labelSmall)
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = Color(0xFF16A34A),
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }

            // Filter Status Chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = statusFilter == "all",
                    onClick = { statusFilter = "all" },
                    label = { Text("${strings.allFilter} (${plans.size})") }
                )
                FilterChip(
                    selected = statusFilter == "planned",
                    onClick = { statusFilter = "planned" },
                    label = { Text(strings.waitingStatus) }
                )
                FilterChip(
                    selected = statusFilter == "purchased",
                    onClick = { statusFilter = "purchased" },
                    label = { Text(strings.purchasedStatus) }
                )
            }

            if (filteredPlans.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(strings.emptyPlans, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(filteredPlans, key = { it.id }) { plan ->
                        val isPurchased = plan.status == "purchased"
                        val statusLabel = if (isPurchased) strings.purchasedStatus else strings.waitingStatus
                        val statusBg = if (isPurchased) Color(0xFFDCFCE7) else Color(0xFFFEF3C7)
                        val statusFg = if (isPurchased) Color(0xFF166534) else Color(0xFF92400E)
                        val prioLabel = when (plan.priority) {
                            "high" -> strings.priorityHighLabel
                            "low" -> strings.priorityLowLabel
                            else -> strings.priorityMediumLabel
                        }
                        val prioColor = when (plan.priority) {
                            "high" -> Color(0xFFDC2626)
                            "low" -> Color(0xFF64748B)
                            else -> Color(0xFFD97706)
                        }

                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background((if (isPurchased) Color(0xFF16A34A) else prioColor).copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPurchased) Icons.Default.CheckCircle else Icons.Default.ShoppingBag,
                                        contentDescription = null,
                                        tint = if (isPurchased) Color(0xFF16A34A) else prioColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(plan.itemName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        formatRupiah(plan.estimatedPrice),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(shape = RoundedCornerShape(8.dp), color = statusBg) {
                                            Text(
                                                text = statusLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = statusFg,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Surface(shape = RoundedCornerShape(8.dp), color = prioColor.copy(alpha = 0.12f)) {
                                            Text(
                                                text = prioLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = prioColor,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    if (!isPurchased) {
                                        IconButton(onClick = { onMarkPurchased(plan.id) }, modifier = Modifier.size(34.dp)) {
                                            Icon(
                                                Icons.Default.CheckCircle,
                                                contentDescription = strings.markPurchasedBtn,
                                                tint = Color(0xFF16A34A)
                                            )
                                        }
                                    }
                                    Row {
                                        IconButton(
                                            onClick = {
                                                editingPlan = plan
                                                showAddDialog = true
                                            },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            onClick = { onDeletePlan(plan.id) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = strings.deleteBtn, modifier = Modifier.size(18.dp))
                                        }
                                    }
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
            title = { Text(if (initPlan != null) strings.editPlan else strings.addPlan) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = itemName,
                        onValueChange = { itemName = it },
                        label = { Text(strings.itemNameLabel) },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { input ->
                            val clean = input.filter(Char::isDigit).take(13)
                            priceText = clean.trimStart('0').ifEmpty { if (clean.isNotEmpty()) "0" else "" }
                        },
                        label = { Text(strings.estimatedPriceLabel) },
                        prefix = { Text("Rp ") },
                        visualTransformation = ThousandSeparatorVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("high" to strings.priorityHigh, "medium" to strings.priorityMedium, "low" to strings.priorityLow).forEach { (key, label) ->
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
                                label = { Text(strings.waitingStatus) }
                            )
                            FilterChip(
                                selected = status == "purchased",
                                onClick = { status = "purchased" },
                                label = { Text(strings.purchasedStatus) }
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
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = {
                    editingPlan = null
                    showAddDialog = false
                }) { Text(strings.cancel) }
            }
        )
    }
}
