package com.keuangan.bulanan.data.model

data class UserDto(
    val id: Int,
    val name: String,
    val email: String,
    val googleLinked: Boolean = false,
    val avatarUrl: String = "",
    val themeMode: String = "system"
)

data class SummaryResponse(
    val month: String,
    val totalBalance: Double,
    val monthIncome: Double,
    val monthExpense: Double,
    val monthNet: Double,
    val plannedTotal: Double,
    val plannedCount: Int
)

data class TransactionDto(
    val id: Int,
    val type: String,
    val title: String,
    val category: String,
    val amount: Double,
    val txDate: String,
    val notes: String = ""
)

data class PurchasePlanDto(
    val id: Int,
    val itemName: String,
    val estimatedPrice: Double,
    val targetMonth: String,
    val priority: String,
    val status: String,
    val notes: String = ""
)

data class DailyPointDto(
    val day: Int,
    val date: String,
    val income: Double,
    val expense: Double
)

data class CategoryTotalDto(
    val type: String,
    val category: String,
    val total: Double
)

data class MonthlyHistoryDto(
    val month: String,
    val totalIncome: Double,
    val totalExpense: Double,
    val net: Double,
    val endingBalance: Double,
    val transactionCount: Int
)
