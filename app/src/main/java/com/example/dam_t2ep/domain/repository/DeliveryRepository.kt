package com.example.dam_t2ep.domain.repository

import com.example.dam_t2ep.domain.model.Delivery
import com.example.dam_t2ep.domain.model.Evidence
import kotlinx.coroutines.flow.Flow

interface DeliveryRepository {
    /**
     * Writes the delivery, all of its evidence and the package's delivered state as one unit.
     *
     * A completed delivery is not complete when only some of its rows made it to Room, so the
     * callers outside the data layer must not have to remember three separate writes.
     */
    suspend fun completeDelivery(
        delivery: Delivery,
        evidences: List<Evidence>,
        deliveredPackageId: String
    ): Long
    suspend fun getDeliveryByPackageId(packageId: String): Delivery?
    suspend fun getDeliveryById(id: Long): Delivery?
    fun getDeliveriesByOperator(operatorId: Long): Flow<List<Delivery>>
    fun getDeliveriesByDateRange(startTime: Long, endTime: Long): Flow<List<Delivery>>

    /** Every stored delivery. Powers the "already delivered" state of the route inventory. */
    fun getAllDeliveries(): Flow<List<Delivery>>
}