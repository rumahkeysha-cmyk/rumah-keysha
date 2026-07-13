package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Category
import com.example.data.model.Transaction
import com.example.data.model.User
import com.example.data.repository.CuankuRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class CuankuViewModel(private val repository: CuankuRepository) : ViewModel() {

    // --- SESSION STATE ---
    private val _activeUser = MutableStateFlow<User?>(null)
    val activeUser: StateFlow<User?> = _activeUser.asStateFlow()

    private val _isUserLoggedIn = MutableStateFlow(false)
    val isUserLoggedIn: StateFlow<Boolean> = _isUserLoggedIn.asStateFlow()

    // --- APP NAVIGATION & FLOW ---
    private val _splashCompleted = MutableStateFlow(false)
    val splashCompleted: StateFlow<Boolean> = _splashCompleted.asStateFlow()

    private val _onboardingCompleted = MutableStateFlow(false)
    val onboardingCompleted: StateFlow<Boolean> = _onboardingCompleted.asStateFlow()

    // --- THEME STATE ---
    private val _isDarkMode = MutableStateFlow(true)
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    // --- DATA STATE ---
    val allTransactions: StateFlow<List<Transaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCategories: StateFlow<List<Category>> = repository.allCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalIncome: StateFlow<Double> = repository.totalIncome
        .map { it ?: 0.0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalExpense: StateFlow<Double> = repository.totalExpense
        .map { it ?: 0.0 }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val currentBalance: StateFlow<Double> = combine(totalIncome, totalExpense) { income, expense ->
        income - expense
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // --- FILTER STATE ---
    val searchQuery = MutableStateFlow("")
    val filterType = MutableStateFlow("ALL") // "ALL", "PEMASUKAN", "PENGELUARAN"
    val filterCategoryId = MutableStateFlow<Int?>(null)
    
    // Time filter: "HARIAN", "MINGGUAN", "BULANAN", "TAHUNAN", "SEMUA"
    val filterTimeRange = MutableStateFlow("BULANAN")

    // Filtered Transactions
    val filteredTransactions: StateFlow<List<Transaction>> = combine(
        allTransactions,
        searchQuery,
        filterType,
        filterCategoryId,
        filterTimeRange
    ) { txs, query, type, catId, timeRange ->
        var list = txs

        // 1. Text Search
        if (query.isNotEmpty()) {
            list = list.filter { it.title.contains(query, ignoreCase = true) || it.note.contains(query, ignoreCase = true) }
        }

        // 2. Type filter
        if (type != "ALL") {
            list = list.filter { it.type == type }
        }

        // 3. Category filter
        if (catId != null) {
            list = list.filter { it.categoryId == catId }
        }

        // 4. Time range filter
        val now = Calendar.getInstance()
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        list = when (timeRange) {
            "HARIAN" -> {
                list.filter { it.timestamp >= startOfToday }
            }
            "MINGGUAN" -> {
                val startOfWeek = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                list.filter { it.timestamp >= startOfWeek }
            }
            "BULANAN" -> {
                val startOfMonth = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                list.filter { it.timestamp >= startOfMonth }
            }
            "TAHUNAN" -> {
                val startOfYear = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
                list.filter { it.timestamp >= startOfYear }
            }
            else -> list // "SEMUA" or other
        }

        list
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- TRANSACTION FORM & EDIT STATE ---
    private val _selectedTransaction = MutableStateFlow<Transaction?>(null)
    val selectedTransaction: StateFlow<Transaction?> = _selectedTransaction.asStateFlow()

    // --- UI FEEDBACK ---
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        // Collect active user preferences or preferences defaults
        viewModelScope.launch {
            repository.activeUser.collect { user ->
                if (user != null) {
                    _activeUser.value = user
                    _isUserLoggedIn.value = true
                    _isDarkMode.value = user.isDarkMode
                } else {
                    // Start as true by default
                    _isDarkMode.value = true
                }
            }
        }
    }

    fun completeSplash() {
        _splashCompleted.value = true
    }

    fun completeOnboarding() {
        _onboardingCompleted.value = true
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    // --- AUTHENTICATION ---
    fun login(usernameInput: String, passwordInput: String): Boolean {
        if (usernameInput.isBlank() || passwordInput.isBlank()) {
            _toastMessage.value = "Username dan password tidak boleh kosong"
            return false
        }
        viewModelScope.launch {
            val user = repository.getUserByUsername(usernameInput)
            if (user != null) {
                if (user.passwordHash == passwordInput) {
                    _activeUser.value = user
                    _isUserLoggedIn.value = true
                    _isDarkMode.value = user.isDarkMode
                    _toastMessage.value = "Selamat datang kembali, ${user.username}!"
                } else {
                    _toastMessage.value = "Password salah!"
                }
            } else {
                // For demo, if user doesn't exist, auto-register them
                val newUser = User(
                    username = usernameInput,
                    email = "$usernameInput@cuanku.id",
                    passwordHash = passwordInput,
                    isDarkMode = true
                )
                repository.insertUser(newUser)
                _activeUser.value = newUser
                _isUserLoggedIn.value = true
                _toastMessage.value = "Akun baru berhasil dibuat. Selamat datang!"
            }
        }
        return true
    }

    fun register(usernameInput: String, emailInput: String, passwordInput: String): Boolean {
        if (usernameInput.isBlank() || emailInput.isBlank() || passwordInput.isBlank()) {
            _toastMessage.value = "Semua kolom harus diisi!"
            return false
        }
        viewModelScope.launch {
            val existing = repository.getUserByUsername(usernameInput)
            if (existing != null) {
                _toastMessage.value = "Username sudah digunakan!"
            } else {
                val newUser = User(
                    username = usernameInput,
                    email = emailInput,
                    passwordHash = passwordInput,
                    isDarkMode = true
                )
                repository.insertUser(newUser)
                _activeUser.value = newUser
                _isUserLoggedIn.value = true
                _toastMessage.value = "Registrasi berhasil!"
            }
        }
        return true
    }

    fun logout() {
        viewModelScope.launch {
            _activeUser.value = null
            _isUserLoggedIn.value = false
            _toastMessage.value = "Anda berhasil keluar"
        }
    }

    fun updateProfile(email: String, monthlyBudget: Double) {
        val currentUser = _activeUser.value ?: return
        viewModelScope.launch {
            val updated = currentUser.copy(
                email = email,
                monthlyBudgetLimit = monthlyBudget
            )
            repository.updateUser(updated)
            _activeUser.value = updated
            _toastMessage.value = "Profil berhasil diperbarui"
        }
    }

    // --- TRANSACTION OPERATIONS ---
    fun addTransaction(title: String, amount: Double, type: String, categoryId: Int, categoryName: String, note: String, customTime: Long? = null) {
        if (title.isBlank()) {
            _toastMessage.value = "Judul transaksi harus diisi"
            return
        }
        if (amount <= 0.0) {
            _toastMessage.value = "Jumlah transaksi harus lebih dari 0"
            return
        }
        viewModelScope.launch {
            val tx = Transaction(
                title = title,
                amount = amount,
                type = type,
                categoryId = categoryId,
                categoryName = categoryName,
                timestamp = customTime ?: System.currentTimeMillis(),
                note = note
            )
            repository.insertTransaction(tx)
            
            // Check budget warnings
            val limit = _activeUser.value?.monthlyBudgetLimit ?: 0.0
            if (type == "PENGELUARAN" && limit > 0.0) {
                val currentTotalExpense = totalExpense.value + amount
                if (currentTotalExpense > limit) {
                    _toastMessage.value = "Peringatan: Pengeluaran bulan ini melebihi limit anggaran Rp ${String.format("%,.0f", limit)}!"
                } else {
                    _toastMessage.value = "Transaksi pengeluaran berhasil disimpan"
                }
            } else {
                _toastMessage.value = "Transaksi berhasil disimpan"
            }
        }
    }

    fun selectTransactionForEdit(tx: Transaction?) {
        _selectedTransaction.value = tx
    }

    fun updateTransaction(id: Int, title: String, amount: Double, type: String, categoryId: Int, categoryName: String, note: String, timestamp: Long) {
        if (title.isBlank()) {
            _toastMessage.value = "Judul transaksi harus diisi"
            return
        }
        if (amount <= 0.0) {
            _toastMessage.value = "Jumlah transaksi harus lebih dari 0"
            return
        }
        viewModelScope.launch {
            val updated = Transaction(
                id = id,
                title = title,
                amount = amount,
                type = type,
                categoryId = categoryId,
                categoryName = categoryName,
                timestamp = timestamp,
                note = note
            )
            repository.updateTransaction(updated)
            _toastMessage.value = "Transaksi berhasil diperbarui"
            _selectedTransaction.value = null
        }
    }

    fun deleteTransaction(tx: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            _toastMessage.value = "Transaksi '${tx.title}' dihapus"
        }
    }

    // --- CATEGORY OPERATIONS ---
    fun addCategory(name: String, icon: String, type: String) {
        if (name.isBlank()) {
            _toastMessage.value = "Nama kategori harus diisi"
            return
        }
        viewModelScope.launch {
            val cat = Category(
                name = name,
                icon = icon,
                type = type,
                isDefault = false
            )
            repository.insertCategory(cat)
            _toastMessage.value = "Kategori '$name' ditambahkan"
        }
    }

    fun deleteCategory(category: Category) {
        if (category.isDefault) {
            _toastMessage.value = "Kategori bawaan tidak bisa dihapus"
            return
        }
        viewModelScope.launch {
            repository.deleteCategory(category)
            _toastMessage.value = "Kategori '${category.name}' dihapus"
        }
    }

    // --- SETTINGS & UTILITIES ---
    fun setDarkMode(enabled: Boolean) {
        _isDarkMode.value = enabled
        val user = _activeUser.value ?: return
        viewModelScope.launch {
            val updated = user.copy(isDarkMode = enabled)
            repository.updateUser(updated)
            _activeUser.value = updated
        }
    }

    fun toggleNotification(enabled: Boolean) {
        val user = _activeUser.value ?: return
        viewModelScope.launch {
            val updated = user.copy(enableNotification = enabled)
            repository.updateUser(updated)
            _activeUser.value = updated
            _toastMessage.value = if (enabled) "Notifikasi pengingat diaktifkan" else "Notifikasi dimatikan"
        }
    }

    // --- AUTOMATED RECORDER (NATURAL LANGUAGE PARSING) ---
    fun parseAutomatedText(text: String): ParsedTransaction? {
        val clean = text.trim().lowercase(Locale.getDefault())
        if (clean.isEmpty()) return null

        // Try to find numbers/amounts
        val numberRegex = "\\b\\d+([.,]\\d+)?\\b|\\b\\d+(rb|jt|ribu|juta)\\b".toRegex()
        val matchResults = numberRegex.findAll(clean).toList()
        
        var amount = 0.0
        if (matchResults.isNotEmpty()) {
            val matchText = matchResults[0].value
            amount = when {
                matchText.contains("jt") || matchText.contains("juta") -> {
                    val num = matchText.replace("jt", "").replace("juta", "").trim().toDoubleOrNull() ?: 0.0
                    num * 1_000_000
                }
                matchText.contains("rb") || matchText.contains("ribu") -> {
                    val num = matchText.replace("rb", "").replace("ribu", "").trim().toDoubleOrNull() ?: 0.0
                    num * 1000
                }
                else -> {
                    matchText.replace(".", "").replace(",", "").toDoubleOrNull() ?: 0.0
                }
            }
        }

        if (amount == 0.0) return null

        // Determine if Pemasukan or Pengeluaran
        val incomeKeywords = listOf("gaji", "bonus", "dapat", "pemasukan", "sampingan", "hadiah", "untung", "sold", "jual", "terima", "investasi")
        val expenseKeywords = listOf("beli", "bayar", "jajan", "makan", "ongkos", "bensin", "belanja", "kopi", "tagihan", "listrik", "sewa", "hilang", "rugi")

        var type = "PENGELUARAN"
        val hasIncomeKeyword = incomeKeywords.any { clean.contains(it) }
        val hasExpenseKeyword = expenseKeywords.any { clean.contains(it) }

        if (hasIncomeKeyword && !hasExpenseKeyword) {
            type = "PEMASUKAN"
        }

        // Try to make a Title
        var title = "Transaksi Otomatis"
        // Extract words, removing numbers and keywords
        val ignoredWords = incomeKeywords + expenseKeywords + listOf("untuk", "sebesar", "sebanyak", "rupiah", "rp")
        val words = clean.split("\\s+".toRegex())
            .filter { word -> 
                !word.matches("\\d+.*".toRegex()) && !ignoredWords.contains(word) && word.length > 2 
            }
        
        if (words.isNotEmpty()) {
            title = words.joinToString(" ") { word -> word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() } }
        } else {
            // Fallback titles
            title = if (type == "PEMASUKAN") "Pendapatan Baru" else "Pengeluaran Baru"
        }

        // Find best Category
        val categories = allCategories.value
        val bestCategory = categories.filter { it.type == type }
            .firstOrNull { cat -> 
                clean.contains(cat.name.lowercase(Locale.getDefault())) || 
                title.lowercase(Locale.getDefault()).contains(cat.name.lowercase(Locale.getDefault()))
            } ?: categories.firstOrNull { it.type == type }

        return ParsedTransaction(
            title = title,
            amount = amount,
            type = type,
            categoryId = bestCategory?.id ?: 0,
            categoryName = bestCategory?.name ?: "Lain-lain"
        )
    }

    // --- RECEIPT/STRUK SCANNER SIMULATION ---
    fun scanReceiptSimulation(imageUri: String): ParsedTransaction {
        // High fidelity receipt scanner simulation
        // Return a mock parsed transaction based on the simulated scan
        val titles = listOf("Starbucks Coffee", "Indomaret", "Pertamina SPBU", "Tokopedia", "GrabFood", "BCA Transfer", "Gaji PT Sejahtera")
        val title = titles.random()
        val isIncome = title.contains("Gaji") || title.contains("Transfer")
        val amount = if (isIncome) {
            (5_000_000..10_000_000).random().toDouble()
        } else {
            listOf(25000.0, 45000.0, 120000.0, 350000.0, 15000.0).random()
        }
        val type = if (isIncome) "PEMASUKAN" else "PENGELUARAN"
        
        val categories = allCategories.value
        val targetCatName = when {
            title.contains("Coffee") || title.contains("Food") -> "Makanan"
            title.contains("SPBU") -> "Transportasi"
            title.contains("Tokopedia") || title.contains("Indomaret") -> "Belanja"
            title.contains("Gaji") -> "Gaji"
            else -> if (isIncome) "Pemasukan Lain" else "Pengeluaran Lain"
        }
        val cat = categories.firstOrNull { it.name == targetCatName } ?: categories.firstOrNull { it.type == type }

        return ParsedTransaction(
            title = title,
            amount = amount,
            type = type,
            categoryId = cat?.id ?: 0,
            categoryName = cat?.name ?: targetCatName
        )
    }

    // --- BACKUP & RESTORE ---
    fun exportBackup(context: Context): String {
        val txs = allTransactions.value
        val cats = allCategories.value
        val user = _activeUser.value
        
        // Let's build a CSV/Text serialization structure
        val sb = java.lang.StringBuilder()
        sb.append("CUANKU_BACKUP_V1\n")
        sb.append("[USER]\n")
        if (user != null) {
            sb.append("${user.username}|${user.email}|${user.passwordHash}|${user.monthlyBudgetLimit}|${user.enableNotification}|${user.isDarkMode}\n")
        }
        sb.append("[CATEGORIES]\n")
        cats.forEach {
            sb.append("${it.id}|${it.name}|${it.icon}|${it.type}|${it.isDefault}\n")
        }
        sb.append("[TRANSACTIONS]\n")
        txs.forEach {
            sb.append("${it.id}|${it.title}|${it.amount}|${it.type}|${it.categoryId}|${it.categoryName}|${it.timestamp}|${it.note}\n")
        }

        try {
            val file = File(context.filesDir, "cuanku_backup.txt")
            file.writeText(sb.toString())
            _toastMessage.value = "Data berhasil dibackup ke local!"
            return file.absolutePath
        } catch (e: Exception) {
            _toastMessage.value = "Gagal membackup data: ${e.localizedMessage}"
            return ""
        }
    }

    fun importRestore(context: Context): Boolean {
        try {
            val file = File(context.filesDir, "cuanku_backup.txt")
            if (!file.exists()) {
                _toastMessage.value = "File backup 'cuanku_backup.txt' tidak ditemukan!"
                return false
            }
            val content = file.readText()
            if (!content.startsWith("CUANKU_BACKUP_V1")) {
                _toastMessage.value = "Format backup tidak valid!"
                return false
            }

            val lines = content.split("\n")
            var currentSection = ""
            viewModelScope.launch {
                // Clear existing transactions to restore fresh
                repository.clearAllTransactions()

                for (line in lines) {
                    if (line.trim().isEmpty()) continue
                    if (line.startsWith("[")) {
                        currentSection = line.trim()
                        continue
                    }
                    val parts = line.split("|")
                    when (currentSection) {
                        "[USER]" -> {
                            if (parts.size >= 6) {
                                val restoredUser = User(
                                    username = parts[0],
                                    email = parts[1],
                                    passwordHash = parts[2],
                                    monthlyBudgetLimit = parts[3].toDoubleOrNull() ?: 0.0,
                                    enableNotification = parts[4].toBoolean(),
                                    isDarkMode = parts[5].toBoolean()
                                )
                                repository.insertUser(restoredUser)
                                _activeUser.value = restoredUser
                                _isDarkMode.value = restoredUser.isDarkMode
                            }
                        }
                        "[CATEGORIES]" -> {
                            if (parts.size >= 5) {
                                val cat = Category(
                                    id = parts[0].toIntOrNull() ?: 0,
                                    name = parts[1],
                                    icon = parts[2],
                                    type = parts[3],
                                    isDefault = parts[4].toBoolean()
                                )
                                repository.insertCategory(cat)
                            }
                        }
                        "[TRANSACTIONS]" -> {
                            if (parts.size >= 8) {
                                val tx = Transaction(
                                    id = parts[0].toIntOrNull() ?: 0,
                                    title = parts[1],
                                    amount = parts[2].toDoubleOrNull() ?: 0.0,
                                    type = parts[3],
                                    categoryId = parts[4].toIntOrNull() ?: 0,
                                    categoryName = parts[5],
                                    timestamp = parts[6].toLongOrNull() ?: System.currentTimeMillis(),
                                    note = parts[7]
                                )
                                repository.insertTransaction(tx)
                            }
                        }
                    }
                }
                _toastMessage.value = "Data berhasil di-restore!"
            }
            return true
        } catch (e: Exception) {
            _toastMessage.value = "Gagal restore data: ${e.localizedMessage}"
            return false
        }
    }

    // --- REPORT EXPORTS ---
    fun generateReportText(format: String): String {
        val list = filteredTransactions.value
        val sb = java.lang.StringBuilder()
        val df = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault())
        
        if (format == "PDF") {
            sb.append("==================================================\n")
            sb.append("                 LAPORAN KEUANGAN                 \n")
            sb.append("                     CUANKU                       \n")
            sb.append("==================================================\n")
            sb.append("Periode Filter: ${filterTimeRange.value}\n")
            sb.append("Dicetak pada: ${df.format(Date())}\n")
            sb.append("Total Pemasukan : Rp ${String.format("%,.0f", totalIncome.value)}\n")
            sb.append("Total Pengeluaran: Rp ${String.format("%,.0f", totalExpense.value)}\n")
            sb.append("Saldo Akhir     : Rp ${String.format("%,.0f", currentBalance.value)}\n")
            sb.append("--------------------------------------------------\n\n")
            sb.append(String.format("%-12s %-15s %-12s %-10s\n", "TANGGAL", "KATEGORI", "JUDUL", "NOMINAL"))
            sb.append("--------------------------------------------------\n")
            list.forEach {
                val dateStr = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(it.timestamp))
                val prefix = if (it.type == "PEMASUKAN") "+" else "-"
                val amountStr = "$prefix${String.format("%,.0f", it.amount)}"
                val titleTrunc = if (it.title.length > 11) it.title.substring(0, 9) + ".." else it.title
                val catTrunc = if (it.categoryName.length > 14) it.categoryName.substring(0, 12) + ".." else it.categoryName
                sb.append(String.format("%-12s %-15s %-12s %-10s\n", dateStr, catTrunc, titleTrunc, amountStr))
            }
            sb.append("--------------------------------------------------\n")
            sb.append("Terima kasih telah menggunakan layanan CUANKU!\n")
        } else {
            // Excel CSV
            sb.append("ID;Tanggal;Judul;Jenis;Kategori;Nominal;Catatan\n")
            list.forEach {
                val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(it.timestamp))
                val cleanNote = it.note.replace(";", ",")
                sb.append("${it.id};$dateStr;${it.title};${it.type};${it.categoryName};${it.amount};$cleanNote\n")
            }
        }
        return sb.toString()
    }
}

// Data class for automated parsing
data class ParsedTransaction(
    val title: String,
    val amount: Double,
    val type: String,
    val categoryId: Int,
    val categoryName: String
)

// Factory
class CuankuViewModelFactory(private val repository: CuankuRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(CuankuViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return CuankuViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
