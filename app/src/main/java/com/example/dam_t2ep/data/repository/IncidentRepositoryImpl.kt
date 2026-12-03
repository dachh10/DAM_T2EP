package com.example.dam_t2ep.data.repository

import com.example.dam_t2ep.data.local.dao.IncidentDao
import com.example.dam_t2ep.data.mapper.toDomain
import com.example.dam_t2ep.data.mapper.toEntity
import com.example.dam_t2ep.domain.model.Incident
import com.example.dam_t2ep.domain.repository.IncidentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class IncidentRepositoryImpl(
    private val incidentDao: IncidentDao
) : IncidentRepository {
    override suspend fun insertIncident(incident: Incident) {
        incidentDao.insertIncident(incident.toEntity())
    }

    override fun getIncidentsByPackageId(packageId: String): Flow<List<Incident>> {
        return incidentDao.getIncidentsByPackageId(packageId).map { it.map { it.toDomain() } }
    }

    override fun getIncidentsByOperatorId(operatorId: Long): Flow<List<Incident>> {
        return incidentDao.getIncidentsByOperatorId(operatorId).map { it.map { it.toDomain() } }
    }

    override fun getIncidentsByReason(reason: String): Flow<List<Incident>> {
        return incidentDao.getIncidentsByReason(reason).map { it.map { it.toDomain() } }
    }
}