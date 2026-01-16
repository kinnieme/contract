package com.example.contract.dao

import androidx.room.*
import com.example.contract.models.Contract

/**
 * Data Access Object for the Contract entity.
 * Provides methods for database operations related to contracts.
 */
@Dao
interface ContractDao {

    @Query("SELECT * FROM contracts")
    suspend fun getAll(): List<Contract>

    @Insert
    suspend fun insert(contract: Contract): Long

    @Update
    suspend fun update(contract: Contract)

    @Delete
    suspend fun delete(contract: Contract)

    @Query("SELECT * FROM contracts WHERE createdBy = :userId")
    suspend fun getByUserId(userId: Long): List<Contract>

    @Query("SELECT * FROM contracts WHERE id = :id")
    suspend fun findById(id: Long): Contract?
}