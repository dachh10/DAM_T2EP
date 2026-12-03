package com.example.dam_t2ep.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.dam_t2ep.domain.model.ExpirationStatus

@Entity(
    tableName = "deliveries",
    foreignKeys = [
        ForeignKey(PackageEntity::class, ["id"], ["packageId"]),
        ForeignKey(OperatorEntity::class, ["id"], ["operatorId"])
    ],
    indices = [Index("packageId"), Index("operatorId"), Index("deliveredAt")]
)
data class DeliveryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageId: String,
    val operatorId: Long,
    val deliveredAt: Long,
    val registeredTemp: Double,
    val tempMinAllowed: Double,
    val tempMaxAllowed: Double,
    val expirationStatus: ExpirationStatus,
    val labelChecksOk: Boolean,
    val gpsLat: Double,
    val gpsLng: Double,
    val gpsDistance: Double,
    val gpsAccuracy: Float?,
    val gpsValid: Boolean,
    val receiverName: String,
    val receiverRole: String,
    val receiverInstitution: String?,
    val receiverIdDoc: String,
    val signaturePath: String
)