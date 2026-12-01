package com.keuangan.bulanan

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.keuangan.bulanan.ui.screens.*
import com.keuangan.bulanan.ui.theme.KeuanganTheme
import com.keuangan.bulanan.viewmodel.MainViewModel
import java.time.YearMonth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: MainViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            val themeMode by vm.themeMode.collectAsState()
            val context = LocalContext.current
            val snackbarHostState = remember { SnackbarHostState() }

            var linkGoogleMode by remember { mutableStateOf(false) }

            val googleLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
                    runCatching { task.getResult(ApiException::class.java) }
                        .onSuccess { account ->
                            val googleId = account.id ?: account.email ?: return@onSuccess
                            val email = account.email ?: return@onSuccess
                            val name = account.displayName ?: email.substringBefore("@")
                            val avatar = account.photoUrl?.toString() ?: ""
                            if (linkGoogleMode) {
                                vm.linkGoogleAccount(googleId, avatar)
                            } else {
                                vm.loginWithGoogle(googleId, email, name, avatar)
                            }
                        }
                }
            }

            fun launchGoogleSignIn(isLinking: Boolean) {
                linkGoogleMode = isLinking
                val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestEmail()
                    .build()
                val client = GoogleSignIn.getClient(context, gso)
                googleLauncher.launch(client.signInIntent)
            }

            LaunchedEffect(state.error, state.message) {
                val msg = state.error ?: state.message
                if (!msg.isNullOrBlank()) {
                    snackbarHostState.showSnackbar(msg)
                    vm.clearFeedback()
                }
            }

            KeuanganTheme(themeMode = themeMode) {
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
                                isLoading = state.isLoading,
                                error = state.error,
                                onLogin = vm::login,
                                onRegister = vm::register,
                                onGoogleSignInClick = { launchGoogleSignIn(isLinking = false) }
                            )
                        }
                    } else {
                        MainLoggedInContent(
                            vm = vm,
                            themeMode = themeMode,
                            onLinkGoogle = { launchGoogleSignIn(isLinking = true) },
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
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
    onToggleTheme: () -> Unit
) {
    TopAppBar(
        title = { Text("Finansialku ($selectedMonth)") },
        actions = {
            IconButton(onClick = onPrevMonth) {
                Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Bulan Sebelumnya")
            }
            IconButton(onClick = onNextMonth) {
                Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Bulan Berikutnya")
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
    themeMode: String,
    onLinkGoogle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by vm.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            when (selectedTab) {
                0 -> DashboardScreen(state = state)
                1 -> TransactionsScreen(
                    transactions = state.transactions,
                    onAddTransaction = vm::addTransaction,
                    onDeleteTransaction = vm::deleteTransaction
                )
                2 -> PlanningScreen(
                    plans = state.plans,
                    onAddPlan = vm::addPlan,
                    onMarkPurchased = vm::markPlanPurchased,
                    onDeletePlan = vm::deletePlan
                )
                3 -> HistoryExportScreen(
                    user = state.user,
                    selectedMonth = state.selectedMonth,
                    themeMode = themeMode,
                    history = state.monthlyHistory,
                    onDownloadExcel = { vm.downloadAndOpenExport(isExcel = true) },
                    onDownloadPdf = { vm.downloadAndOpenExport(isExcel = false) },
                    onThemeChange = vm::setThemeMode,
                    onLinkGoogle = onLinkGoogle,
                    onLogout = vm::logout
                )
            }
        }

        NavigationBar {
            NavigationBarItem(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                icon = { Icon(Icons.Default.Home, contentDescription = "Ringkasan") },
                label = { Text("Ringkasan") }
            )
            NavigationBarItem(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                icon = { Icon(Icons.Default.List, contentDescription = "Transaksi") },
                label = { Text("Transaksi") }
            )
            NavigationBarItem(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                icon = { Icon(Icons.Default.ShoppingCart, contentDescription = "Planning") },
                label = { Text("Planning") }
            )
            NavigationBarItem(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                icon = { Icon(Icons.Default.History, contentDescription = "Riwayat") },
                label = { Text("Riwayat") }
            )
        }
    }
}
