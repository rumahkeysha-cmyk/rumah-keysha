package com.example.data.repository

import com.example.data.database.CategoryDao
import com.example.data.database.TransactionDao
import com.example.data.database.UserDao
import com.example.data.model.Category
import com.example.data.model.Transaction
import com.example.data.model.User
import kotlinx.coroutines.flow.Flow

class CuankuRepository(
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val userDao: UserDao
) {
    // Categories
    val allCategories: Flow<List<Category>> = categoryDao.getAllCategories()
    
    fun getCategoriesByType(type: String): Flow<List<Category>> = 
        categoryDao.getCategoriesByType(type)

    suspend fun insertCategory(category: Category): Long = 
        categoryDao.insertCategory(category)

    suspend fun deleteCategory(category: Category) = 
        categoryDao.deleteCategory(category)

    suspend fun checkAndPrepopulateCategories() {
        if (categoryDao.getCount() == 0) {
            val defaults = listOf(
                Category(name = "Gaji", icon = "💼", type = "PEMASUKAN", isDefault = true),
                Category(name = "Investasi", icon = "📈", type = "PEMASUKAN", isDefault = true),
                Category(name = "Sampingan", icon = "📱", type = "PEMASUKAN", isDefault = true),
                Category(name = "Hadiah", icon = "🎁", type = "PEMASUKAN", isDefault = true),
                Category(name = "Pemasukan Lain", icon = "🪙", type = "PEMASUKAN", isDefault = true),

                Category(name = "Makanan", icon = "🍔", type = "PENGELUARAN", isDefault = true),
                Category(name = "Belanja", icon = "🛍️", type = "PENGELUARAN", isDefault = true),
                Category(name = "Transportasi", icon = "🚗", type = "PENGELUARAN", isDefault = true),
                Category(name = "Hiburan", icon = "🍿", type = "PENGELUARAN", isDefault = true),
                Category(name = "Kesehatan", icon = "🏥", type = "PENGELUARAN", isDefault = true),
                Category(name = "Tagihan", icon = "⚡", type = "PENGELUARAN", isDefault = true),
                Category(name = "Pengeluaran Lain", icon = "💸", type = "PENGELUARAN", isDefault = true)
            )
            categoryDao.insertAll(defaults)
        }
    }

    // Transactions
    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()
    val totalIncome: Flow<Double?> = transactionDao.getTotalIncomeFlow()
    val totalExpense: Flow<Double?> = transactionDao.getTotalExpenseFlow()

    suspend fun getTransactionById(id: Int): Transaction? = 
        transactionDao.getTransactionById(id)

    fun getTransactionsByDateRange(startDate: Long, endDate: Long): Flow<List<Transaction>> = 
        transactionDao.getTransactionsByDateRange(startDate, endDate)

    suspend fun insertTransaction(transaction: Transaction): Long = 
        transactionDao.insertTransaction(transaction)

    suspend fun updateTransaction(transaction: Transaction) = 
        transactionDao.updateTransaction(transaction)

    suspend fun deleteTransaction(transaction: Transaction) = 
        transactionDao.deleteTransaction(transaction)

    suspend fun clearAllTransactions() = 
        transactionDao.deleteAllTransactions()

    // Users
    val activeUser: Flow<User?> = userDao.getActiveUserFlow()

    suspend fun getUserByUsername(username: String): User? = 
        userDao.getUserByUsername(username)

    suspend fun insertUser(user: User) = 
        userDao.insertUser(user)

    suspend fun updateUser(user: User) = 
        userDao.updateUser(user)
}
