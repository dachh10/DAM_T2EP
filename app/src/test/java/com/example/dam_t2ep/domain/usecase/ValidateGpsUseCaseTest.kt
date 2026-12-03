package com.example.dam_t2ep.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Business rule 3 (blocking condition #3): the delivery can only continue while the
 * operator's position sits inside the destination's allowed radius.
 *
 * Both the Haversine sanity checks and the geofence verdict are exercised here, so
 * an assertion never has to hardcode metres: expectations are derived from the
 * production [ValidateGpsUseCase.distanceMeters] itself, except for the one
 * plausibility range. The reference point is Toluca (19.2908, -99.6569) as used by
 * the exam cases 7 and 8.
 */
class ValidateGpsUseCaseTest {

    private val useCase = ValidateGpsUseCase()

    private val destLat = 19.2908
    private val destLng = -99.6569

    @Test
    fun `distance between a point and itself is zero`() {
        assertEquals(0.0, useCase.distanceMeters(destLat, destLng, destLat, destLng), 1e-6)
    }

    @Test
    fun `distance is symmetric`() {
        val otherLat = 19.3008
        val otherLng = -99.6469

        val there = useCase.distanceMeters(destLat, destLng, otherLat, otherLng)
        val back = useCase.distanceMeters(otherLat, otherLng, destLat, destLng)

        assertEquals(there, back, 1e-6)
    }

    @Test
    fun `one hundredth of a degree of latitude is about one point one kilometres`() {
        val distance = useCase.distanceMeters(destLat, destLng, destLat + 0.01, destLng)

        assertTrue("expected ~1112 m but was $distance", distance in 1100.0..1125.0)
    }

    @Test
    fun `a point inside the allowed radius is accepted`() {
        // ~11 m north of the destination, well inside a 100 m radius (case 7).
        assertTrue(useCase(destLat + 0.0001, destLng, destLat, destLng, 100.0))
    }

    @Test
    fun `a point outside the allowed radius is rejected`() {
        // ~1.1 km north of the destination, far outside a 100 m radius (case 8).
        assertFalse(useCase(destLat + 0.01, destLng, destLat, destLng, 100.0))
    }

    @Test
    fun `the geofence boundary is inclusive`() {
        // Distance 0 against an allowed radius of 0 must still be inside (`<=`).
        assertTrue(useCase(destLat, destLng, destLat, destLng, 0.0))
    }

    @Test
    fun `the radius boundary matches the measured distance`() {
        val currentLat = destLat + 0.01
        val measured = useCase.distanceMeters(currentLat, destLng, destLat, destLng)

        assertEquals(measured <= 1113.0, useCase(currentLat, destLng, destLat, destLng, 1113.0))
    }

    @Test
    fun `a radius that does not reach the point is rejected`() {
        val currentLat = destLat + 0.01
        val measured = useCase.distanceMeters(currentLat, destLng, destLat, destLng)

        // A radius one metre short of the measured distance must reject.
        assertEquals(
            measured <= measured - 1.0,
            useCase(currentLat, destLng, destLat, destLng, measured - 1.0)
        )
        assertFalse(useCase(currentLat, destLng, destLat, destLng, measured - 1.0))
    }

    @Test
    fun `the shared radius comparison is inclusive on its boundary`() {
        assertTrue(isInsideAllowedRadius(100.0, 100.0))
        assertTrue(isInsideAllowedRadius(50.0, 100.0))
        assertFalse(isInsideAllowedRadius(100.1, 100.0))
    }
}
