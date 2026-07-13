package com.example

import android.app.Application
import com.example.data.database.CuankuDatabase
import com.example.data.repository.CuankuRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CuankuApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob())

    val database by lazy { CuankuDatabase.getDatabase(this) }
    val repository by lazy { 
        CuankuRepository(
            database.categoryDao(),
            database.transactionDao(),
            database.userDao()
        ) 
    }

    override fun onCreate() {
        super.onCreate()
        // Pre-populate database
        applicationScope.launch {
            repository.checkAndPrepopulateCategories()
        }
    }
}
