package com.example.dam_t2ep.domain.usecase

/**
 * La comparación con el radio permitido, en un solo lugar.
 *
 * La distancia se calcula en [ValidateGpsUseCase], pero el veredicto final se
 * necesita también en el estado del asistente y al guardar la entrega. Si cada
 * sitio escribiera su propio `<=`, un cambio en la regla podría quedar a medias.
 */
fun isInsideAllowedRadius(distanceMeters: Double, allowedRadius: Double): Boolean =
    distanceMeters <= allowedRadius

class ValidateGpsUseCase {
    operator fun invoke(
        currentLat: Double,
        currentLng: Double,
        destinationLat: Double,
        destinationLng: Double,
        allowedRadius: Double
    ): Boolean {
        val distance = calculateDistance(currentLat, currentLng, destinationLat, destinationLng)
        return isInsideAllowedRadius(distance, allowedRadius)
    }

    /** Distancia en metros entre dos coordenadas (fórmula de Haversine). */
    fun distanceMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double = calculateDistance(lat1, lon1, lat2, lon2)

    private fun calculateDistance(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val earthRadius = 6371000.0 // Radio de la Tierra en metros
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return earthRadius * c
    }
}