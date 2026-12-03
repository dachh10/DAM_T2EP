package com.example.dam_t2ep.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.dam_t2ep.domain.model.EvidenceType

@Entity(
    tableName = "evidences",
    foreignKeys = [ForeignKey(
        entity = DeliveryEntity::class,
        parentColumns = ["id"],
        childColumns = ["deliveryId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("deliveryId")]
)
data class EvidenceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deliveryId: Long,
    val type: EvidenceType,
    val filePath: String,
    val durationMs: Long?,
    val createdAt: Long
)