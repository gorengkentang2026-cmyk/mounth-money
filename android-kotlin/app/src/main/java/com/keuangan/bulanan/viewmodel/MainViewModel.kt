package com.keuangan.bulanan.viewmodel

import android.app.Application
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.keuangan.bulanan.data.export.LocalExportService
import com.keuangan.bulanan.data.local.LocalRepository
import com.keuangan.bulanan.data.local.PreferencesManager
import com.keuangan.bulanan.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.time.YearMonth
import java.util.Locale

data class UiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val user: UserDto? = null,
    val selectedMonth: String = YearMonth.now().toString(),
    val summary: SummaryResponse? = null,
    val transactions: List<TransactionDto> = emptyList(),
    val plans: List<PurchasePlanDto> = emptyList(),
    val dailyPoints: List<DailyPointDto> = emptyList(),
    val categories: List<CategoryTotalDto> = emptyList(),
    val monthlyHistory: List<MonthlyHistoryDto> = emptyList()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = PreferencesManager(application)
    private val repo = LocalRepository(application)

    val themeMode: StateFlow<String> = prefs.themeFlow.stateIn(
        viewModelScope, SharingStarted.Eagerly, "system"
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
    }

    fun clearFeedback() {
        _uiState.update { it.copy(error = null, message = null) }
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

    fun selectMonth(month: String) {
        _uiState.update { it.copy(selectedMonth = month) }
        refreshDashboard()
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
                _uiState.update { it.copy(isLoading = false, user = user) }
                refreshDashboard()
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Google Sign-In gagal") }
            }
        }
    }

    fun linkGoogleAccount(googleId: String, avatarUrl: String) {
        val uid = _uiState.value.user?.id ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = withContext(Dispatchers.IO) {
                repo.linkGoogleAccount(uid, googleId, avatarUrl)
            }
            result.onSuccess { user ->
                _uiState.update {
                    it.copy(isLoading = false, user = user, message = "Akun Google berhasil disambungkan")
                }
            }.onFailure { e ->
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "Gagal menyambungkan Google") }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            prefs.saveUserId(null)
            _uiState.value = UiState(selectedMonth = _uiState.value.selectedMonth)
        }
    }

    fun refreshDashboard() {
        val uid = _uiState.value.user?.id ?: return
        val month = _uiState.value.selectedMonth
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            withContext(Dispatchers.IO) {
                val sum = repo.getSummary(uid, month)
                val txs = repo.getTransactions(uid, month)
                val plans = repo.getPlans(uid, month)
                val (daily, cats) = repo.getDailyAnalytics(uid, month)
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
            refreshDashboard()
        }
    }

    fun deleteTransaction(id: Int) {
        val uid = _uiState.value.user?.id ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.deleteTransaction(uid, id) }
            refreshDashboard()
        }
    }

    fun addPlan(itemName: String, price: Double, priority: String) {
        val uid = _uiState.value.user?.id ?: return
        val month = _uiState.value.selectedMonth
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.addPlan(uid, itemName, price, month, priority) }
            _uiState.update { it.copy(message = "Planning pembelian ditambahkan") }
            refreshDashboard()
        }
    }

    fun markPlanPurchased(planId: Int) {
        val uid = _uiState.value.user?.id ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.markPlanPurchased(uid, planId) }
            _uiState.update { it.copy(message = "Ditandai terbeli & dicatat sebagai pengeluaran") }
            refreshDashboard()
        }
    }

    fun deletePlan(planId: Int) {
        val uid = _uiState.value.user?.id ?: return
        viewModelScope.launch {
            withContext(Dispatchers.IO) { repo.deletePlan(uid, planId) }
            refreshDashboard()
        }
    }

    fun downloadAndOpenExport(isExcel: Boolean) {
        val user = _uiState.value.user ?: return
        val month = _uiState.value.selectedMonth
        val summary = _uiState.value.summary ?: return
        val txs = _uiState.value.transactions
        val plans = _uiState.value.plans

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                val ctx = getApplication<Application>()
                withContext(Dispatchers.IO) {
                    if (isExcel) {
                        LocalExportService.exportExcel(ctx, user, month, summary, txs, plans)
                    } else {
                        LocalExportService.exportPdf(ctx, user, month, summary, txs, plans)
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

fun formatRupiah(amount: Double): String {
    val nf = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
    nf.maximumFractionDigits = 0
    return nf.format(amount)
}
