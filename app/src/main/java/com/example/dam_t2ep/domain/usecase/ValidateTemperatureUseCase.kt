package com.example.dam_t2ep.domain.usecase

class ValidateTemperatureUseCase {
    operator fun invoke(
        registeredTemp: Double,
        tempMin: Double,
        tempMax: Double
    ): Boolean {
        return registeredTemp in tempMin..tempMax
    }
}