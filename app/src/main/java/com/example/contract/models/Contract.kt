package com.example.contract.models

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contracts")
data class Contract(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val number: String,
    val parties: String,
    val description: String,
    val status: String,
    val dateStart: String, // Можно использовать Date или LocalDate, но для простоты строка
    val dateEnd: String,
    val createdBy: Long, // Ссылка на userId
    val createdAt: String,
    val updatedAt: String
)