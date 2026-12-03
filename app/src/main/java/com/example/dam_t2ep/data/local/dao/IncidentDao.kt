package com.example.dam_t2ep.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.dam_t2ep.data.local.entity.IncidentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IncidentDao {
    @Insert
    suspend fun insertIncident(incident: IncidentEntity)

    @Query("SELECT * FROM incidents WHERE packageId = :packageId")
    fun getIncidentsByPackageId(packageId: String): Flow<List<IncidentEntity>>

    @Query("SELECT * FROM incidents WHERE operatorId = :operatorId")
    fun getIncidentsByOperatorId(operatorId: Long): Flow<List<IncidentEntity>>

    @Query("SELECT * FROM incidents WHERE reason = :reason")
    fun getIncidentsByReason(reason: String): Flow<List<IncidentEntity>>
}