package com.example.dam_t2ep.domain.repository

import com.example.dam_t2ep.domain.model.Incident
import kotlinx.coroutines.flow.Flow

interface IncidentRepository {
    suspend fun insertIncident(incident: Incident)
    fun getIncidentsByPackageId(packageId: String): Flow<List<Incident>>
    fun getIncidentsByOperatorId(operatorId: Long): Flow<List<Incident>>
    fun getIncidentsByReason(reason: String): Flow<List<Incident>>
}