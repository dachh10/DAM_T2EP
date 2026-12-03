package com.example.dam_t2ep.domain.model

data class Incident(
    val id: Long = 0,
    val packageId: String,
    val operatorId: Long,
    val reason: IncidentReason,
    val detail: String?,
    val occurredAt: Long
)
