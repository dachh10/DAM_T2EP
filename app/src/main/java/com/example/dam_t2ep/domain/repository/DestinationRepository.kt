package com.example.dam_t2ep.domain.repository

import com.example.dam_t2ep.domain.model.Destination

interface DestinationRepository {
    suspend fun insertDestination(destination: Destination)
    suspend fun getDestinationById(id: String): Destination?
    suspend fun getAllDestinations(): List<Destination>
}