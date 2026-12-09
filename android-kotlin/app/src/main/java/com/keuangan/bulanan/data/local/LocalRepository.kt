package com.keuangan.bulanan.data.local

import android.content.ContentValues
import android.content.Context
import com.keuangan.bulanan.data.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class LocalRepository(context: Context) {
    private val dbHelper = AppDatabaseHelper(context)

    private fun hashPassword(password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(("keuangan_salt_$password").toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun getUserById(userId: Int): UserDto? {
        val db = dbHelper.readableDatabase
        db.rawQuery(
            "SELECT id, name, email, google_id, avatar_url, theme_mode FROM users WHERE id = ?",
            arrayOf(userId.toString())
        ).use { c ->
            if (c.moveToFirst()) {
                return UserDto(
                    id = c.getInt(0),
                    name = c.getString(1),
                    email = c.getString(2),
                    googleLinked = !c.isNull(3) && c.getString(3).isNotBlank(),
                    avatarUrl = c.getString(4) ?: "",
                    themeMode = c.getString(5) ?: "system"
                )
            }
        }
        return null
    }

    fun register(name: String, email: String, password: String): Result<UserDto> {
        val cleanEmail = email.trim().lowercase()
        val cleanName = name.trim()
        if (cleanName.isBlank() || cleanEmail.isBlank() || password.length < 6) {
            return Result.failure(IllegalArgumentException("Nama, email, dan password minimal 6 karakter wajib diisi"))
        }
        val db = dbHelper.writableDatabase
        db.rawQuery("SELECT id FROM users WHERE LOWER(email) = ?", arrayOf(cleanEmail)).use { c ->
            if (c.moveToFirst()) {
                return Result.failure(IllegalStateException("Email sudah terdaftar"))
            }
        }
        val cv = ContentValues().apply {
            put("name", cleanName)
            put("email", cleanEmail)
            put("password_hash", hashPassword(password))
        }
        val id = db.insert("users", null, cv).toInt()
        return Result.success(getUserById(id)!!)
    }

    fun login(email: String, password: String): Result<UserDto> {
        val cleanEmail = email.trim().lowercase()
        val db = dbHelper.readableDatabase
        db.rawQuery(
            "SELECT id, password_hash FROM users WHERE LOWER(email) = ?",
            arrayOf(cleanEmail)
        ).use { c ->
            if (c.moveToFirst()) {
                val id = c.getInt(0)
                val storedHash = c.getString(1)
                if (storedHash == null) {
                    return Result.failure(
                        IllegalStateException("Akun ini terhubung dengan Google. Silakan klik 'Masuk dengan Akun Google'.")
                    )
                }
                if (storedHash == hashPassword(password)) {
                    return Result.success(getUserById(id)!!)
                }
            }
        }
        return Result.failure(IllegalArgumentException("Email atau password salah"))
    }

    fun loginWithGoogle(googleId: String, email: String, name: String, avatarUrl: String): Result<UserDto> {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isBlank()) {
            return Result.failure(IllegalArgumentException("Email akun Google tidak ditemukan"))
        }
        val effectiveGoogleId = googleId.ifBlank { "google:$cleanEmail" }
        val db = dbHelper.writableDatabase
        var existingId: Int? = null

        db.rawQuery(
            "SELECT id FROM users WHERE google_id = ? OR LOWER(email) = ?",
            arrayOf(effectiveGoogleId, cleanEmail)
        ).use { c ->
            if (c.moveToFirst()) existingId = c.getInt(0)
        }

        val userId = if (existingId != null) {
            val cv = ContentValues().apply {
                put("google_id", effectiveGoogleId)
                if (name.isNotBlank()) put("name", name)
                if (avatarUrl.isNotBlank()) put("avatar_url", avatarUrl)
            }
            db.update("users", cv, "id = ?", arrayOf(existingId.toString()))
            existingId!!
        } else {
            val cv = ContentValues().apply {
                put("name", name.ifBlank { cleanEmail.substringBefore("@") })
                put("email", cleanEmail)
                put("google_id", effectiveGoogleId)
                put("avatar_url", avatarUrl)
            }
            db.insert("users", null, cv).toInt()
        }
        return Result.success(getUserById(userId)!!)
    }

    fun linkGoogleAccount(userId: Int, googleId: String, googleEmail: String, avatarUrl: String): Result<UserDto> {
        val cleanEmail = googleEmail.trim().lowercase()
        val effectiveGoogleId = googleId.ifBlank { "google:$cleanEmail" }
        val db = dbHelper.writableDatabase

        db.rawQuery(
            "SELECT id FROM users WHERE (google_id = ? OR LOWER(email) = ?) AND id != ?",
            arrayOf(effectiveGoogleId, cleanEmail, userId.toString())
        ).use { c ->
            if (c.moveToFirst()) {
                return Result.failure(
                    IllegalStateException("Akun Google ($cleanEmail) sudah memiliki akun sendiri. Silakan login langsung pakai Google agar riwayat tidak terpisah.")
                )
            }
        }
        val cv = ContentValues().apply {
            put("google_id", effectiveGoogleId)
            if (cleanEmail.isNotBlank()) put("email", cleanEmail)
            if (avatarUrl.isNotBlank()) put("avatar_url", avatarUrl)
        }
        db.update("users", cv, "id = ?", arrayOf(userId.toString()))
        return Result.success(getUserById(userId)!!)
    }

    fun updateThemeMode(userId: Int, themeMode: String) {
        val cv = ContentValues().apply { put("theme_mode", themeMode) }
        dbHelper.writableDatabase.update("users", cv, "id = ?", arrayOf(userId.toString()))
    }

    fun updateUserProfile(userId: Int, name: String, avatarUrl: String): Result<UserDto> {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Nama akun tidak boleh kosong"))
        }
        val cv = ContentValues().apply {
            put("name", cleanName)
            if (avatarUrl.isNotBlank()) put("avatar_url", avatarUrl)
        }
        dbHelper.writableDatabase.update("users", cv, "id = ?", arrayOf(userId.toString()))
        return Result.success(getUserById(userId)!!)
    }

    fun getSummaryByRange(userId: Int, startDate: String, endDate: String, activeMonth: String): SummaryResponse {
        val db = dbHelper.readableDatabase
        var totalIncome = 0.0
        var totalExpense = 0.0
        db.rawQuery(
            """
            SELECT
                COALESCE(SUM(CASE WHEN type = 'income' THEN amount ELSE 0 END), 0),
                COALESCE(SUM(CASE WHEN type = 'expense' THEN amount ELSE 0 END), 0)
            FROM transactions WHERE user_id = ?
            """.trimIndent(),
            arrayOf(userId.toString())
        ).use { c ->
            if (c.moveToFirst()) {
                totalIncome = c.getDouble(0)
                totalExpense = c.getDouble(1)
            }
        }

        var rangeIncome = 0.0
        var rangeExpense = 0.0
        db.rawQuery(
            """
            SELECT
                COALESCE(SUM(CASE WHEN type = 'income' THEN amount ELSE 0 END), 0),
                COALESCE(SUM(CASE WHEN type = 'expense' THEN amount ELSE 0 END), 0)
            FROM transactions
            WHERE user_id = ? AND tx_date >= ? AND tx_date <= ?
            """.trimIndent(),
            arrayOf(userId.toString(), startDate, endDate)
        ).use { c ->
            if (c.moveToFirst()) {
                rangeIncome = c.getDouble(0)
                rangeExpense = c.getDouble(1)
            }
        }

        var plannedTotal = 0.0
        var plannedCount = 0
        db.rawQuery(
            """
            SELECT
                COALESCE(SUM(CASE WHEN status = 'planned' THEN estimated_price ELSE 0 END), 0),
                COUNT(CASE WHEN status = 'planned' THEN 1 END)
            FROM purchase_plans WHERE user_id = ? AND target_month = ?
            """.trimIndent(),
            arrayOf(userId.toString(), activeMonth)
        ).use { c ->
            if (c.moveToFirst()) {
                plannedTotal = c.getDouble(0)
                plannedCount = c.getInt(1)
            }
        }

        return SummaryResponse(
            month = "$startDate s/d $endDate",
            totalBalance = totalIncome - totalExpense,
            monthIncome = rangeIncome,
            monthExpense = rangeExpense,
            monthNet = rangeIncome - rangeExpense,
            plannedTotal = plannedTotal,
            plannedCount = plannedCount
        )
    }

    fun getTransactionsByRange(userId: Int, startDate: String, endDate: String): List<TransactionDto> {
        val list = mutableListOf<TransactionDto>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT id, type, title, category, amount, tx_date, notes
            FROM transactions
            WHERE user_id = ? AND tx_date >= ? AND tx_date <= ?
            ORDER BY tx_date DESC, id DESC
            """.trimIndent(),
            arrayOf(userId.toString(), startDate, endDate)
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    TransactionDto(
                        id = c.getInt(0),
                        type = c.getString(1),
                        title = c.getString(2),
                        category = c.getString(3),
                        amount = c.getDouble(4),
                        txDate = c.getString(5),
                        notes = c.getString(6) ?: ""
                    )
                )
            }
        }
        return list
    }

    fun getAllPlans(userId: Int): List<PurchasePlanDto> {
        val list = mutableListOf<PurchasePlanDto>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT id, item_name, estimated_price, target_month, priority, status, notes
            FROM purchase_plans
            WHERE user_id = ?
            ORDER BY target_month DESC,
                     CASE status WHEN 'planned' THEN 0 WHEN 'purchased' THEN 1 ELSE 2 END,
                     id DESC
            """.trimIndent(),
            arrayOf(userId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    PurchasePlanDto(
                        id = c.getInt(0),
                        itemName = c.getString(1),
                        estimatedPrice = c.getDouble(2),
                        targetMonth = c.getString(3),
                        priority = c.getString(4),
                        status = c.getString(5),
                        notes = c.getString(6) ?: ""
                    )
                )
            }
        }
        return list
    }

    fun addTransaction(userId: Int, type: String, title: String, category: String, amount: Double, date: String, notes: String = "") {
        val cv = ContentValues().apply {
            put("user_id", userId)
            put("type", type)
            put("title", title.trim())
            put("category", category.ifBlank { "Umum" }.trim())
            put("amount", amount)
            put("tx_date", date)
            put("notes", notes)
        }
        dbHelper.writableDatabase.insert("transactions", null, cv)
    }

    fun deleteTransaction(userId: Int, txId: Int) {
        dbHelper.writableDatabase.delete(
            "transactions",
            "id = ? AND user_id = ?",
            arrayOf(txId.toString(), userId.toString())
        )
    }

    fun clearAllUserHistory(userId: Int) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            db.delete("transactions", "user_id = ?", arrayOf(userId.toString()))
            db.delete("purchase_plans", "user_id = ?", arrayOf(userId.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun updateTransaction(
        userId: Int,
        txId: Int,
        type: String,
        title: String,
        category: String,
        amount: Double,
        date: String
    ) {
        val cv = ContentValues().apply {
            put("type", type)
            put("title", title.trim())
            put("category", category.ifBlank { "Umum" }.trim())
            put("amount", amount)
            put("tx_date", date)
        }
        dbHelper.writableDatabase.update(
            "transactions",
            cv,
            "id = ? AND user_id = ?",
            arrayOf(txId.toString(), userId.toString())
        )
    }

    fun getPlans(userId: Int, month: String): List<PurchasePlanDto> {
        val list = mutableListOf<PurchasePlanDto>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT id, item_name, estimated_price, target_month, priority, status, notes
            FROM purchase_plans
            WHERE user_id = ? AND target_month = ?
            ORDER BY CASE status WHEN 'planned' THEN 0 WHEN 'purchased' THEN 1 ELSE 2 END,
                     CASE priority WHEN 'high' THEN 0 WHEN 'medium' THEN 1 ELSE 2 END,
                     id DESC
            """.trimIndent(),
            arrayOf(userId.toString(), month)
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    PurchasePlanDto(
                        id = c.getInt(0),
                        itemName = c.getString(1),
                        estimatedPrice = c.getDouble(2),
                        targetMonth = c.getString(3),
                        priority = c.getString(4),
                        status = c.getString(5),
                        notes = c.getString(6) ?: ""
                    )
                )
            }
        }
        return list
    }

    fun getAllPlans(userId: Int): List<PurchasePlanDto> {
        val list = mutableListOf<PurchasePlanDto>()
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT id, item_name, estimated_price, target_month, priority, status, notes
            FROM purchase_plans
            WHERE user_id = ?
            ORDER BY target_month DESC,
                     CASE status WHEN 'planned' THEN 0 WHEN 'purchased' THEN 1 ELSE 2 END,
                     id DESC
            """.trimIndent(),
            arrayOf(userId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    PurchasePlanDto(
                        id = c.getInt(0),
                        itemName = c.getString(1),
                        estimatedPrice = c.getDouble(2),
                        targetMonth = c.getString(3),
                        priority = c.getString(4),
                        status = c.getString(5),
                        notes = c.getString(6) ?: ""
                    )
                )
            }
        }
        return list
    }

    fun addPlan(userId: Int, itemName: String, price: Double, targetMonth: String, priority: String) {
        val cv = ContentValues().apply {
            put("user_id", userId)
            put("item_name", itemName.trim())
            put("estimated_price", price)
            put("target_month", targetMonth)
            put("priority", priority)
            put("status", "planned")
        }
        dbHelper.writableDatabase.insert("purchase_plans", null, cv)
    }

    fun markPlanPurchased(userId: Int, planId: Int) {
        val db = dbHelper.writableDatabase
        var itemName: String? = null
        var price = 0.0
        var alreadyPurchased = false

        db.rawQuery(
            "SELECT item_name, estimated_price, status FROM purchase_plans WHERE id = ? AND user_id = ?",
            arrayOf(planId.toString(), userId.toString())
        ).use { c ->
            if (c.moveToFirst()) {
                itemName = c.getString(0)
                price = c.getDouble(1)
                alreadyPurchased = c.getString(2) == "purchased"
            }
        }

        if (itemName != null && !alreadyPurchased) {
            val cv = ContentValues().apply { put("status", "purchased") }
            db.update("purchase_plans", cv, "id = ? AND user_id = ?", arrayOf(planId.toString(), userId.toString()))
            addTransaction(
                userId = userId,
                type = "expense",
                title = "Beli: $itemName",
                category = "Planning Pembelian",
                amount = price,
                date = LocalDate.now().toString()
            )
        }
    }

    fun deletePlan(userId: Int, planId: Int) {
        dbHelper.writableDatabase.delete(
            "purchase_plans",
            "id = ? AND user_id = ?",
            arrayOf(planId.toString(), userId.toString())
        )
    }

    fun updatePlan(userId: Int, planId: Int, itemName: String, price: Double, priority: String, status: String = "planned") {
        val db = dbHelper.writableDatabase
        var oldStatus = "planned"
        db.rawQuery(
            "SELECT status FROM purchase_plans WHERE id = ? AND user_id = ?",
            arrayOf(planId.toString(), userId.toString())
        ).use { c ->
            if (c.moveToFirst()) oldStatus = c.getString(0)
        }

        val cv = ContentValues().apply {
            put("item_name", itemName.trim())
            put("estimated_price", price)
            put("priority", priority)
            put("status", status)
        }
        db.update(
            "purchase_plans",
            cv,
            "id = ? AND user_id = ?",
            arrayOf(planId.toString(), userId.toString())
        )

        if (status == "purchased" && oldStatus != "purchased") {
            addTransaction(
                userId = userId,
                type = "expense",
                title = "Beli: ${itemName.trim()}",
                category = "Planning Pembelian",
                amount = price,
                date = LocalDate.now().toString()
            )
        }
    }

    fun getDailyAnalyticsByRange(
        userId: Int,
        startDateStr: String,
        endDateStr: String
    ): Pair<List<DailyPointDto>, List<CategoryTotalDto>> {
        val start = runCatching { LocalDate.parse(startDateStr) }.getOrElse { LocalDate.now().withDayOfMonth(1) }
        val end = runCatching { LocalDate.parse(endDateStr) }.getOrElse { LocalDate.now() }
        val safeEnd = if (end.isBefore(start)) start else end
        val totalDays = ChronoUnit.DAYS.between(start, safeEnd).toInt().coerceAtMost(90)

        val byDate = mutableMapOf<String, Pair<Double, Double>>()
        val db = dbHelper.readableDatabase

        db.rawQuery(
            """
            SELECT tx_date,
                   COALESCE(SUM(CASE WHEN type = 'income' THEN amount ELSE 0 END), 0),
                   COALESCE(SUM(CASE WHEN type = 'expense' THEN amount ELSE 0 END), 0)
            FROM transactions
            WHERE user_id = ? AND tx_date >= ? AND tx_date <= ?
            GROUP BY tx_date
            """.trimIndent(),
            arrayOf(userId.toString(), start.toString(), safeEnd.toString())
        ).use { c ->
            while (c.moveToNext()) {
                byDate[c.getString(0)] = c.getDouble(1) to c.getDouble(2)
            }
        }

        val dailyPoints = (0..totalDays).map { offset ->
            val d = start.plusDays(offset.toLong())
            val ds = d.toString()
            val pair = byDate[ds] ?: (0.0 to 0.0)
            DailyPointDto(
                day = d.dayOfMonth,
                date = ds,
                income = pair.first,
                expense = pair.second
            )
        }

        val categories = mutableListOf<CategoryTotalDto>()
        db.rawQuery(
            """
            SELECT type, category, COALESCE(SUM(amount), 0) AS total
            FROM transactions
            WHERE user_id = ? AND tx_date >= ? AND tx_date <= ?
            GROUP BY type, category
            ORDER BY total DESC
            """.trimIndent(),
            arrayOf(userId.toString(), start.toString(), safeEnd.toString())
        ).use { c ->
            while (c.moveToNext()) {
                categories.add(CategoryTotalDto(c.getString(0), c.getString(1), c.getDouble(2)))
            }
        }

        return dailyPoints to categories
    }

    fun getMonthlyHistory(userId: Int): List<MonthlyHistoryDto> {
        val list = mutableListOf<MonthlyHistoryDto>()
        var runningBalance = 0.0
        dbHelper.readableDatabase.rawQuery(
            """
            SELECT substr(tx_date, 1, 7) AS month,
                   COALESCE(SUM(CASE WHEN type = 'income' THEN amount ELSE 0 END), 0),
                   COALESCE(SUM(CASE WHEN type = 'expense' THEN amount ELSE 0 END), 0),
                   COUNT(*)
            FROM transactions
            WHERE user_id = ?
            GROUP BY month
            ORDER BY month ASC
            """.trimIndent(),
            arrayOf(userId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val income = c.getDouble(1)
                val expense = c.getDouble(2)
                val net = income - expense
                runningBalance += net
                list.add(
                    MonthlyHistoryDto(
                        month = c.getString(0),
                        totalIncome = income,
                        totalExpense = expense,
                        net = net,
                        endingBalance = runningBalance,
                        transactionCount = c.getInt(3)
                    )
                )
            }
        }
        return list.reversed()
    }

    fun exportUserBackupJson(userId: Int): String {
        val root = JSONObject()
        val user = getUserById(userId)
        root.put("email", user?.email ?: "")
        root.put("name", user?.name ?: "")

        val txArr = JSONArray()
        dbHelper.readableDatabase.rawQuery(
            "SELECT type, title, category, amount, tx_date, notes FROM transactions WHERE user_id = ? ORDER BY id ASC",
            arrayOf(userId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                txArr.put(
                    JSONObject().apply {
                        put("type", c.getString(0))
                        put("title", c.getString(1))
                        put("category", c.getString(2))
                        put("amount", c.getDouble(3))
                        put("tx_date", c.getString(4))
                        put("notes", c.getString(5) ?: "")
                    }
                )
            }
        }
        root.put("transactions", txArr)

        val planArr = JSONArray()
        dbHelper.readableDatabase.rawQuery(
            "SELECT item_name, estimated_price, target_month, priority, status, notes FROM purchase_plans WHERE user_id = ? ORDER BY id ASC",
            arrayOf(userId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                planArr.put(
                    JSONObject().apply {
                        put("item_name", c.getString(0))
                        put("estimated_price", c.getDouble(1))
                        put("target_month", c.getString(2))
                        put("priority", c.getString(3))
                        put("status", c.getString(4))
                        put("notes", c.getString(5) ?: "")
                    }
                )
            }
        }
        root.put("plans", planArr)
        return root.toString(2)
    }

    fun importUserBackupJson(userId: Int, jsonStr: String): Result<Int> {
        return runCatching {
            val root = JSONObject(jsonStr)
            val txArr = root.optJSONArray("transactions") ?: JSONArray()
            val planArr = root.optJSONArray("plans") ?: JSONArray()
            val db = dbHelper.writableDatabase
            var count = 0

            db.beginTransaction()
            try {
                for (i in 0 until txArr.length()) {
                    val obj = txArr.getJSONObject(i)
                    val cv = ContentValues().apply {
                        put("user_id", userId)
                        put("type", obj.getString("type"))
                        put("title", obj.getString("title"))
                        put("category", obj.optString("category", "Umum"))
                        put("amount", obj.getDouble("amount"))
                        put("tx_date", obj.getString("tx_date"))
                        put("notes", obj.optString("notes", ""))
                    }
                    db.insert("transactions", null, cv)
                    count++
                }
                for (i in 0 until planArr.length()) {
                    val obj = planArr.getJSONObject(i)
                    val cv = ContentValues().apply {
                        put("user_id", userId)
                        put("item_name", obj.getString("item_name"))
                        put("estimated_price", obj.getDouble("estimated_price"))
                        put("target_month", obj.getString("target_month"))
                        put("priority", obj.optString("priority", "medium"))
                        put("status", obj.optString("status", "planned"))
                        put("notes", obj.optString("notes", ""))
                    }
                    db.insert("purchase_plans", null, cv)
                    count++
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
            count
        }
    }
}
