package com.example.dam_t2ep.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.example.dam_t2ep.data.local.entity.DeliveryEntity
import com.example.dam_t2ep.data.local.entity.EvidenceEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DeliveryDao {
    @Insert
    suspend fun insertDelivery(delivery: DeliveryEntity): Long

    @Query("SELECT * FROM deliveries WHERE packageId = :packageId")
    suspend fun getDeliveryByPackageId(packageId: String): DeliveryEntity?

    @Query("SELECT * FROM deliveries WHERE id = :id")
    suspend fun getDeliveryById(id: Long): DeliveryEntity?

    @Query("SELECT * FROM deliveries WHERE operatorId = :operatorId")
    fun getDeliveriesByOperator(operatorId: Long): Flow<List<DeliveryEntity>>

    @Query("SELECT * FROM deliveries WHERE deliveredAt >= :startTime AND deliveredAt <= :endTime")
    fun getDeliveriesByDateRange(startTime: Long, endTime: Long): Flow<List<DeliveryEntity>>

    /**
     * Every stored delivery, in one query.
     *
     * The route inventory needs to know which packages were already delivered, and asking
     * per card would be one query per row. One flow for the whole table lets the list build
     * a lookup map instead, and Room re-emits it the moment a delivery is inserted.
     */
    @Query("SELECT * FROM deliveries")
    fun getAllDeliveries(): Flow<List<DeliveryEntity>>

    @Transaction
    @Query("SELECT * FROM deliveries WHERE packageId = :packageId")
    suspend fun getDeliveryWithEvidence(packageId: String): DeliveryWithEvidence?

    data class DeliveryWithEvidence(
        @Embedded val delivery: DeliveryEntity,
        @Relation(parentColumn = "id", entityColumn = "deliveryId")
        val evidences: List<EvidenceEntity>
    )
}