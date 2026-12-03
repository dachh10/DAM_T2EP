package com.example.dam_t2ep.domain.repository

import com.example.dam_t2ep.domain.model.Evidence

interface EvidenceRepository {
    suspend fun insertEvidence(evidence: Evidence)
    suspend fun getEvidencesByDeliveryId(deliveryId: Long): List<Evidence>
}