package com.example.dam_t2ep.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.dam_t2ep.data.local.entity.DestinationEntity

@Dao
interface DestinationDao {
    @Insert
    suspend fun insertDestination(destination: DestinationEntity)

    @Query("SELECT * FROM destinations WHERE id = :id")
    suspend fun getDestinationById(id: String): DestinationEntity?

    @Query("SELECT * FROM destinations")
    suspend fun getAllDestinations(): List<DestinationEntity>
}