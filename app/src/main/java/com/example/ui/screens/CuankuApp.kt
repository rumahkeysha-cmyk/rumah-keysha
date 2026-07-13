package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.CuankuApplication
import com.example.data.model.Transaction
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.CuankuViewModel
import com.example.ui.viewmodel.CuankuViewModelFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CuankuApp() {
    val context = LocalContext.current
    
    // Instantiate ViewModel with proper factory
    val app = context.applicationContext as CuankuApplication
    val factory = remember { CuankuViewModelFactory(app.repository) }
    val viewModel: CuankuViewModel = viewModel(factory = factory)

    // Collect flow states from ViewModel
    val splashCompleted by viewModel.splashCompleted.collectAsState()
    val onboardingCompleted by viewModel.onboardingCompleted.collectAsState()
    val isUserLoggedIn by viewModel.isUserLoggedIn.collectAsState()
    val activeUser by viewModel.activeUser.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()

    val filteredTransactions by viewModel.filteredTransactions.collectAsState()
    val allTransactions by viewModel.allTransactions.collectAsState()
    val categories by viewModel.allCategories.collectAsState()
    val currentBalance by viewModel.currentBalance.collectAsState()
    val totalIncome by viewModel.totalIncome.collectAsState()
    val totalExpense by viewModel.totalExpense.collectAsState()
    
    val selectedTx by viewModel.selectedTransaction.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()

    // Tab state: "BERANDA", "LAPORAN", "STATISTIK", "KATEGORI", "SETTING", "TRANSAKSI"
    var currentTab by remember { mutableStateOf("BERANDA") }

    // Toast listener
    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    MyApplicationTheme(darkTheme = isDarkMode) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            when {
                // 1. Splash Screen
                !splashCompleted -> {
                    SplashScreen(
                        onSplashFinished = { viewModel.completeSplash() }
                    )
                }

                // 2. Onboarding Screen
                !onboardingCompleted -> {
                    OnboardingScreen(
                        onOnboardingFinished = { viewModel.completeOnboarding() }
                    )
                }

                // 3. Login / Register Screen
                !isUserLoggedIn -> {
                    LoginRegisterScreen(
                        onLoginSuccess = { user, pass -> viewModel.login(user, pass) },
                        onRegisterSuccess = { user, email, pass -> viewModel.register(user, email, pass) }
                    )
                }

                // 4. Main App Container
                else -> {
                    Scaffold(
                        bottomBar = {
                            NavigationBar(
                                modifier = Modifier
                                    .height(80.dp)
                                    .testTag("bottom_nav_bar"),
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 8.dp
                            ) {
                                // Beranda
                                NavigationBarItem(
                                    selected = currentTab == "BERANDA",
                                    onClick = { currentTab = "BERANDA" },
                                    icon = { Text("🏠", fontSize = 24.sp) },
                                    label = { Text("Beranda") }
                                )

                                // Laporan
                                NavigationBarItem(
                                    selected = currentTab == "LAPORAN",
                                    onClick = { currentTab = "LAPORAN" },
                                    icon = { Text("📊", fontSize = 24.sp) },
                                    label = { Text("Laporan") }
                                )

                                // Spacer/Raised FAB visual alignment in bar (We can put FAB in middle!)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .align(Alignment.CenterVertically),
                                    contentAlignment = Alignment.Center
                                ) {
                                    FloatingActionButton(
                                        onClick = {
                                            viewModel.selectTransactionForEdit(null)
                                            currentTab = "TRANSAKSI"
                                        },
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .offset(y = (-16).dp)
                                            .testTag("fab_add_transaction")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Tambah Transaksi", modifier = Modifier.size(28.dp))
                                    }
                                }

                                // Kategori
                                NavigationBarItem(
                                    selected = currentTab == "KATEGORI",
                                    onClick = { currentTab = "KATEGORI" },
                                    icon = { Text("📁", fontSize = 24.sp) },
                                    label = { Text("Kategori") }
                                )

                                // Pengaturan / Profil
                                NavigationBarItem(
                                    selected = currentTab == "SETTING" || currentTab == "PROFIL",
                                    onClick = { currentTab = "SETTING" },
                                    icon = { Text("⚙️", fontSize = 24.sp) },
                                    label = { Text("Setting") }
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            AnimatedContent(
                                targetState = currentTab,
                                label = "screen_transitions"
                            ) { tab ->
                                when (tab) {
                                    "BERANDA" -> {
                                        DashboardScreen(
                                            currentBalance = currentBalance,
                                            totalIncome = totalIncome,
                                            totalExpense = totalExpense,
                                            recentTransactions = allTransactions,
                                            onTransactionClick = { tx ->
                                                viewModel.selectTransactionForEdit(tx)
                                                currentTab = "TRANSAKSI"
                                            },
                                            onViewAllTransactions = { currentTab = "LAPORAN" },
                                            onDeleteTransaction = { tx -> viewModel.deleteTransaction(tx) },
                                            username = activeUser?.username ?: "Guest"
                                        )
                                    }

                                    "LAPORAN" -> {
                                        ReportScreen(
                                            viewModel = viewModel,
                                            filteredTransactions = filteredTransactions,
                                            categories = categories,
                                            onTransactionClick = { tx ->
                                                viewModel.selectTransactionForEdit(tx)
                                                currentTab = "TRANSAKSI"
                                            },
                                            onDeleteTransaction = { tx -> viewModel.deleteTransaction(tx) }
                                        )
                                    }

                                    "STATISTIK" -> {
                                        StatisticsScreen(
                                            transactions = allTransactions
                                        )
                                    }

                                    "KATEGORI" -> {
                                        CategoryScreen(
                                            viewModel = viewModel,
                                            categories = categories
                                        )
                                    }

                                    "SETTING" -> {
                                        Column(modifier = Modifier.fillMaxSize()) {
                                            // Split view layout for settings and profile inside setting tab
                                            TabRow(selectedTabIndex = if (currentTab == "SETTING") 0 else 1) {
                                                Tab(
                                                    selected = currentTab == "SETTING",
                                                    onClick = { currentTab = "SETTING" },
                                                    text = { Text("Pengaturan") }
                                                )
                                                Tab(
                                                    selected = currentTab == "PROFIL",
                                                    onClick = { currentTab = "PROFIL" },
                                                    text = { Text("Profil") }
                                                )
                                            }
                                            
                                            if (currentTab == "SETTING") {
                                                SettingsScreen(viewModel = viewModel)
                                            } else {
                                                ProfileScreen(
                                                    viewModel = viewModel,
                                                    user = activeUser,
                                                    onLogout = { viewModel.logout() }
                                                )
                                            }
                                        }
                                    }

                                    "PROFIL" -> {
                                        Column(modifier = Modifier.fillMaxSize()) {
                                            TabRow(selectedTabIndex = 1) {
                                                Tab(
                                                    selected = false,
                                                    onClick = { currentTab = "SETTING" },
                                                    text = { Text("Pengaturan") }
                                                )
                                                Tab(
                                                    selected = true,
                                                    onClick = { currentTab = "PROFIL" },
                                                    text = { Text("Profil") }
                                                )
                                            }
                                            ProfileScreen(
                                                viewModel = viewModel,
                                                user = activeUser,
                                                onLogout = { viewModel.logout() }
                                            )
                                        }
                                    }

                                    "TRANSAKSI" -> {
                                        TransactionScreen(
                                            viewModel = viewModel,
                                            categories = categories,
                                            selectedTx = selectedTx,
                                            onSaveSuccess = {
                                                currentTab = "BERANDA"
                                            },
                                            onCancel = {
                                                currentTab = "BERANDA"
                                            }
                                        )
                                    }
                                }
                            }
                            
                            // Floating button for direct Statistics quick analysis view inside Dashboard screen only!
                            if (currentTab == "BERANDA") {
                                FloatingActionButton(
                                    onClick = { currentTab = "STATISTIK" },
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(bottom = 16.dp, end = 16.dp)
                                        .testTag("fab_analytics")
                                ) {
                                    Icon(Icons.Default.TrendingUp, contentDescription = "Lihat Analisis Statistik")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
