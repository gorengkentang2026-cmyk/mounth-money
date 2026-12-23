package com.keuangan.bulanan

import android.accounts.AccountManager
import android.app.Activity
import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.keuangan.bulanan.ui.screens.*
import com.keuangan.bulanan.ui.theme.AppStrings
import com.keuangan.bulanan.ui.theme.KeuanganTheme
import com.keuangan.bulanan.ui.theme.stringsFor
import com.keuangan.bulanan.viewmodel.MainViewModel
import java.time.LocalDate
import java.time.YearMonth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: MainViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            val themeMode by vm.themeMode.collectAsState()
            val lang by vm.lang.collectAsState()
            val customBgHex by vm.customBgHex.collectAsState()
            val customAccentHex by vm.customAccentHex.collectAsState()
            val customTextHex by vm.customTextHex.collectAsState()
            val lastDailyBackupDate by vm.lastDailyBackupDate.collectAsState()
            val fontSizeKey by vm.fontSizeKey.collectAsState()
            val fontFamilyKey by vm.fontFamilyKey.collectAsState()
            val strings = remember(lang) { stringsFor(lang) }
            val context = LocalContext.current
            val snackbarHostState = remember { SnackbarHostState() }

            var linkGoogleMode by remember { mutableStateOf(false) }
            var showDateRangeDialog by remember { mutableStateOf(false) }
            var showTutorialDialog by remember { mutableStateOf(false) }
            var showExitAppConfirm by remember { mutableStateOf(false) }

            BackHandler {
                showExitAppConfirm = true
            }

            val accountPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    val email = result.data?.getStringExtra(AccountManager.KEY_ACCOUNT_NAME)
                    if (!email.isNullOrBlank()) {
                        val googleId = "google:${email.trim().lowercase()}"
                        val name = email.substringBefore("@")
                        if (linkGoogleMode) {
                            vm.linkGoogleAccount(googleId, email, "")
                        } else {
                            vm.loginWithGoogle(googleId, email, name, "")
                        }
                    } else {
                        vm.reportError("Email akun Google tidak ditemukan.")
                    }
                }
            }

            fun launchDeviceGoogleAccountPicker() {
                val intent = AccountManager.newChooseAccountIntent(
                    null, null, arrayOf("com.google"), null, null, null, null
                )
                accountPickerLauncher.launch(intent)
            }

            val googleLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                    runCatching { task.getResult(ApiException::class.java) }
                        .onSuccess { account ->
                            val email = account.email
                            if (email.isNullOrBlank()) {
                                launchDeviceGoogleAccountPicker()
                                return@onSuccess
                            }
                            val googleId = account.id ?: "google:${email.trim().lowercase()}"
                            val name = account.displayName ?: email.substringBefore("@")
                            val avatar = account.photoUrl?.toString() ?: ""
                            if (linkGoogleMode) {
                                vm.linkGoogleAccount(googleId, email, avatar)
                            } else {
                                vm.loginWithGoogle(googleId, email, name, avatar)
                            }
                        }
                        .onFailure { e ->
                            val code = (e as? ApiException)?.statusCode
                            if (code == 10 || code == 12500 || code == 7) {
                                // Fallback otomatis ke pemilih Akun Google bawaan Android (tanpa butuh SHA-1 Cloud Console)
                                launchDeviceGoogleAccountPicker()
                            } else {
                                vm.reportError("Login Google gagal (kode ${code ?: "-"}): ${e.localizedMessage ?: "dibatalkan"}")
                            }
                        }
                } else {
                    launchDeviceGoogleAccountPicker()
                }
            }

            fun launchGoogleSignIn(isLinking: Boolean) {
                linkGoogleMode = isLinking
                val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestEmail()
                    .requestProfile()
                    .build()
                val client = GoogleSignIn.getClient(context, gso)
                client.signOut().addOnCompleteListener {
                    googleLauncher.launch(client.signInIntent)
                }
            }

            LaunchedEffect(state.error, state.message) {
                val msg = state.error ?: state.message
                if (!msg.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(msg)
                    vm.clearFeedback()
                }
            }

            KeuanganTheme(
                themeMode = themeMode,
                customBgHex = customBgHex,
                customAccentHex = customAccentHex,
                customTextHex = customTextHex,
                fontSizeKey = fontSizeKey,
                fontFamilyKey = fontFamilyKey
            ) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        if (state.user != null) {
                            KeuanganTopBar(
                                selectedMonth = state.selectedMonth,
                                themeMode = themeMode,
                                onPrevMonth = {
                                    val ym = YearMonth.parse(state.selectedMonth).minusMonths(1)
                                    vm.selectMonth(ym.toString())
                                },
                                onNextMonth = {
                                    val ym = YearMonth.parse(state.selectedMonth).plusMonths(1)
                                    vm.selectMonth(ym.toString())
                                },
                                onOpenDateFilter = { showDateRangeDialog = true },
                                onOpenTutorial = { showTutorialDialog = true },
                                onToggleTheme = {
                                    val next = if (themeMode == "dark") "light" else "dark"
                                    vm.setThemeMode(next)
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    if (state.user == null) {
                        Box(modifier = Modifier.padding(innerPadding)) {
                            AuthScreen(
                                strings = strings,
                                currentLang = lang,
                                isLoading = state.isLoading,
                                error = state.error,
                                onLanguageChange = vm::setLang,
                                onLogin = vm::login,
                                onRegister = vm::register,
                                onGoogleSignInClick = { launchGoogleSignIn(isLinking = false) }
                            )
                        }
                    } else {
                        MainLoggedInContent(
                            vm = vm,
                            strings = strings,
                            currentLang = lang,
                            themeMode = themeMode,
                            customBgHex = customBgHex,
                            customAccentHex = customAccentHex,
                            customTextHex = customTextHex,
                            fontSizeKey = fontSizeKey,
                            fontFamilyKey = fontFamilyKey,
                            lastDailyBackupDate = lastDailyBackupDate,
                            onLinkGoogle = { launchGoogleSignIn(isLinking = true) },
                            onOpenDateFilter = { showDateRangeDialog = true },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }

                if (showDateRangeDialog) {
                    var startInput by remember(state.startDate) { mutableStateOf(state.startDate) }
                    var endInput by remember(state.endDate) { mutableStateOf(state.endDate) }

                    fun openCalendar(initialDate: String, onPicked: (String) -> Unit) {
                        val d = runCatching { LocalDate.parse(initialDate) }.getOrElse { LocalDate.now() }
                        DatePickerDialog(
                            context,
                            { _, y, m, day ->
                                onPicked(LocalDate.of(y, m + 1, day).toString())
                            },
                            d.year,
                            d.monthValue - 1,
                            d.dayOfMonth
                        ).show()
                    }

                    AlertDialog(
                        onDismissRequest = { showDateRangeDialog = false },
                        title = { Text(strings.dateRangeTitle) },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            vm.selectMonth(state.selectedMonth)
                                            showDateRangeDialog = false
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text(strings.thisMonth) }
                                    OutlinedButton(
                                        onClick = {
                                            vm.selectPaydayCycle()
                                            showDateRangeDialog = false
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text(strings.paydayCycle) }
                                }
                                OutlinedButton(
                                    onClick = { openCalendar(startInput) { startInput = it } },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("${strings.fromDate}: $startInput")
                                }
                                OutlinedButton(
                                    onClick = { openCalendar(endInput) { endInput = it } },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("${strings.toDate}: $endInput")
                                }
                            }
                        },
                        confirmButton = {
                            Button(onClick = {
                                vm.selectDateRange(startInput.trim(), endInput.trim())
                                showDateRangeDialog = false
                            }) { Text(strings.apply) }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDateRangeDialog = false }) { Text(strings.cancel) }
                        }
                    )
                }

                if (showTutorialDialog) {
                    AlertDialog(
                        onDismissRequest = { showTutorialDialog = false },
                        title = { Text("Panduan Pemakaian Finansialku") },
                        text = {
                            Column(
                                modifier = Modifier.verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("1. Catat Pemasukan Pertama (Saldo Awal): Buka tab Transaksi → tekan Tambah Transaksi → pilih Pemasukan → isi nominal (titik ribuan otomatis) → pilih kategori → Simpan.")
                                Text("2. Catat Pengeluaran: Pilih tombol Pengeluaran (kotak biru muda), pilih kategori dari grid 2 kolom (atau Lainnya untuk isi bebas), lalu pilih tanggal di kalender.")
                                Text("3. Edit / Hapus Data: Ketuk ikon pensil (Edit) di kartu transaksi atau planning untuk mengubah nominal, judul, kategori, atau tanggal.")
                                Text("4. Atur Rentang Tanggal: Ketuk ikon kalender atau banner Periode di atas untuk memfilter tanggal tertentu (mis. Tgl 25 - 24 siklus gajian).")
                                Text("5. Planning Pembelian: Buka tab Planning untuk mencatat rencana belanja. Jika sudah dibeli, ketuk centang agar otomatis masuk ke pengeluaran.")
                                Text("6. Grafik & Laporan: Di Ringkasan tersedia grafik Per Hari, Per Minggu, dan Per Bulan (ketuk batang untuk detail). Di Riwayat tersedia Download Excel, Slip PDF, serta Backup & Pulihkan data.")
                            }
                        },
                        confirmButton = {
                            Button(onClick = { showTutorialDialog = false }) { Text("Mengerti") }
                        }
                    )
                }

                if (showExitAppConfirm) {
                    AlertDialog(
                        onDismissRequest = { showExitAppConfirm = false },
                        title = { Text("Keluar Aplikasi") },
                        text = { Text("Apakah Anda yakin ingin meninggalkan aplikasi Finansialku?") },
                        confirmButton = {
                            Button(
                                onClick = {
                                    showExitAppConfirm = false
                                    finish()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                            ) { Text("Ya, Keluar") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showExitAppConfirm = false }) { Text(strings.cancel) }
                        }
                    )
                }

                // Popup Update Aplikasi Tersedia (Download & Konfirmasi)
                val upd = state.availableUpdate
                if (upd != null) {
                    AlertDialog(
                        onDismissRequest = { vm.dismissUpdateDialog() },
                        title = { Text("Update Tersedia (v${upd.versionName})") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Versi terbaru Finansialku sudah siap! Fitur baru:")
                                upd.changelog.forEach { item ->
                                    Text("• $item", style = MaterialTheme.typography.bodySmall)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Apakah Anda ingin mengunduh & memperbarui sekarang?", style = MaterialTheme.typography.labelMedium)
                            }
                        },
                        confirmButton = {
                            Button(onClick = {
                                val target = upd.apkUrl.ifBlank { upd.downloadUrl }
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                                }
                                vm.dismissUpdateDialog()
                            }) { Text("Download & Update") }
                        },
                        dismissButton = {
                            TextButton(onClick = { vm.dismissUpdateDialog() }) { Text("Nanti") }
                        }
                    )
                }

                // Popup Fitur Terbaru Setelah Update (What's New)
                val features = state.whatsNewFeatures
                if (features != null && upd == null) {
                    AlertDialog(
                        onDismissRequest = { vm.dismissWhatsNew() },
                        title = { Text("Yang Baru di Finansialku v${BuildConfig.VERSION_NAME}") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                features.forEach { f ->
                                    Text("✓ $f", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        },
                        confirmButton = {
                            Button(onClick = { vm.dismissWhatsNew() }) { Text("Mengerti") }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KeuanganTopBar(
    selectedMonth: String,
    themeMode: String,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenDateFilter: () -> Unit,
    onOpenTutorial: () -> Unit,
    onToggleTheme: () -> Unit
) {
    TopAppBar(
        title = {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.size(44.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.finansialku_logo),
                    contentDescription = "Logo Finansialku",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                )
            }
        },
        actions = {
            IconButton(onClick = onPrevMonth) {
                Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Bulan Sebelumnya")
            }
            TextButton(onClick = onOpenDateFilter) {
                Text(selectedMonth)
            }
            IconButton(onClick = onNextMonth) {
                Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Bulan Berikutnya")
            }
            IconButton(onClick = onOpenDateFilter) {
                Icon(Icons.Default.DateRange, contentDescription = "Pilih Rentang Tanggal")
            }
            IconButton(onClick = onOpenTutorial) {
                Icon(Icons.Default.HelpOutline, contentDescription = "Panduan")
            }
            IconButton(onClick = onToggleTheme) {
                Icon(
                    if (themeMode == "dark") Icons.Default.LightMode else Icons.Default.DarkMode,
                    contentDescription = "Ganti Tema"
                )
            }
        }
    )
}

@Composable
private fun MainLoggedInContent(
    vm: MainViewModel,
    strings: AppStrings,
    currentLang: String,
    themeMode: String,
    customBgHex: String,
    customAccentHex: String,
    customTextHex: String,
    fontSizeKey: String,
    fontFamilyKey: String,
    lastDailyBackupDate: String,
    onLinkGoogle: () -> Unit,
    onOpenDateFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by vm.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        // Active Date Range Banner
        Surface(
            onClick = onOpenDateFilter,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${strings.periodLabel}: ${state.startDate} s/d ${state.endDate}",
                    style = MaterialTheme.typography.labelMedium
                )
                Text(
                    text = strings.changeDate,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> DashboardScreen(state = state, strings = strings)
                1 -> TransactionsScreen(
                    transactions = state.transactions,
                    strings = strings,
                    onAddTransaction = vm::addTransaction,
                    onUpdateTransaction = vm::updateTransaction,
                    onDeleteTransaction = vm::deleteTransaction
                )
                2 -> PlanningScreen(
                    plans = state.plans,
                    strings = strings,
                    onAddPlan = vm::addPlan,
                    onUpdatePlan = vm::updatePlan,
                    onMarkPurchased = vm::markPlanPurchased,
                    onDeletePlan = vm::deletePlan
                )
                3 -> HistoryExportScreen(
                    user = state.user,
                    strings = strings,
                    selectedMonth = "${state.startDate} s/d ${state.endDate}",
                    lastDailyBackupDate = lastDailyBackupDate,
                    history = state.monthlyHistory,
                    onDownloadExcel = { vm.downloadAndOpenExport(isExcel = true) },
                    onDownloadPdf = { vm.downloadAndOpenExport(isExcel = false) },
                    onBackupToDrive = vm::backupToUri,
                    onRestoreFromDrive = vm::restoreFromUri,
                    onResetHistory = vm::resetAllHistory
                )
                4 -> SettingsScreen(
                    user = state.user,
                    strings = strings,
                    currentLang = currentLang,
                    themeMode = themeMode,
                    customBgHex = customBgHex,
                    customAccentHex = customAccentHex,
                    customTextHex = customTextHex,
                    fontSizeKey = fontSizeKey,
                    fontFamilyKey = fontFamilyKey,
                    onThemeChange = vm::setThemeMode,
                    onLanguageChange = vm::setLang,
                    onSaveCustomColors = vm::setCustomColors,
                    onSaveFontSettings = vm::setFontSettings,
                    onUpdateProfile = vm::updateProfile,
                    onCheckUpdate = { vm.checkForAppUpdate(manual = true) },
                    onLinkGoogle = onLinkGoogle,
                    onLogout = vm::logout
                )
            }
        }

        NavigationBar {
            NavigationBarItem(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                icon = { Icon(Icons.Default.Home, contentDescription = strings.navSummary) },
                label = { Text(strings.navSummary, maxLines = 1) }
            )
            NavigationBarItem(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                icon = { Icon(Icons.Default.List, contentDescription = strings.navTransactions) },
                label = { Text(strings.navTransactions, maxLines = 1) }
            )
            NavigationBarItem(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                icon = { Icon(Icons.Default.ShoppingCart, contentDescription = strings.navPlanning) },
                label = { Text(strings.navPlanning, maxLines = 1) }
            )
            NavigationBarItem(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                icon = { Icon(Icons.Default.History, contentDescription = strings.navHistory) },
                label = { Text(strings.navHistory, maxLines = 1) }
            )
            NavigationBarItem(
                selected = selectedTab == 4,
                onClick = { selectedTab = 4 },
                icon = { Icon(Icons.Default.Settings, contentDescription = strings.navSettings) },
                label = { Text(strings.navSettings, maxLines = 1) }
            )
        }
    }
}
