package com.example.dam_t2ep.data.mapper

import com.example.dam_t2ep.data.local.entity.IncidentEntity
import com.example.dam_t2ep.domain.model.Incident
import com.example.dam_t2ep.domain.model.IncidentReason

fun IncidentEntity.toDomain(): Incident {
    return Incident(
        id = this.id,
        packageId = this.packageId,
        operatorId = this.operatorId,
        reason = this.reason,
        detail = this.detail,
        occurredAt = this.occurredAt
    )
}

fun Incident.toEntity(): IncidentEntity {
    return IncidentEntity(
        id = this.id,
        packageId = this.packageId,
        operatorId = this.operatorId,
        reason = this.reason,
        detail = this.detail,
        occurredAt = this.occurredAt
    )
}