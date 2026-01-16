package com.example.contract.dao

import androidx.room.*
import com.example.contract.models.Comment

@Dao
interface CommentDao {

    @Query("SELECT * FROM comments")
    suspend fun getAll(): List<Comment>

    @Query("SELECT * FROM comments WHERE id = :id")
    suspend fun findById(id: Long): Comment?

    @Query("SELECT * FROM comments WHERE contractId = :contractId")
    suspend fun getByContractId(contractId: Long): List<Comment>

    @Query("SELECT * FROM comments WHERE userId = :userId")
    suspend fun getByUserId(userId: Long): List<Comment>

    @Insert
    suspend fun insert(comment: Comment): Long

    @Update
    suspend fun update(comment: Comment)

    @Delete
    suspend fun delete(comment: Comment)
}