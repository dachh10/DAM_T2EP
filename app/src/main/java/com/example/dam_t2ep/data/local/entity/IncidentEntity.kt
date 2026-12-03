package com.example.dam_t2ep.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.dam_t2ep.domain.model.IncidentReason

@Entity(tableName = "incidents", indices = [Index("packageId")])
data class IncidentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageId: String,
    val operatorId: Long,
    val reason: IncidentReason,
    val detail: String?,
    val occurredAt: Long
)