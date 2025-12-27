package com.example.contract.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "comments")
data class Comment(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val contractId: Long, // Внешний ключ на contract
    val userId: Long,    // Внешний ключ на user
    val text: String,
    val date: String,
    val time: String
)