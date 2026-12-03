package com.example.dam_t2ep.data.repository

import com.example.dam_t2ep.data.local.dao.EvidenceDao
import com.example.dam_t2ep.data.mapper.toDomain
import com.example.dam_t2ep.data.mapper.toEntity
import com.example.dam_t2ep.domain.model.Evidence
import com.example.dam_t2ep.domain.repository.EvidenceRepository

class EvidenceRepositoryImpl(
    private val evidenceDao: EvidenceDao
) : EvidenceRepository {
    override suspend fun insertEvidence(evidence: Evidence) {
        evidenceDao.insertEvidence(evidence.toEntity())
    }

    override suspend fun getEvidencesByDeliveryId(deliveryId: Long): List<Evidence> {
        return evidenceDao.getEvidencesByDeliveryId(deliveryId).map { it.toDomain() }
    }
}