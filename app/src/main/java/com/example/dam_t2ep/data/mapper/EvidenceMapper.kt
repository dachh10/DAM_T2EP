package com.example.dam_t2ep.data.mapper

import com.example.dam_t2ep.data.local.entity.EvidenceEntity
import com.example.dam_t2ep.domain.model.Evidence
import com.example.dam_t2ep.domain.model.EvidenceType

fun EvidenceEntity.toDomain(): Evidence {
    return Evidence(
        id = this.id,
        deliveryId = this.deliveryId,
        type = this.type,
        filePath = this.filePath,
        durationMs = this.durationMs,
        createdAt = this.createdAt
    )
}

fun Evidence.toEntity(): EvidenceEntity {
    return EvidenceEntity(
        id = this.id,
        deliveryId = this.deliveryId,
        type = this.type,
        filePath = this.filePath,
        durationMs = this.durationMs,
        createdAt = this.createdAt
    )
}