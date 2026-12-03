package com.example.dam_t2ep.data.repository

import androidx.room.withTransaction
import com.example.dam_t2ep.data.local.database.AppDatabase
import com.example.dam_t2ep.data.mapper.toDomain
import com.example.dam_t2ep.data.mapper.toEntity
import com.example.dam_t2ep.domain.model.Delivery
import com.example.dam_t2ep.domain.model.Evidence
import com.example.dam_t2ep.domain.model.PackageStatus
import com.example.dam_t2ep.domain.repository.DeliveryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DeliveryRepositoryImpl(
    private val database: AppDatabase
) : DeliveryRepository {

    /**
     * One transaction for the whole acta: the delivery row first, then every evidence row with
     * the generated delivery id, then the package state. If any write fails, Room rolls the
     * others back, so a half-written delivery can never be read back as complete.
     */
    override suspend fun completeDelivery(
        delivery: Delivery,
        evidences: List<Evidence>,
        deliveredPackageId: String
    ): Long = database.withTransaction {
        val deliveryId = database.deliveryDao().insertDelivery(delivery.toEntity())

        evidences.forEach { evidence ->
            database.evidenceDao().insertEvidence(
                evidence.copy(deliveryId = deliveryId).toEntity()
            )
        }

        database.packageDao().getPackageById(deliveredPackageId)?.let { stored ->
            database.packageDao().updatePackage(stored.copy(status = PackageStatus.ENTREGADO))
        }

        deliveryId
    }

    override suspend fun getDeliveryByPackageId(packageId: String): Delivery? {
        return database.deliveryDao().getDeliveryByPackageId(packageId)?.toDomain()
    }

    override suspend fun getDeliveryById(id: Long): Delivery? {
        return database.deliveryDao().getDeliveryById(id)?.toDomain()
    }

    override fun getDeliveriesByOperator(operatorId: Long): Flow<List<Delivery>> {
        return database.deliveryDao().getDeliveriesByOperator(operatorId)
            .map { list -> list.map { it.toDomain() } }
    }

    override fun getDeliveriesByDateRange(startTime: Long, endTime: Long): Flow<List<Delivery>> {
        return database.deliveryDao().getDeliveriesByDateRange(startTime, endTime)
            .map { list -> list.map { it.toDomain() } }
    }

    override fun getAllDeliveries(): Flow<List<Delivery>> {
        return database.deliveryDao().getAllDeliveries().map { list -> list.map { it.toDomain() } }
    }
}
