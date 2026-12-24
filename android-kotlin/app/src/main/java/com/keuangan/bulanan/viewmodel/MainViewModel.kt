package com.keuangan.bulanan.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.keuangan.bulanan.BuildConfig
import com.keuangan.bulanan.data.export.LocalExportService
import com.keuangan.bulanan.data.local.AutoBackupHelper
import com.keuangan.bulanan.data.local.LocalRepository
import com.keuangan.bulanan.data.local.PreferencesManager
import com.keuangan.bulanan.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.time.LocalDate
import java.time.YearMonth

data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val downloadUrl: String,
    val changelog: List<String>
)

data class UiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val user: UserDto? = null,
    val selectedMonth: String = YearMonth.now().toString(),
    val startDate: String = YearMonth.now().atDay(1).toString(),
    val endDate: String = YearMonth.now().atEndOfMonth().toString(),
    val summary: SummaryResponse? = null,
    val transactions: List<TransactionDto> = emptyList(),
    val plans: List<PurchasePlanDto> = emptyList(),
    val dailyPoints: List<DailyPointDto> = emptyList(),
    val categories: List<CategoryTotalDto> = emptyList(),
    val monthlyHistory: List<MonthlyHistoryDto> = emptyList(),
    val availableUpdate: UpdateInfo? = null,
    val whatsNewFeatures: List<String>? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = PreferencesManager(application)
    private val repo = LocalRepository(application)

    val themeMode: StateFlow<String> = prefs.themeFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, "system"
    )
    val lang: StateFlow<String> = prefs.langFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, "id"
    )
    val customBgHex: StateFlow<String> = prefs.customBgFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, ""
    )
    val customAccentHex: StateFlow<String> = prefs.customAccentFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, ""
    )
    val customTextHex: StateFlow<String> = prefs.customTextFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, ""
    )
    val lastDailyBackupDate: StateFlow<String> = prefs.lastDailyBackupFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, ""
    )
    val fontSizeKey: StateFlow<String> = prefs.fontSizeFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, "normal"
    )
    val fontFamilyKey: StateFlow<String> = prefs.fontFamilyFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, "default"
    )
    val appPinHash: StateFlow<String?> = prefs.appPinHashFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, null
    )
    private val userIdFlow: StateFlow<Int?> = prefs.userIdFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, null
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            userIdFlow.collect { uid ->
                if (uid != null && _uiState.value.user == null) {
                    val user = withContext(Dispatchers.IO) { repo.getUserById(uid) }
                    if (user != null) {
                        _uiState.update { it.copy(user = user) }
                        prefs.saveThemeMode(user.themeMode)
                        refreshDashboard()
                    } else {
                        prefs.saveUserId(null)
                    }
                }
            }
        }
        viewModelScope.launch {
            val seen = prefs.lastSeenVersionFlow.first()
            if (seen != BuildConfig.VERSION_CODE) {
                _uiState.update {
                    it.copy(
                        whatsNewFeatures = listOf(
                            "Logo resmi Finansialku baru di icon aplikasi, layar login & header",
                            "Popup notifikasi otomatis jika ada update aplikasi terbaru",
                            "Popup ringkasan fitur terbaru setiap selesai update",
                            "Tema warna Biru Pastel, Matcha, Pink Pastel, Ungu Pastel & Coklat",
                            "Kategori Jajan, Makan di Luar, Suami, Istri, Orang Tua",
                            "Export Excel 4 sheet rapi & PDF Times New Roman atas-bawah"
                        )
                    )
                }
            }
        }
        checkForAppUpdate()
    }

    fun dismissWhatsNew() {
        viewModelScope.launch {
            prefs.saveLastSeenVersion(BuildConfig.VERSION_CODE)
            _uiState.update { it.copy(whatsNewFeatures = null) }
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(availableUpdate = null) }
    }

    fun checkForAppUpdate(manual: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val found = runCatching {
                val url = URL("https://raw.githubusercontent.com/gorengkentang2026-cmyk/mounth-money/main/docs/version.json")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                }
                val text = conn.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(text)
                val remoteCode = json.optInt("versionCode", 0)
                if (remoteCode > BuildConfig.VERSION_CODE) {
                    val arr = json.optJSONArray("changelog")
                    val notes = buildList {
                        if (arr != null) {
                            for (i in 0 until arr.length()) add(arr.optString(i))
                        }
                    }
                    UpdateInfo(
                        versionCode = remoteCode,
                        versionName = json.optString("versionName", "Terbaru"),
                        apkUrl = json.optString("apkUrl", ""),
                        downloadUrl = json.optString("downloadUrl", "https://github.com/gorengkentang2026-cmyk/mounth-money/actions"),
                        changelog = notes
                    )
                } else null
            }.getOrNull()

            if (found != null) {
                _uiState.update { it.copy(availableUpdate = found) }
            } else if (manual) {
                val msg = if (lang.value == "en") {
                    "You are already using the latest version (v${BuildConfig.VERSION_NAME})"
                } else {
                    "Aplikasi sudah menggunakan versi terbaru (v${BuildConfig.VERSION_NAME})"
                }
                _uiState.update { it.copy(message = msg) }
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(error = null, message = null) }
    }

    fun reportError(msg: String) {
        _uiState.update { it.copy(error = msg) }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            prefs.saveThemeMode(mode)
            val uid = _uiState.value.user?.id
            if (uid != null) {
                withContext(Dispatchers.IO) { repo.updateThemeMode(uid, mode) }
            }
        }
    }

    fun setLang(newLang: String) {
        viewModelScope.launch {
            prefs.saveLang(newLang)
        }
    }

    fun setCustomColors(bgHex: String, accentHex: String, textHex: String) {
        viewModelScope.launch {
            prefs.saveCustomColors(bgHex.trim(), accentHex.trim(), textHex.trim())
            _uiState.update { it.copy(message = "Warna tampilan & font diperbarui") }
        }
    }

    fun setFontSettings(sizeKey: String, familyKey: String) {
        viewModelScope.launch {
            prefs.saveFontSettings(sizeKey, familyKey)
            val msg = if (lang.value == "en") "Font size & style updated" else "Ukuran & model font diperbarui"
            _uiState.update { it.copy(message = msg) }
        }
    }

    fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun setAppPin(pin: String) {
        viewModelScope.launch {
            prefs.saveAppPinHash(hashPin(pin))
            val msg = if (lang.value == "en") "App PIN lock enabled" else "PIN aplikasi berhasil diaktifkan"
            _uiState.update { it.copy(message = msg) }
        }
    }

    fun disableAppPin() {
        viewModelScope.launch {
            prefs.saveAppPinHash("")
            val msg = if (lang.value == "en") "App PIN lock disabled" else "PIN aplikasi dinonaktifkan"
            _uiState.update { it.copy(message = msg) }
        }
    }

    fun resetAllHistory() {
        val uid = _uiState.value.user?.id ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.clearAllUserHistory(uid) }
            _uiState.update { it.copy(message = "Seluruh riwayat transaksi berhasil dibersihkan") }
            triggerAutoBackup()
            refreshDashboard()
        }
    }

    fun updateProfile(newName: String, pickedImageUri: Uri?) {
        val uid = _uiState.value.user?.id ?: return
        viewModelScope.launch {
            var savedPath = _uiState.value.user?.avatarUrl ?: ""
            if (pickedImageUri != null) {
                val ctx = getApplication<Application>()
                val avatarDir = File(ctx.filesDir, "avatars").apply { mkdirs() }
                val dest = File(avatarDir, "avatar_${uid}_${System.currentTimeMillis()}.jpg")
                runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openInputStream(pickedImageUri)?.use { input ->
                            dest.outputStream().use { output -> input.copyTo(output) }
                        }
                    }
                    savedPath = dest.absolutePath
                }
            }
            val result = withContext(Dispatchers.IO) {
                repo.updateUserProfile(uid, newName, savedPath)
            }
            result.onSuccess { updatedUser ->
                _uiState.update {
                    it.copy(user = updatedUser, message = "Profil berhasil diperbarui")
                }
            }.onFailure { e ->
                _uiState.update { it.copy(error = e.message ?: "Gagal memperbarui profil") }
            }
        }
    }

    fun selectMonth(month: String) {
        val ym = runCatching { YearMonth.parse(month) }.getOrElse { YearMonth.now() }
        _uiState.update {
            it.copy(
                selectedMonth = ym.toString(),
                startDate = ym.atDay(1).toString(),
                endDate = ym.atEndOfMonth().toString()
            )
        }
        refreshDashboard()
    }

    fun selectDateRange(start: String, end: String) {
        val s = runCatching { LocalDate.parse(start) }.getOrNull()
        val e = runCatching { LocalDate.parse(end) }.getOrNull()
        if (s == null || e == null) {
            _uiState.update { it.copy(error = "Format tanggal harus YYYY-MM-DD (contoh: 2026-11-25)") }
            return
        }
        val (from, to) = if (e.isBefore(s)) e to s else s to e
        _uiState.update {
            it.copy(
                startDate = from.toString(),
                endDate = to.toString(),
                selectedMonth = YearMonth.from(to).toString(),
                message = "Menampilkan data ${from} s/d ${to}"
            )
        }
        refreshDashboard()
    }

    fun selectPaydayCycle() {
        val ym = runCatching { YearMonth.parse(_uiState.value.selectedMonth) }.getOrElse { YearMonth.now() }
        val prev = ym.minusMonths(1)
        selectDateRange(prev.atDay(25).toString(), ym.atDay(24).toString())
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = withContext(Dispatchers.IO) { repo.login(email, password) }
            result.onSuccess { user ->
                prefs.saveUserId(user.id)
                prefs.saveThemeMode(user.themeMode)
                _uiState.update { it.copy(isLoading = false, user = user) }
                refreshDashboard()
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Login gagal") }
            }
        }
    }

    fun register(name: String, email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = withContext(Dispatchers.IO) { repo.register(name, email, password) }
            result.onSuccess { user ->
                prefs.saveUserId(user.id)
                _uiState.update { it.copy(isLoading = false, user = user) }
                refreshDashboard()
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Registrasi gagal") }
            }
        }
    }

    fun loginWithGoogle(googleId: String, email: String, name: String, avatarUrl: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = withContext(Dispatchers.IO) {
                repo.loginWithGoogle(googleId, email, name, avatarUrl)
            }
            result.onSuccess { user ->
                prefs.saveUserId(user.id)
                prefs.saveThemeMode(user.themeMode)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        user = user,
                        message = "Masuk dengan Google (${user.email}) — riwayat dimuat"
                    )
                }
                refreshDashboard()
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Google Sign-In gagal") }
            }
        }
    }

    fun linkGoogleAccount(googleId: String, googleEmail: String, avatarUrl: String) {
        val uid = _uiState.value.user?.id ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = withContext(Dispatchers.IO) {
                repo.linkGoogleAccount(uid, googleId, googleEmail, avatarUrl)
            }
            result.onSuccess { user ->
                _uiState.update {
                    it.copy(isLoading = false, user = user, message = "Akun Google (${user.email}) berhasil ditautkan")
                }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Gagal menautkan Google") }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            prefs.saveUserId(null)
            _uiState.value = UiState(
                selectedMonth = _uiState.value.selectedMonth,
                startDate = _uiState.value.startDate,
                endDate = _uiState.value.endDate
            )
        }
    }

    fun refreshDashboard() {
        val uid = _uiState.value.user?.id ?: return
        val month = _uiState.value.selectedMonth
        val start = _uiState.value.startDate
        val end = _uiState.value.endDate
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            withContext(Dispatchers.IO) {
                val sum = repo.getSummaryByRange(uid, start, end, month)
                val txs = repo.getTransactionsByRange(uid, start, end)
                val plans = repo.getPlans(uid, month)
                val (daily, cats) = repo.getDailyAnalyticsByRange(uid, start, end)
                val hist = repo.getMonthlyHistory(uid)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        summary = sum,
                        transactions = txs,
                        plans = plans,
                        dailyPoints = daily,
                        categories = cats,
                        monthlyHistory = hist
                    )
                }
                checkDailyAutoBackupOnLoad()
            }
        }
    }

    private fun triggerAutoBackup() {
        val user = _uiState.value.user ?: return
        val today = LocalDate.now().toString()
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val json = repo.exportUserBackupJson(user.id)
                AutoBackupHelper.saveAutoBackup(getApplication(), user.email, json)
                if (lastDailyBackupDate.value != today) {
                    AutoBackupHelper.saveDailyBackup(getApplication(), user.email, today, json)
                    prefs.saveLastDailyBackupDate(today)
                }
            }
        }
    }

    private fun checkDailyAutoBackupOnLoad() {
        val user = _uiState.value.user ?: return
        val today = LocalDate.now().toString()
        if (lastDailyBackupDate.value == today) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val json = repo.exportUserBackupJson(user.id)
                AutoBackupHelper.saveDailyBackup(getApplication(), user.email, today, json)
                prefs.saveLastDailyBackupDate(today)
            }
        }
    }

    fun addTransaction(type: String, title: String, category: String, amount: Double, date: String) {
        val uid = _uiState.value.user?.id ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repo.addTransaction(uid, type, title, category, amount, date)
            }
            _uiState.update { it.copy(message = "Transaksi tersimpan") }
            triggerAutoBackup()
            refreshDashboard()
        }
    }

    fun deleteTransaction(id: Int) {
        val uid = _uiState.value.user?.id ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.deleteTransaction(uid, id) }
            triggerAutoBackup()
            refreshDashboard()
        }
    }

    fun updateTransaction(id: Int, type: String, title: String, category: String, amount: Double, date: String) {
        val uid = _uiState.value.user?.id ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repo.updateTransaction(uid, id, type, title, category, amount, date)
            }
            _uiState.update { it.copy(message = "Transaksi diperbarui") }
            triggerAutoBackup()
            refreshDashboard()
        }
    }

    fun addPlan(itemName: String, price: Double, priority: String) {
        val uid = _uiState.value.user?.id ?: return
        val month = _uiState.value.selectedMonth
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.addPlan(uid, itemName, price, month, priority) }
            _uiState.update { it.copy(message = "Planning pembelian ditambahkan") }
            triggerAutoBackup()
            refreshDashboard()
        }
    }

    fun markPlanPurchased(planId: Int) {
        val uid = _uiState.value.user?.id ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.markPlanPurchased(uid, planId) }
            _uiState.update { it.copy(message = "Ditandai terbeli & dicatat sebagai pengeluaran") }
            triggerAutoBackup()
            refreshDashboard()
        }
    }

    fun deletePlan(planId: Int) {
        val uid = _uiState.value.user?.id ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.deletePlan(uid, planId) }
            triggerAutoBackup()
            refreshDashboard()
        }
    }

    fun updatePlan(planId: Int, itemName: String, price: Double, priority: String, status: String = "planned") {
        val uid = _uiState.value.user?.id ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.updatePlan(uid, planId, itemName, price, priority, status) }
            _uiState.update {
                it.copy(
                    message = if (status == "purchased") "Sudah dibeli & otomatis masuk pengeluaran" else "Planning diperbarui"
                )
            }
            triggerAutoBackup()
            refreshDashboard()
        }
    }

    fun backupToUri(uri: Uri) {
        val uid = _uiState.value.user?.id ?: return
        viewModelScope.launch {
            runCatching {
                val json = withContext(Dispatchers.IO) { repo.exportUserBackupJson(uid) }
                val ctx = getApplication<Application>()
                withContext(Dispatchers.IO) {
                    ctx.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
            }.onSuccess {
                _uiState.update { it.copy(message = "Backup berhasil disimpan (bisa dipilih ke Google Drive / HP)") }
            }.onFailure { e ->
                _uiState.update { it.copy(error = "Gagal backup: ${e.message}") }
            }
        }
    }

    fun restoreFromUri(uri: Uri) {
        val uid = _uiState.value.user?.id ?: return
        viewModelScope.launch {
            runCatching {
                val ctx = getApplication<Application>()
                val json = withContext(Dispatchers.IO) {
                    ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                }
                withContext(Dispatchers.IO) { repo.importUserBackupJson(uid, json).getOrThrow() }
            }.onSuccess { count ->
                _uiState.update { it.copy(message = "Berhasil memulihkan $count data riwayat!") }
                refreshDashboard()
            }.onFailure { e ->
                _uiState.update { it.copy(error = "Gagal memulihkan backup: ${e.message}") }
            }
        }
    }

    fun downloadAndOpenExport(isExcel: Boolean) {
        val user = _uiState.value.user ?: return
        val periodLabel = "${_uiState.value.startDate}_sd_${_uiState.value.endDate}"
        val summary = _uiState.value.summary ?: return
        val txs = _uiState.value.transactions

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                val ctx = getApplication<Application>()
                withContext(Dispatchers.IO) {
                    val exportTxs = if (txs.isNotEmpty()) txs else repo.getTransactionsByRange(user.id, _uiState.value.startDate, _uiState.value.endDate)
                    val exportPlans = _uiState.value.plans.ifEmpty { repo.getAllPlans(user.id) }
                    if (isExcel) {
                        LocalExportService.exportExcel(ctx, user, periodLabel, summary, exportTxs, exportPlans)
                    } else {
                        LocalExportService.exportPdf(ctx, user, periodLabel, summary, exportTxs, exportPlans)
                    }
                }
            }.onSuccess { file ->
                _uiState.update { it.copy(isLoading = false, message = "File tersimpan: ${file.name}") }
                val ctx = getApplication<Application>()
                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
                val mime = if (isExcel) {
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                } else {
                    "application/pdf"
                }
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, mime)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { ctx.startActivity(intent) }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = "Gagal membuat file: ${e.message}") }
            }
        }
    }
}

fun formatRupiah(amount: Double): String =
    com.keuangan.bulanan.ui.components.formatRupiahDots(amount)
