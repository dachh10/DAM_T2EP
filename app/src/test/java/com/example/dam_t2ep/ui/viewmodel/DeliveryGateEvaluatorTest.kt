package com.example.dam_t2ep.ui.viewmodel

import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.domain.model.ExpirationStatus
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.domain.model.PackageCategory
import com.example.dam_t2ep.domain.model.PackageStatus
import com.example.dam_t2ep.domain.usecase.ValidateExpirationUseCase
import com.example.dam_t2ep.domain.usecase.ValidateTemperatureUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/**
 * Pruebas sobre los gates REALES de producción: el mismo [DeliveryGateEvaluator] que
 * usan el resumen, los botones y el submit. Los tests anteriores comprobaban
 * propiedades derivadas del estado, así que una regla podía romperse en el
 * ViewModel sin que ningún test lo viera.
 */
class DeliveryGateEvaluatorTest {

    private val gates = DeliveryGateEvaluator(
        ValidateTemperatureUseCase(),
        ValidateExpirationUseCase()
    )

    private fun millisOf(date: LocalDate): Long =
        date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun aPackage(
        expiration: LocalDate = LocalDate.now().plusDays(60),
        requiresPhoto: Boolean = true,
        requiresVideo: Boolean = true
    ) = MedicalPackage(
        id = "PKG-1",
        tracking = "TRK-VAC-0001",
        barcode = null,
        productName = "Vacuna Antigripal",
        category = PackageCategory.VACUNA,
        isControlled = false,
        lot = "VG26A01",
        tempMin = 2.0,
        tempMax = 8.0,
        expirationDate = millisOf(expiration),
        requiresPhoto = requiresPhoto,
        requiresVideo = requiresVideo,
        specialInstructions = null,
        destinationId = "DST-1",
        status = PackageStatus.PENDIENTE
    )

    private fun aDestination() = Destination(
        id = "DST-1",
        name = "Hospital",
        address = null,
        latitude = 19.4326,
        longitude = -99.1332,
        allowedRadius = 100
    )

    /** Una entrega en la que todas las reglas están satisfechas. */
    private fun aValidState(pkg: MedicalPackage = aPackage()) = DeliveryUiState(
        packageData = pkg,
        destination = aDestination(),
        expirationStatus = ExpirationStatus.NORMAL,
        temperatureInput = "5.0",
        labelChecks = LabelCheck.entries.toSet(),
        gpsDistance = 50.0,
        photoPaths = mapOf(
            EvidenceSlot.PACKAGE to "/package.jpg",
            EvidenceSlot.LABEL to "/label.jpg"
        ),
        videoPath = "/custody.mp4",
        receiverName = "Dra. Ruiz",
        receiverRole = "Jefa de Farmacia",
        receiverIdDoc = "DOC-123",
        signaturePath = "/signature.png",
        wizardStep = DeliveryWizardStep.SUMMARY.index
    )

    @Test
    fun `caso 13 una entrega completamente valida puede escribirse`() {
        val state = aValidState()

        assertTrue(gates.canSubmit(state))
        assertTrue(gates.canAdvanceFrom(state))
        assertEquals(7, gates.summaryChecks(state).size)
        assertTrue(gates.summaryChecks(state).all { it.ok })
        assertTrue(gates.summaryChecks(state).none { !it.ok })
    }

    @Test
    fun `caso 13 cada paso de una entrega valida permite avanzar`() {
        val valid = aValidState()

        DeliveryWizardStep.entries.forEach { step ->
            assertTrue(
                "El paso ${step.index} debería estar completo",
                gates.canAdvanceFrom(valid.copy(wizardStep = step.index))
            )
        }
    }

    @Test
    fun `temperatura correcta alta y baja bloquean o permiten segun el rango`() {
        val valid = aValidState()

        assertTrue(gates.canSubmit(valid.copy(temperatureInput = "2.0")))
        assertTrue(gates.canSubmit(valid.copy(temperatureInput = "8.0")))
        assertFalse(gates.canSubmit(valid.copy(temperatureInput = "9.0")))
        assertFalse(gates.canSubmit(valid.copy(temperatureInput = "1.0")))
        assertFalse(gates.canSubmit(valid.copy(temperatureInput = "")))
    }

    @Test
    fun `producto normal proximo a caducar y caducado con gates reales`() {
        val near = aPackage(expiration = LocalDate.now().plusDays(30))
        val expired = aPackage(expiration = LocalDate.now().minusDays(1))

        assertTrue(gates.canSubmit(aValidState()))
        assertTrue(gates.canSubmit(aValidState(near).copy(expirationStatus = ExpirationStatus.PROXIMO_A_CADUCAR)))
        assertFalse(gates.canSubmit(aValidState(expired).copy(expirationStatus = ExpirationStatus.CADUCADO)))
    }

    @Test
    fun `gps dentro y fuera del radio con gates reales`() {
        val valid = aValidState()

        assertTrue(gates.canSubmit(valid.copy(gpsDistance = 100.0)))
        assertFalse(gates.canSubmit(valid.copy(gpsDistance = 185.0)))
        assertFalse(gates.canSubmit(valid.copy(gpsDistance = null)))
    }

    @Test
    fun `foto y video obligatorios faltantes bloquean el submit`() {
        val valid = aValidState()

        assertFalse(gates.canSubmit(valid.copy(photoPaths = emptyMap())))
        assertFalse(gates.canSubmit(valid.copy(videoPath = null)))

        val neither = aValidState(aPackage(requiresPhoto = false, requiresVideo = false))
            .copy(photoPaths = emptyMap(), videoPath = null)
        assertTrue(gates.canSubmit(neither))
    }

    @Test
    fun `receptor incompleto bloquea el submit`() {
        val valid = aValidState()

        assertFalse(gates.canSubmit(valid.copy(receiverName = "")))
        assertFalse(gates.canSubmit(valid.copy(receiverRole = "")))
        assertFalse(gates.canSubmit(valid.copy(receiverIdDoc = "")))
        assertTrue(gates.canSubmit(valid.copy(receiverInstitution = "")))
    }

    @Test
    fun `sin firma no se puede avanzar ni escribir la entrega`() {
        val unsigned = aValidState().copy(signaturePath = null)

        assertFalse(gates.canSubmit(unsigned))
        assertFalse(
            gates.canAdvanceFrom(
                unsigned.copy(wizardStep = DeliveryWizardStep.SIGNATURE.index)
            )
        )
        assertTrue(gates.canSubmit(unsigned.copy(signaturePath = "/signature.png")))
    }

    @Test
    fun `un estado sin paquete no resumen nada y nunca permite escribir`() {
        val empty = DeliveryUiState()

        assertTrue(gates.summaryChecks(empty).isEmpty())
        assertFalse(gates.canSubmit(empty))
        assertFalse(gates.canAdvanceFrom(empty))
    }
}
