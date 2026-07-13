package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey val username: String, // Treat username as primary key
    val email: String,
    val passwordHash: String, // simple string password for local demo
    val profilePic: String = "",
    val monthlyBudgetLimit: Double = 0.0,
    val enableNotification: Boolean = true,
    val isDarkMode: Boolean = true
)
