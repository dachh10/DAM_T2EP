package com.example.dam_t2ep.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.dam_t2ep.data.local.entity.OperatorEntity

@Dao
interface OperatorDao {
    @Insert
    suspend fun insertOperator(operator: OperatorEntity)

    @Query("SELECT * FROM operators WHERE username = :username")
    suspend fun getOperatorByUsername(username: String): OperatorEntity?

    @Query("SELECT * FROM operators WHERE id = :id")
    suspend fun getOperatorById(id: Long): OperatorEntity?
}