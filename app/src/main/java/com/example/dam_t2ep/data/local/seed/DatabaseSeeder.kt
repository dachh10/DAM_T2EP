package com.example.dam_t2ep.data.local.seed

import com.example.dam_t2ep.domain.repository.DestinationRepository
import com.example.dam_t2ep.domain.repository.OperatorRepository
import com.example.dam_t2ep.domain.repository.PackageRepository
import kotlinx.coroutines.flow.first

/**
 * Carga los datos de prueba de [SeedData] una sola vez.
 *
 * Es idempotente: cada conjunto se comprueba por separado. Así funciona en una
 * instalación nueva, en un dispositivo que ya tenía la base creada pero vacía y
 * en uno que ya tenía paquetes pero no el operador de prueba (o al revés).
 *
 * Los destinos se insertan antes que los paquetes porque `packages.destinationId`
 * es una clave foránea hacia `destinations.id`.
 */
object DatabaseSeeder {

    suspend fun seedIfEmpty(
        destinationRepository: DestinationRepository,
        packageRepository: PackageRepository,
        operatorRepository: OperatorRepository
    ) {
        // El operador se comprueba por nombre de usuario, no por "tabla vacía":
        // si el usuario se registró a mano con ese mismo nombre, su cuenta gana.
        if (operatorRepository.getOperatorByUsername(SeedData.demoOperator.username) == null) {
            operatorRepository.insertOperator(SeedData.demoOperator)
        }

        if (packageRepository.getAllPackages().first().isNotEmpty()) return

        SeedData.destinations.forEach { destinationRepository.insertDestination(it) }
        SeedData.packages.forEach { packageRepository.insertPackage(it) }
    }
}
