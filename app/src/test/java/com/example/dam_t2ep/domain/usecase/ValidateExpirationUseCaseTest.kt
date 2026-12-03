package com.example.dam_t2ep.domain.usecase

import com.example.dam_t2ep.domain.model.ExpirationStatus
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Business rule 2 (blocking condition #2): an expired package is rejected and the
 * wizard cannot continue, and the near-expiry band classifies the rest.
 *
 * The use case reads [LocalDate.now] internally, so every input is built relative
 * to today with the very same clock and zone. The boundary is `!isAfter(today)`:
 * a package expiring today is already CADUCADO, and `plusDays(30)` is still
 * PROXIMO_A_CADUCAR because the guard is `<= 30`.
 */
class ValidateExpirationUseCaseTest {

    private val useCase = ValidateExpirationUseCase()

    private fun millisOf(date: LocalDate): Long =
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun today(): LocalDate = LocalDate.now()

    @Test
    fun `a package that expired a year ago is expired`() {
        assertEquals(
            ExpirationStatus.CADUCADO,
            useCase(millisOf(today().minusYears(1)))
        )
    }

    @Test
    fun `a package that expired yesterday is expired`() {
        assertEquals(
            ExpirationStatus.CADUCADO,
            useCase(millisOf(today().minusDays(1)))
        )
    }

    @Test
    fun `a package expiring today is expired`() {
        // Boundary: `!expirationDate.isAfter(today)` makes today count as expired.
        assertEquals(
            ExpirationStatus.CADUCADO,
            useCase(millisOf(today()))
        )
    }

    @Test
    fun `a package expiring tomorrow is near expiry`() {
        assertEquals(
            ExpirationStatus.PROXIMO_A_CADUCAR,
            useCase(millisOf(today().plusDays(1)))
        )
    }

    @Test
    fun `a package expiring in thirty days is near expiry`() {
        // Boundary: the near-expiry band is `<= 30` days.
        assertEquals(
            ExpirationStatus.PROXIMO_A_CADUCAR,
            useCase(millisOf(today().plusDays(30)))
        )
    }

    @Test
    fun `a package expiring in thirty one days is normal`() {
        assertEquals(
            ExpirationStatus.NORMAL,
            useCase(millisOf(today().plusDays(31)))
        )
    }

    @Test
    fun `a package expiring in six months is normal`() {
        assertEquals(
            ExpirationStatus.NORMAL,
            useCase(millisOf(today().plusMonths(6)))
        )
    }

    @Test
    fun `a package expiring in seven days is near expiry`() {
        assertEquals(
            ExpirationStatus.PROXIMO_A_CADUCAR,
            useCase(millisOf(today().plusDays(7)))
        )
    }

    @Test
    fun `the near expiry and normal bands do not collapse`() {
        assertEquals(
            ExpirationStatus.PROXIMO_A_CADUCAR,
            useCase(millisOf(today().plusDays(1)))
        )
        assertEquals(
            ExpirationStatus.NORMAL,
            useCase(millisOf(today().plusMonths(6)))
        )
    }
}
