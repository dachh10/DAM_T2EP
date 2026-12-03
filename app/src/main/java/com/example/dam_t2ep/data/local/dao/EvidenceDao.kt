package com.example.dam_t2ep.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.dam_t2ep.data.local.entity.EvidenceEntity

@Dao
interface EvidenceDao {
    @Insert
    suspend fun insertEvidence(evidence: EvidenceEntity)

    @Query("SELECT * FROM evidences WHERE deliveryId = :deliveryId")
    suspend fun getEvidencesByDeliveryId(deliveryId: Long): List<EvidenceEntity>
}