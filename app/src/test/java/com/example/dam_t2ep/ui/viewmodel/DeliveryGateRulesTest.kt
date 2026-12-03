package com.example.dam_t2ep.ui.viewmodel

import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.domain.model.PackageCategory
import com.example.dam_t2ep.domain.model.PackageStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The gate rules the wizard derives from [DeliveryUiState] alone.
 *
 * This class proves the pure side of the exam's blocking conditions:
 * rule 4 / blocking #4 (mandatory photo, case 9) and rule 5 / blocking #5
 * (mandatory video, case 10) through [DeliveryUiState.evidenceRequirementsMet];
 * rule 6 / blocking #6 (complete receiver, case 11) through
 * [DeliveryUiState.receiverDataComplete]; rule 3 / blocking #3 (geofence, cases 7
 * and 8) through [DeliveryUiState.locationInsideGeofence]; and rule 7 / blocking
 * #7 (signature, case 12) through [DeliveryUiState.signaturePath]. Step 3's label
 * checks and the temperature field parsing are covered as well.
 *
 * No mocks, no coroutines, no Android framework: [DeliveryUiState] is a plain data
 * class and every assertion reads a derived property.
 */
class DeliveryGateRulesTest {

    private fun aPackage(
        requiresPhoto: Boolean = true,
        requiresVideo: Boolean = true,
        tempMin: Double = 2.0,
        tempMax: Double = 8.0
    ) = MedicalPackage(
        id = "PKG-1",
        tracking = "TRK-VAC-0001",
        barcode = null,
        productName = "Vacuna",
        category = PackageCategory.VACUNA,
        isControlled = false,
        lot = "L-1",
        tempMin = tempMin,
        tempMax = tempMax,
        expirationDate = 0L,
        requiresPhoto = requiresPhoto,
        requiresVideo = requiresVideo,
        specialInstructions = null,
        destinationId = "DST-1",
        status = PackageStatus.PENDIENTE
    )

    private fun aDestination(allowedRadius: Int = 100) = Destination(
        id = "DST-1",
        name = "Hospital",
        address = null,
        latitude = 19.2908,
        longitude = -99.6569,
        allowedRadius = allowedRadius
    )

    private fun aState(
        packageData: MedicalPackage? = aPackage(),
        destination: Destination? = aDestination(),
        labelChecks: Set<LabelCheck> = emptySet(),
        gpsDistance: Double? = null,
        photoPaths: Map<EvidenceSlot, String> = emptyMap(),
        videoPath: String? = null,
        receiverName: String = "",
        receiverRole: String = "",
        receiverInstitution: String = "",
        receiverIdDoc: String = "",
        signaturePath: String? = null,
        temperatureInput: String = ""
    ) = DeliveryUiState(
        packageData = packageData,
        destination = destination,
        labelChecks = labelChecks,
        gpsDistance = gpsDistance,
        photoPaths = photoPaths,
        videoPath = videoPath,
        receiverName = receiverName,
        receiverRole = receiverRole,
        receiverInstitution = receiverInstitution,
        receiverIdDoc = receiverIdDoc,
        signaturePath = signaturePath,
        temperatureInput = temperatureInput
    )

    private val bothMandatoryPhotos = mapOf(
        EvidenceSlot.PACKAGE to "/package.jpg",
        EvidenceSlot.LABEL to "/label.jpg"
    )

    // --- Rule 4: photo (blocking #4, case 9) -------------------------------

    @Test
    fun `a photo requiring package with no photos has unmet evidence requirements`() {
        val state = aState(
            packageData = aPackage(requiresPhoto = true, requiresVideo = false),
            photoPaths = emptyMap()
        )

        assertFalse(state.evidenceRequirementsMet)
    }

    @Test
    fun `only the package photo leaves the label photo missing`() {
        val state = aState(
            packageData = aPackage(requiresPhoto = true, requiresVideo = false),
            photoPaths = mapOf(EvidenceSlot.PACKAGE to "/package.jpg")
        )

        assertFalse(state.evidenceRequirementsMet)
    }

    @Test
    fun `both mandatory photos satisfy a photo only package`() {
        val state = aState(
            packageData = aPackage(requiresPhoto = true, requiresVideo = false),
            photoPaths = bothMandatoryPhotos
        )

        assertTrue(state.evidenceRequirementsMet)
    }

    @Test
    fun `a blank photo path counts as missing`() {
        val state = aState(
            packageData = aPackage(requiresPhoto = true, requiresVideo = false),
            photoPaths = mapOf(
                EvidenceSlot.PACKAGE to "  ",
                EvidenceSlot.LABEL to "/label.jpg"
            )
        )

        assertFalse(state.evidenceRequirementsMet)
    }

    @Test
    fun `the optional extra photo slot is not required`() {
        val state = aState(
            packageData = aPackage(requiresPhoto = true, requiresVideo = false),
            photoPaths = bothMandatoryPhotos // no EXTRA entry
        )

        assertTrue(state.evidenceRequirementsMet)
    }

    @Test
    fun `a package requiring neither photo nor video is complete on arrival`() {
        val state = aState(
            packageData = aPackage(requiresPhoto = false, requiresVideo = false),
            photoPaths = emptyMap()
        )

        assertTrue(state.evidenceRequirementsMet)
    }

    @Test
    fun `an unloaded package never satisfies the evidence requirements`() {
        val state = aState(packageData = null)

        assertFalse(state.evidenceRequirementsMet)
    }

    // --- Rule 5: video (blocking #5, case 10) ------------------------------

    @Test
    fun `a video requiring package with no video has unmet evidence requirements`() {
        val state = aState(
            packageData = aPackage(requiresPhoto = true, requiresVideo = true),
            photoPaths = bothMandatoryPhotos,
            videoPath = null
        )

        assertFalse(state.evidenceRequirementsMet)
    }

    @Test
    fun `a recorded video satisfies a video requiring package`() {
        val state = aState(
            packageData = aPackage(requiresPhoto = true, requiresVideo = true),
            photoPaths = bothMandatoryPhotos,
            videoPath = "/custody.mp4"
        )

        assertTrue(state.evidenceRequirementsMet)
    }

    @Test
    fun `a blank video path counts as missing`() {
        val state = aState(
            packageData = aPackage(requiresPhoto = true, requiresVideo = true),
            photoPaths = bothMandatoryPhotos,
            videoPath = "  "
        )

        assertFalse(state.evidenceRequirementsMet)
    }

    @Test
    fun `a package that does not require video needs none`() {
        val state = aState(
            packageData = aPackage(requiresPhoto = true, requiresVideo = false),
            photoPaths = bothMandatoryPhotos,
            videoPath = null
        )

        assertTrue(state.evidenceRequirementsMet)
    }

    // --- Rule 6: receiver (blocking #6, case 11) ---------------------------

    @Test
    fun `a fully blank receiver is incomplete`() {
        assertFalse(aState().receiverDataComplete)
    }

    @Test
    fun `a receiver with only a name is incomplete`() {
        val state = aState(receiverName = "Dra. Ruiz")

        assertFalse(state.receiverDataComplete)
    }

    @Test
    fun `a receiver with name and role but no id document is incomplete`() {
        val state = aState(receiverName = "Dra. Ruiz", receiverRole = "Jefa de Farmacia")

        assertFalse(state.receiverDataComplete)
    }

    @Test
    fun `a receiver with name and id document but no role is incomplete`() {
        val state = aState(receiverName = "Dra. Ruiz", receiverIdDoc = "DOC-123")

        assertFalse(state.receiverDataComplete)
    }

    @Test
    fun `a receiver with name role and id document is complete`() {
        val state = aState(
            receiverName = "Dra. Ruiz",
            receiverRole = "Jefa de Farmacia",
            receiverIdDoc = "DOC-123"
        )

        assertTrue(state.receiverDataComplete)
    }

    @Test
    fun `a whitespace only receiver field is not a value`() {
        val state = aState(
            receiverName = "   ",
            receiverRole = "Jefa de Farmacia",
            receiverIdDoc = "DOC-123"
        )

        assertFalse(state.receiverDataComplete)
    }

    @Test
    fun `the receiver institution is not required`() {
        val state = aState(
            receiverName = "Dra. Ruiz",
            receiverRole = "Jefa de Farmacia",
            receiverIdDoc = "DOC-123",
            receiverInstitution = ""
        )

        assertTrue(state.receiverDataComplete)
    }

    // --- Rule 3: geofence, state side (blocking #3, cases 7 and 8) ---------

    @Test
    fun `no gps fix is not inside the geofence`() {
        val state = aState(gpsDistance = null, destination = aDestination(allowedRadius = 100))

        assertFalse(state.locationInsideGeofence)
    }

    @Test
    fun `no destination is not inside the geofence`() {
        val state = aState(gpsDistance = 50.0, destination = null)

        assertFalse(state.locationInsideGeofence)
    }

    @Test
    fun `a distance inside the radius is inside the geofence`() {
        val state = aState(gpsDistance = 50.0, destination = aDestination(allowedRadius = 100))

        assertTrue(state.locationInsideGeofence)
    }

    @Test
    fun `a distance outside the radius is outside the geofence`() {
        val state = aState(gpsDistance = 150.0, destination = aDestination(allowedRadius = 100))

        assertFalse(state.locationInsideGeofence)
    }

    @Test
    fun `a distance exactly on the radius boundary is inside the geofence`() {
        val state = aState(gpsDistance = 100.0, destination = aDestination(allowedRadius = 100))

        assertTrue(state.locationInsideGeofence)
    }

    // --- Rule 7: signature (blocking #7, case 12) --------------------------

    @Test
    fun `a fresh state has no signature`() {
        assertNull(aState().signaturePath)
    }

    @Test
    fun `a saved signature path marks the delivery as signed`() {
        val state = aState(signaturePath = "/sig.png")

        // The step 7 gate is `signaturePath != null`; this asserts the field
        // semantics the gate reads.
        assertNotNull(state.signaturePath)
        assertEquals("/sig.png", state.signaturePath)
    }

    // --- Step 3: label checks ----------------------------------------------

    @Test
    fun `no label checks is not enough`() {
        assertFalse(aState(labelChecks = emptySet()).labelChecksOk)
    }

    @Test
    fun `four of five label checks are not enough`() {
        val four = LabelCheck.entries.take(4).toSet()

        assertFalse(aState(labelChecks = four).labelChecksOk)
    }

    @Test
    fun `all five label checks are enough`() {
        val all = LabelCheck.entries.toSet()

        assertTrue(aState(labelChecks = all).labelChecksOk)
    }

    // --- Temperature parsing (registeredTemp) ------------------------------

    @Test
    fun `an integer reading parses to a double`() {
        assertEquals(5.0, aState(temperatureInput = "5").registeredTemp!!, 0.0)
    }

    @Test
    fun `a dot decimal reading parses to a double`() {
        assertEquals(5.5, aState(temperatureInput = "5.5").registeredTemp!!, 0.0)
    }

    @Test
    fun `a comma decimal reading from the keypad parses to a double`() {
        assertEquals(36.7, aState(temperatureInput = "36,7").registeredTemp!!, 0.0)
    }

    @Test
    fun `an empty reading parses to null`() {
        assertNull(aState(temperatureInput = "").registeredTemp)
    }

    @Test
    fun `a non numeric reading parses to null`() {
        assertNull(aState(temperatureInput = "abc").registeredTemp)
    }
}
