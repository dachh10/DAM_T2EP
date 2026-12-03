package com.example.dam_t2ep.domain.model

data class Evidence(
    val id: Long = 0,
    val deliveryId: Long,
    val type: EvidenceType,
    val filePath: String,
    val durationMs: Long?,
    val createdAt: Long
)
