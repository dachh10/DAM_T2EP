package com.example.dam_t2ep.data.repository

import com.example.dam_t2ep.data.local.dao.DestinationDao
import com.example.dam_t2ep.data.mapper.toDomain
import com.example.dam_t2ep.data.mapper.toEntity
import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.domain.repository.DestinationRepository

class DestinationRepositoryImpl(
    private val destinationDao: DestinationDao
) : DestinationRepository {
    override suspend fun insertDestination(destination: Destination) {
        destinationDao.insertDestination(destination.toEntity())
    }

    override suspend fun getDestinationById(id: String): Destination? {
        return destinationDao.getDestinationById(id)?.toDomain()
    }

    override suspend fun getAllDestinations(): List<Destination> {
        return destinationDao.getAllDestinations().map { it.toDomain() }
    }
}