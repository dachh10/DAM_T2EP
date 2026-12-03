package com.example.dam_t2ep.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.dam_t2ep.domain.model.PackageCategory
import com.example.dam_t2ep.domain.model.PackageStatus

@Entity(
    tableName = "packages",
    foreignKeys = [ForeignKey(
        entity = DestinationEntity::class,
        parentColumns = ["id"],
        childColumns = ["destinationId"]
    )],
    indices = [
        Index(value = ["tracking"], unique = true),
        Index("destinationId")
    ]
)
data class PackageEntity(
    @PrimaryKey val id: String,
    val tracking: String,
    val barcode: String?,
    val productName: String,
    val category: PackageCategory,
    val isControlled: Boolean,
    val lot: String,
    val tempMin: Double,
    val tempMax: Double,
    val expirationDate: Long, // Almacenado como Long para simplificar, usaremos un TypeConverter si es necesario para LocalDate
    val requiresPhoto: Boolean,
    val requiresVideo: Boolean,
    val specialInstructions: String?,
    val destinationId: String,
    val status: PackageStatus
)