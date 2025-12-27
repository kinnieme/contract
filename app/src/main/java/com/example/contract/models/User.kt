package com.example.contract.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true)
    val userId: Long = 0,
    val login: String,
    val password: String,
    val role: String = "employee" // Default role is employee
)