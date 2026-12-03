package com.example.dam_t2ep.domain.usecase

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Business rule 1 (blocking condition #1): the registered temperature must fall
 * inside the package's cold-chain range, `tempMin <= registeredTemp <= tempMax`.
 *
 * The range is inclusive on both ends, which is what cases 1/2/3 of the exam
 * (correct reading, too high, too low) depend on. The use case is pure, so no
 * Android framework and no clock are involved.
 */
class ValidateTemperatureUseCaseTest {

    private val useCase = ValidateTemperatureUseCase()

    @Test
    fun `temperature inside the range is accepted`() {
        assertTrue(useCase(5.0, 2.0, 8.0))
    }

    @Test
    fun `temperature above the upper bound is rejected`() {
        assertFalse(useCase(9.0, 2.0, 8.0))
    }

    @Test
    fun `temperature below the lower bound is rejected`() {
        assertFalse(useCase(1.0, 2.0, 8.0))
    }

    @Test
    fun `temperature at the inclusive lower bound is accepted`() {
        assertTrue(useCase(2.0, 2.0, 8.0))
    }

    @Test
    fun `temperature at the inclusive upper bound is accepted`() {
        assertTrue(useCase(8.0, 2.0, 8.0))
    }

    @Test
    fun `temperature just below the lower bound is rejected`() {
        assertFalse(useCase(1.99, 2.0, 8.0))
    }

    @Test
    fun `temperature just above the upper bound is rejected`() {
        assertFalse(useCase(8.01, 2.0, 8.0))
    }

    @Test
    fun `temperature below a frozen range is rejected`() {
        assertFalse(useCase(6.0, 15.0, 25.0))
    }

    @Test
    fun `temperature inside a frozen range is accepted`() {
        assertTrue(useCase(20.0, 15.0, 25.0))
    }

    @Test
    fun `temperature inside a negative freezer range is accepted`() {
        assertTrue(useCase(-20.0, -25.0, -15.0))
    }

    @Test
    fun `temperature above a negative freezer range is rejected`() {
        assertFalse(useCase(0.0, -25.0, -15.0))
    }
}
