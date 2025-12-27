package com.example.contract.dao

import androidx.room.*
import com.example.contract.models.User

@Dao
interface UserDao {
    @Query("SELECT * FROM users")
    suspend fun getAll(): List<User>

    @Query("SELECT * FROM users WHERE userId = :userId")
    suspend fun findById(userId: Long): User?

    @Query("SELECT * FROM users WHERE login = :login AND password = :password")
    suspend fun findByLoginAndPassword(login: String, password: String): User?

    @Query("SELECT * FROM users WHERE login = :login")
    suspend fun findByLogin(login: String): User?


    @Insert
    suspend fun insert(user: User): Long

    @Update
    suspend fun update(user: User)

    @Delete
    suspend fun delete(user: User)
}