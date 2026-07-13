package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.Category
import com.example.data.model.Transaction
import com.example.data.model.User
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [Category::class, Transaction::class, User::class], version = 1, exportSchema = false)
abstract class CuankuDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun userDao(): UserDao

    companion object {
        @Volatile
        private var INSTANCE: CuankuDatabase? = null

        fun getDatabase(context: Context): CuankuDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CuankuDatabase::class.java,
                    "cuanku_database"
                )
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Populate default categories
                        INSTANCE?.let { database ->
                            CoroutineScope(Dispatchers.IO).launch {
                                populateDefaultCategories(database.categoryDao())
                            }
                        }
                    }
                })
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }

        private suspend fun populateDefaultCategories(dao: CategoryDao) {
            val defaults = listOf(
                // Pemasukan
                Category(name = "Gaji", icon = "💼", type = "PEMASUKAN", isDefault = true),
                Category(name = "Investasi", icon = "📈", type = "PEMASUKAN", isDefault = true),
                Category(name = "Sampingan", icon = "📱", type = "PEMASUKAN", isDefault = true),
                Category(name = "Hadiah", icon = "🎁", type = "PEMASUKAN", isDefault = true),
                Category(name = "Pemasukan Lain", icon = "🪙", type = "PEMASUKAN", isDefault = true),

                // Pengeluaran
                Category(name = "Makanan", icon = "🍔", type = "PENGELUARAN", isDefault = true),
                Category(name = "Belanja", icon = "🛍️", type = "PENGELUARAN", isDefault = true),
                Category(name = "Transportasi", icon = "🚗", type = "PENGELUARAN", isDefault = true),
                Category(name = "Hiburan", icon = "🍿", type = "PENGELUARAN", isDefault = true),
                Category(name = "Kesehatan", icon = "🏥", type = "PENGELUARAN", isDefault = true),
                Category(name = "Tagihan", icon = "⚡", type = "PENGELUARAN", isDefault = true),
                Category(name = "Pengeluaran Lain", icon = "💸", type = "PENGELUARAN", isDefault = true)
            )
            dao.insertAll(defaults)
        }
    }
}
