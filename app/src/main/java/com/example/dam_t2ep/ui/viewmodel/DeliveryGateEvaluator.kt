package com.example.dam_t2ep.ui.viewmodel

import com.example.dam_t2ep.domain.model.ExpirationStatus
import com.example.dam_t2ep.domain.model.PackageStatus
import com.example.dam_t2ep.domain.usecase.ValidateExpirationUseCase
import com.example.dam_t2ep.domain.usecase.ValidateTemperatureUseCase

/**
 * Todas las decisiones de bloqueo del asistente, como función pura de un estado.
 *
 * El ViewModel antes las calculaba dentro de sus propios métodos, lo que hacía
 * imposible probar los gates reales sin un ViewModel, corrutinas y un `Context`.
 * Al evaluar siempre este objeto —y no reimplementar las reglas en cada pantalla—
 * el resumen, los botones y el submit no pueden discrepar, y las pruebas pueden
 * llamar exactamente la misma lógica que corre en la app.
 */
class DeliveryGateEvaluator(
    private val validateTemperature: ValidateTemperatureUseCase,
    private val validateExpiration: ValidateExpirationUseCase
) {

    /**
     * Si el paso actual está completo y se puede avanzar. En el último paso la
     * pregunta deja de ser "¿puedo salir?" y pasa a ser "¿puedo escribir la entrega?".
     */
    fun canAdvanceFrom(state: DeliveryUiState): Boolean = when (state.step) {
        // El día de hoy cuenta como caducado, y un paquete ya entregado no se entrega dos veces.
        DeliveryWizardStep.PACKAGE_DATA ->
            state.packageData?.status == PackageStatus.PENDIENTE &&
                state.expirationStatus != ExpirationStatus.CADUCADO

        DeliveryWizardStep.TEMPERATURE ->
            state.packageData?.let { pkg ->
                state.registeredTemp?.let { temp ->
                    validateTemperature(temp, pkg.tempMin, pkg.tempMax)
                }
            } ?: false

        DeliveryWizardStep.LABEL_VALIDATION -> state.labelChecksOk

        DeliveryWizardStep.LOCATION -> state.locationInsideGeofence

        DeliveryWizardStep.EVIDENCE -> state.evidenceRequirementsMet

        DeliveryWizardStep.RECEIVER -> state.receiverDataComplete

        DeliveryWizardStep.SIGNATURE -> !state.signaturePath.isNullOrBlank()

        DeliveryWizardStep.SUMMARY -> canSubmit(state)
    }

    /** El veredicto de cada regla, en el orden en que el operador las recorrió. */
    fun summaryChecks(state: DeliveryUiState): List<SummaryCheck> {
        val pkg = state.packageData ?: return emptyList()
        val reading = state.registeredTemp
        return listOf(
            SummaryCheck(
                id = SummaryCheckId.TEMPERATURE,
                ok = reading != null && validateTemperature(reading, pkg.tempMin, pkg.tempMax)
            ),
            SummaryCheck(
                id = SummaryCheckId.EXPIRATION,
                ok = validateExpiration(pkg.expirationDate) != ExpirationStatus.CADUCADO
            ),
            SummaryCheck(id = SummaryCheckId.LABEL, ok = state.labelChecksOk),
            SummaryCheck(id = SummaryCheckId.LOCATION, ok = state.locationInsideGeofence),
            SummaryCheck(id = SummaryCheckId.EVIDENCE, ok = state.evidenceRequirementsMet),
            SummaryCheck(id = SummaryCheckId.RECEIVER, ok = state.receiverDataComplete),
            SummaryCheck(id = SummaryCheckId.SIGNATURE, ok = !state.signaturePath.isNullOrBlank())
        )
    }

    /** Solo se puede escribir si hay algo que resumir y todas las reglas están satisfechas. */
    fun canSubmit(state: DeliveryUiState): Boolean {
        val checks = summaryChecks(state)
        return checks.isNotEmpty() && checks.all { it.ok }
    }
}
