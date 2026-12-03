package com.example.dam_t2ep.domain.usecase

import com.example.dam_t2ep.domain.model.ExpirationStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

class ValidateExpirationUseCase {
    operator fun invoke(expirationDateMillis: Long): ExpirationStatus {
        val today = LocalDate.now()
        // `LocalDate.ofInstant(Instant, ZoneId)` es de Java 9 y Android solo lo
        // expone desde API 31. Con minSdk 26 hay que pasar por ZonedDateTime,
        // que sí existe desde API 26 (donde entró java.time en Android).
        val expirationDate = Instant.ofEpochMilli(expirationDateMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
        val daysUntilExpiration = ChronoUnit.DAYS.between(today, expirationDate)

        return when {
            // Hoy o antes => CADUCADO
            !expirationDate.isAfter(today) -> ExpirationStatus.CADUCADO
            daysUntilExpiration <= 30 -> ExpirationStatus.PROXIMO_A_CADUCAR
            else -> ExpirationStatus.NORMAL
        }
    }
}