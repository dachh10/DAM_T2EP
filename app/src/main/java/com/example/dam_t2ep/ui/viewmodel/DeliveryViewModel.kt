package com.example.dam_t2ep.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dam_t2ep.domain.model.Delivery
import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.domain.model.Evidence
import com.example.dam_t2ep.domain.model.EvidenceType
import com.example.dam_t2ep.domain.model.ExpirationStatus
import com.example.dam_t2ep.domain.model.Incident
import com.example.dam_t2ep.domain.model.IncidentReason
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.domain.model.Operator
import com.example.dam_t2ep.domain.repository.DeliveryRepository
import com.example.dam_t2ep.domain.repository.DestinationRepository
import com.example.dam_t2ep.domain.repository.EvidenceRepository
import com.example.dam_t2ep.domain.repository.IncidentRepository
import com.example.dam_t2ep.domain.repository.OperatorRepository
import com.example.dam_t2ep.domain.repository.PackageRepository
import com.example.dam_t2ep.domain.usecase.ValidateExpirationUseCase
import com.example.dam_t2ep.domain.usecase.ValidateGpsUseCase
import com.example.dam_t2ep.domain.usecase.ValidateTemperatureUseCase
import com.example.dam_t2ep.domain.usecase.isInsideAllowedRadius
import com.example.dam_t2ep.util.GeoFix
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DeliveryUiState(
    val packageData: MedicalPackage? = null,
    val destination: Destination? = null,
    val operator: Operator? = null,
    val delivery: Delivery? = null,
    val isSubmitting: Boolean = false,
    val submitted: Boolean = false,
    val incidentRegistered: Boolean = false,
    val lastDeliveryId: Long? = null,
    val reportPath: String? = null,
    val error: String? = null,

    /**
     * Expiry verdict of the loaded package, resolved once when the package loads.
     *
     * It lives in the state rather than behind a getter because every wizard step
     * renders it: a getter reading `_uiState.value` would not recompose when the
     * package finally arrives.
     */
    val expirationStatus: ExpirationStatus? = null,

    // --- Delivery wizard ---------------------------------------------------
    /** Position in the eight-step flow, as stored in [DeliveryWizardStep.index]. */
    val wizardStep: Int = 1,
    /** Raw operator input for the registered temperature, kept verbatim so the field never fights the keyboard. */
    val temperatureInput: String = "",
    /** Label confirmations completed in step 3; a subset of [LabelCheck]. */
    val labelChecks: Set<LabelCheck> = emptySet(),

    // --- Delivery wizard, step 4 (location) --------------------------------
    /** How far the location acquisition of step 4 has got. */
    val locationState: LocationFixState = LocationFixState.IDLE,
    /** The last fix the platform handed over, with the accuracy it reported. */
    val gpsFix: GeoFix? = null,
    /**
     * Metres between [gpsFix] and [destination], resolved here rather than by the
     * screen so the geofence rule has exactly one owner. Null until both ends exist.
     */
    val gpsDistance: Double? = null,

    // --- Delivery wizard, step 5 (evidence) --------------------------------
    /**
     * Path of the photograph captured for each slot of step 5, keyed by slot.
     *
     * A map instead of three separate fields because the step renders its slots from a
     * list: a missing key already means the slot is empty, and a newly added slot cannot
     * be handled in one place while being forgotten in another.
     */
    val photoPaths: Map<EvidenceSlot, String> = emptyMap(),
    /** Path of the recorded custody video, or null while none has been recorded. */
    val videoPath: String? = null,
    /**
     * Duration the recorder measured for [videoPath], in milliseconds.
     *
     * It travels beside the path because it is what proves the exam's fifteen-second
     * bound was respected, and nobody can measure it later without re-opening the file.
     */
    val videoDurationMs: Long? = null,

    // --- Delivery wizard, step 6 (receiver) --------------------------------
    /** Full name of the professional accepting custody, as typed in step 6. */
    val receiverName: String = "",
    /** Their role or specialty, e.g. "Jefe de Farmacia". */
    val receiverRole: String = "",
    /**
     * The institution or department the transfer is recorded against.
     *
     * Not a required field, and not an editable one. It is seeded from the package's own
     * delivery point when the package loads and is then displayed fixed, so the delivery
     * records the destination the shipment actually went to instead of accepting a value
     * typed over it. Held as a plain string rather than as a nullable one so the field has a
     * single representation while it is being shown; the nullable domain field is filled at
     * submit time.
     *
     * Seeding it in the ViewModel rather than in the screen matters: the value has to be
     * there the moment the step is reached, and it has to travel with the delivery even if
     * the operator never looks at it.
     */
    val receiverInstitution: String = "",
    /** Their official identification document number. */
    val receiverIdDoc: String = "",

    // --- Delivery wizard, step 7 (signature) -------------------------------
    /**
     * Path of the PNG that holds the receiver's signature, or `null` while step 7 is unsigned.
     *
     * The path is the whole state of this step. A signature exists once its file has been
     * written, so carrying the path is the same as carrying the signature, and it stays
     * `null` until the operator saves one — which is what makes an unsigned delivery
     * impossible to complete rather than merely inconvenient.
     */
    val signaturePath: String? = null
) {

    /** The step the wizard is currently rendering. */
    val step: DeliveryWizardStep get() = DeliveryWizardStep.fromIndex(wizardStep)

    /**
     * The reading the operator typed, or `null` while the field is empty or does
     * not parse. Both `.` and `,` are accepted so a comma-decimal keypad works.
     */
    val registeredTemp: Double? get() = temperatureInput.replace(',', '.').toDoubleOrNull()

    /** True only once all five mandatory label confirmations are done. */
    val labelChecksOk: Boolean get() = labelChecks.size == LabelCheck.entries.size

    /**
     * True only when a fix exists, the package has a destination, and that fix sits
     * inside the destination's allowed radius (business rule 3).
     *
     * Written as the positive condition on purpose: a missing fix or a missing
     * destination is simply not "inside", so an unproven position can never be read
     * as a valid one.
     */
    val locationInsideGeofence: Boolean
        get() {
            val distance = gpsDistance ?: return false
            val radius = destination?.allowedRadius ?: return false
            return isInsideAllowedRadius(distance, radius.toDouble())
        }

    /**
     * True only once step 5 holds everything this package requires: a photograph in
     * every mandatory slot when the package asks for photographs, plus the custody
     * video when it asks for one (business rules 5 and 6).
     *
     * Written as the positive condition on purpose: a package that has not loaded, and
     * a path that is blank, are both simply not proof — so an untouched step can never
     * be read as finished. A container the protocol flags as needing neither
     * photographs nor video is complete the moment it arrives, which is its own rule.
     *
     * The optional extra slot is deliberately not consulted: it is offered, never owed,
     * so demanding it would invent a requirement the protocol does not have.
     */
    val evidenceRequirementsMet: Boolean
        get() {
            val pkg = packageData ?: return false
            val requiredSlots = if (pkg.requiresPhoto) {
                EvidenceSlot.entries.filter { it.mandatory }
            } else {
                emptyList()
            }
            val photosOk = requiredSlots.all { slot -> !photoPaths[slot].isNullOrBlank() }
            val videoOk = !pkg.requiresVideo || !videoPath.isNullOrBlank()
            return photosOk && videoOk
        }

    /**
     * True only once the three required receiver fields carry something the operator typed.
     *
     * The exam makes the name, the role and the identification mandatory before the
     * signature and forbids moving on with any of them empty. Each of the three is required
     * both on its own and as part of the pair, so the check is written field by field rather
     * than as a count: a rule phrased as "at least three of four" would accept a delivery
     * with no name at all.
     *
     * The institution is deliberately NOT part of this verdict. It is not a required field —
     * it arrives already carrying the package's delivery point — so treating it as one would
     * block a step the exam says is complete.
     *
     * Written as the positive condition on purpose: a field that was never filled and a
     * field holding only spaces are both simply not a value, so an untouched step can
     * never be read as finished.
     */
    val receiverDataComplete: Boolean
        get() = receiverName.isNotBlank() &&
            receiverRole.isNotBlank() &&
            receiverIdDoc.isNotBlank()
}

class DeliveryViewModel(
    private val deliveryRepository: DeliveryRepository,
    private val incidentRepository: IncidentRepository,
    private val packageRepository: PackageRepository,
    private val destinationRepository: DestinationRepository,
    private val evidenceRepository: EvidenceRepository,
    private val operatorRepository: OperatorRepository,
    private val validateTemperature: ValidateTemperatureUseCase,
    private val validateExpiration: ValidateExpirationUseCase,
    private val validateGps: ValidateGpsUseCase
) : ViewModel() {

    /** Única autoridad de las reglas de bloqueo; el resumen y el submit la consultan. */
    private val gates = DeliveryGateEvaluator(validateTemperature, validateExpiration)

    private val _uiState = MutableStateFlow(DeliveryUiState())
    val uiState: StateFlow<DeliveryUiState> = _uiState.asStateFlow()

    fun loadPackage(packageId: String, operatorId: Long) {
        viewModelScope.launch {
            try {
                val pkg = packageRepository.getPackageById(packageId)
                val dest = pkg?.let { destinationRepository.getDestinationById(it.destinationId) }
                val operator = if (operatorId > 0L) {
                    operatorRepository.getOperatorById(operatorId)
                } else {
                    null
                }
                _uiState.update {
                    it.copy(
                        packageData = pkg,
                        destination = dest,
                        operator = operator,
                        expirationStatus = pkg?.let { loaded -> validateExpiration(loaded.expirationDate) },
                        // A load belongs to exactly one package: the wizard restarts
                        // so a previous package's reading or confirmations can never
                        // leak into a different delivery.
                        wizardStep = DeliveryWizardStep.first().index,
                        temperatureInput = "",
                        labelChecks = emptySet(),
                        // A new package owns a new destination, so a fix taken for the
                        // previous one must never be judged against this geofence.
                        locationState = LocationFixState.IDLE,
                        gpsFix = null,
                        gpsDistance = null,
                        // Same reasoning as the fix above: evidence captured for the
                        // previous delivery must never be countable as this one's.
                        photoPaths = emptyMap(),
                        videoPath = null,
                        videoDurationMs = null,
                        // And a new delivery is signed for by someone else, so the previous
                        // receiver's name, role and identification go with it. The
                        // institution is seeded instead of cleared: it belongs to the
                        // delivery point, not to the person, so it arrives carrying this
                        // package's destination and stays displayed that way.
                        receiverName = "",
                        receiverRole = "",
                        receiverInstitution = dest?.name.orEmpty(),
                        receiverIdDoc = "",
                        // Same reasoning once more: a signature belongs to the receiver who
                        // drew it, so the previous one must never be read as this delivery's.
                        signaturePath = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    suspend fun loadEvidences(deliveryId: Long): List<Evidence> =
        try {
            evidenceRepository.getEvidencesByDeliveryId(deliveryId)
        } catch (e: Exception) {
            emptyList()
        }

    suspend fun loadIncidents(packageId: String): List<Incident> =
        try {
            incidentRepository.getIncidentsByPackageId(packageId).first()
        } catch (e: Exception) {
            emptyList()
        }

    fun reportGenerated(path: String) {
        _uiState.update { it.copy(reportPath = path) }
    }

    fun buildDelivery(
        pkg: MedicalPackage,
        operatorId: Long,
        registeredTemp: Double,
        gpsLat: Double,
        gpsLng: Double,
        gpsDistance: Double,
        gpsAccuracy: Float?,
        labelChecksOk: Boolean,
        receiverName: String,
        receiverRole: String,
        receiverInstitution: String?,
        receiverIdDoc: String,
        signaturePath: String
    ): Delivery = Delivery(
        packageId = pkg.id,
        operatorId = operatorId,
        deliveredAt = System.currentTimeMillis(),
        registeredTemp = registeredTemp,
        tempMinAllowed = pkg.tempMin,
        tempMaxAllowed = pkg.tempMax,
        expirationStatus = validateExpiration(pkg.expirationDate),
        labelChecksOk = labelChecksOk,
        gpsLat = gpsLat,
        gpsLng = gpsLng,
        gpsDistance = gpsDistance,
        // Lo que el sistema reportó con el fix, no un valor inventado. Si el dispositivo
        // no lo dio, se guarda null y el acta lo dice así.
        gpsAccuracy = gpsAccuracy,
        // Derivado del radio real del destino cargado; nunca un valor fijo.
        gpsValid = _uiState.value.destination?.allowedRadius
            ?.let { allowed -> isInsideAllowedRadius(gpsDistance, allowed.toDouble()) } ?: false,
        receiverName = receiverName,
        receiverRole = receiverRole,
        receiverInstitution = receiverInstitution,
        receiverIdDoc = receiverIdDoc,
        signaturePath = signaturePath
    )

    fun distanceToDestination(gpsLat: Double, gpsLng: Double): Double {
        val destination = _uiState.value.destination ?: return Double.MAX_VALUE
        return validateGps.distanceMeters(
            gpsLat, gpsLng, destination.latitude, destination.longitude
        )
    }

    /** Comprueba en vivo si una temperatura cae dentro del rango del paquete cargado. */
    fun isTemperatureInRange(temp: Double): Boolean {
        val pkg = _uiState.value.packageData ?: return false
        return validateTemperature(temp, pkg.tempMin, pkg.tempMax)
    }

    fun expirationStatusOfLoadedPackage(): ExpirationStatus? {
        val pkg = _uiState.value.packageData ?: return null
        return validateExpiration(pkg.expirationDate)
    }

    // -----------------------------------------------------------------------
    // Wizard navigation
    // -----------------------------------------------------------------------

    /**
     * Whether the current step holds everything it requires, so the operator may
     * leave it.
     *
     * The rule lives here rather than on the button, because a disabled button is
     * only feedback: every path into [nextStep] has to be refused anyway. It is
     * written as the positive condition on purpose - a guard phrased as "block when
     * the reading sits outside the range" lets an empty field through, which is
     * precisely the hole this closes. Malformed input counts as no input.
     *
     * The first step carries the expiration rule, so a package that is already expired
     * dies where the operator can still turn around. Checking it only at the end would be
     * equally final and far worse to walk: seven steps of readings, photographs and a
     * signature, all to be told the record was never writable. The exam is explicit that an
     * expired package cannot continue, so "continue" is refused at the door.
     *
     * The same step also carries the delivery rule, and for the same reason: a package the
     * operator already handed over must not be walked a second time. The screen disables the
     * action and the scanner refuses the code, but neither is the authority - this is the one
     * gate every entry path ends up passing through, so the guard lives here, written as the
     * positive condition (the package is still pending) rather than as a list of the states
     * that happen to be forbidden today.
     *
     * The last step has nothing to advance to, so its branch answers the only question
     * left standing there: whether the delivery may be written.
     */
    fun canAdvanceFromCurrentStep(): Boolean = gates.canAdvanceFrom(_uiState.value)

    /**
     * Advances one step, and is a no-op on the last step so callers stay branch-free.
     *
     * Refuses to move while the current step is unfinished: the gate is enforced
     * here and not only on the button, so no caller can skip a step of the protocol.
     */
    fun nextStep() {
        if (!canAdvanceFromCurrentStep()) return
        _uiState.update { state ->
            val next = DeliveryWizardStep.after(state.step)
            if (next == null) state else state.copy(wizardStep = next.index)
        }
    }

    /** Goes back one step, and is a no-op on the first step. */
    fun previousStep() {
        _uiState.update { state ->
            val previous = DeliveryWizardStep.before(state.step)
            if (previous == null) state else state.copy(wizardStep = previous.index)
        }
    }

    // -----------------------------------------------------------------------
    // Wizard inputs
    // -----------------------------------------------------------------------

    /** Stores the operator's raw temperature input, untouched. */
    fun setTemperatureInput(value: String) {
        _uiState.update { it.copy(temperatureInput = value) }
    }

    /**
     * Applies the `−` / `+` steppers, which move in 0.5 °C increments exactly as
     * the artboard's own script does. The field is rewritten with one decimal so
     * the displayed value always matches the step the button just took.
     */
    fun adjustTemperature(delta: Double) {
        _uiState.update { state ->
            val base = state.registeredTemp ?: 0.0
            val next = Math.round((base + delta) * 10.0) / 10.0
            state.copy(temperatureInput = String.format(Locale.US, "%.1f", next))
        }
    }

    /** Confirms or clears one of the five label checks of step 3. */
    fun toggleLabelCheck(check: LabelCheck) {
        _uiState.update { state ->
            val updated = if (check in state.labelChecks) {
                state.labelChecks - check
            } else {
                state.labelChecks + check
            }
            state.copy(labelChecks = updated)
        }
    }

    /** Clears all five confirmations, behind the "Reinspeccionar" action of step 3. */
    fun clearLabelChecks() {
        _uiState.update { it.copy(labelChecks = emptySet()) }
    }

    // -----------------------------------------------------------------------
    // Wizard inputs, step 4 (location)
    // -----------------------------------------------------------------------

    /** Announces that the platform is being asked for a fix, so the screen can wait. */
    fun beginLocationSearch() {
        _uiState.update {
            it.copy(
                locationState = LocationFixState.SEARCHING,
                gpsFix = null,
                gpsDistance = null
            )
        }
    }

    /**
     * Accepts a fix and resolves its distance to the destination right here.
     *
     * The screen never computes the distance: keeping the one geofence rule behind
     * [ValidateGpsUseCase] is what stops the UI from disagreeing with the validation
     * that runs again on submit.
     */
    fun reportLocationFix(fix: GeoFix) {
        val destination = _uiState.value.destination
        val distance = destination?.let {
            validateGps.distanceMeters(
                fix.latitude, fix.longitude, it.latitude, it.longitude
            )
        }
        _uiState.update {
            it.copy(
                locationState = LocationFixState.FIXED,
                gpsFix = fix,
                gpsDistance = distance
            )
        }
    }

    /** The platform returned nothing: permission gone, radio off, or no fix in time. */
    fun reportLocationUnavailable() {
        _uiState.update {
            it.copy(
                locationState = LocationFixState.UNAVAILABLE,
                gpsFix = null,
                gpsDistance = null
            )
        }
    }

    // -----------------------------------------------------------------------
    // Wizard inputs, step 5 (evidence)
    // -----------------------------------------------------------------------

    /** Records the photograph captured for [slot], replacing whatever that slot held. */
    fun setPhoto(slot: EvidenceSlot, path: String) {
        _uiState.update { it.copy(photoPaths = it.photoPaths + (slot to path)) }
    }

    /**
     * Empties [slot], behind the delete action of a captured photograph.
     *
     * Only the reference is dropped: the file stays on disk. Nothing has been persisted
     * yet at this point of the protocol, so there is no row to delete, and deleting the
     * bytes would also destroy the only copy if the same slot is captured again later.
     */
    fun removePhoto(slot: EvidenceSlot) {
        _uiState.update { it.copy(photoPaths = it.photoPaths - slot) }
    }

    /**
     * Records the custody video together with the duration the recorder measured.
     *
     * The recorder is the only component that knows the real length, so it hands both
     * values over at once rather than letting the screen invent a duration.
     */
    fun setVideo(path: String, durationMs: Long) {
        _uiState.update { it.copy(videoPath = path, videoDurationMs = durationMs) }
    }

    /**
     * Empties the video, behind the delete and re-record actions.
     *
     * The duration goes with the path on purpose: a length left behind would outlive
     * the recording it described and be read as the next one's.
     */
    fun clearVideo() {
        _uiState.update { it.copy(videoPath = null, videoDurationMs = null) }
    }

    // -----------------------------------------------------------------------
    // Wizard inputs, step 6 (receiver)
    //
    // One setter per field rather than a single "update the receiver" call: each
    // keystroke then changes exactly the value the operator is editing, so the
    // other fields cannot be rewritten by a caller that only meant to touch one
    // of them.
    //
    // There is no setter for the institution. It is not typed in: it is the
    // package's own delivery point, filled in when the package loads and shown
    // as a fixed value, so the only correct way to change it is to load another
    // package. Leaving a setter here would let a caller amend the one field the
    // step is built to present as unamendable.
    // -----------------------------------------------------------------------

    /** Records the receiver's full name. */
    fun setReceiverName(value: String) {
        _uiState.update { it.copy(receiverName = value) }
    }

    /** Records the receiver's role or specialty. */
    fun setReceiverRole(value: String) {
        _uiState.update { it.copy(receiverRole = value) }
    }

    /** Records the receiver's official identification document number. */
    fun setReceiverIdDoc(value: String) {
        _uiState.update { it.copy(receiverIdDoc = value) }
    }

    // -----------------------------------------------------------------------
    // Wizard inputs, step 7 (signature)
    // -----------------------------------------------------------------------

    /**
     * Records the signature the operator just saved to disk.
     *
     * The path is stored, never the drawing: the file is the signature, and everything that
     * reads it later — the delivery summary, the PDF, the stored record — has to be reading
     * the same bytes the operator saw confirmed.
     */
    fun setSignature(path: String) {
        _uiState.update { it.copy(signaturePath = path) }
    }

    /**
     * Drops the signature so step 7 can be signed again.
     *
     * Only the state is cleared; the file itself is the caller's to remove, because the
     * ViewModel does not know whether the delivery was already written with it.
     */
    fun clearSignature() {
        _uiState.update { it.copy(signaturePath = null) }
    }

    // -----------------------------------------------------------------------
    // Wizard inputs, step 8 (summary)
    // -----------------------------------------------------------------------

    /**
     * The verdict of every rule the step 8 summary reports on, in the order the operator
     * walked them.
     *
     * Each verdict is the one the owning step already computes - the same getters and the
     * same use cases the step gates read - so the summary can never claim a delivery is
     * ready while a step of the protocol still refuses to advance. It is a function here
     * rather than a property on the state because two of the rules need the use cases this
     * ViewModel holds, and the state has no access to them.
     *
     * A package that has not loaded yields an empty list: there is no delivery to summarise,
     * and an empty list reads as "nothing proven" rather than as "everything is fine".
     */
    fun summaryChecks(): List<SummaryCheck> = gates.summaryChecks(_uiState.value)

    /** The rules still to satisfy, in listing order. Empty means the delivery is ready. */
    fun pendingSummaryChecks(): List<SummaryCheck> = summaryChecks().filter { !it.ok }

    /**
     * Whether the delivery may be written.
     *
     * Derived from the very list the operator is reading, so the submit action and the
     * checklist above it can never disagree. Written as the positive condition on purpose:
     * an unloaded package produces no checks at all, which is not "nothing missing".
     */
    fun canSubmit(): Boolean = gates.canSubmit(_uiState.value)

    /**
     * Takes the operator straight to the step that owns a failed rule.
     *
     * This is what "Resolver" does on the summary, and it is deliberately unconditional:
     * the operator is going back to a step whose gate already refused them, which is
     * exactly the place they need to be.
     */
    fun goToStep(step: DeliveryWizardStep) {
        _uiState.update { it.copy(wizardStep = step.index) }
    }

    /**
     * Persists the completed delivery together with every piece of evidence it carries.
     *
     * The photographs arrive as a slot map instead of one path per argument, so the type
     * written to the table is derived from the slot the operator actually filled rather
     * than being named a second time at the call site. A label photograph can therefore
     * not be filed as a package photograph by mistake.
     *
     * @param photoSlots the captured photographs, keyed by the slot holding them.
     * @param videoPath the custody recording, when the package asked for one.
     * @param videoDurationMs the length the recorder measured for [videoPath].
     */
    fun submitDelivery(
        delivery: Delivery,
        photoSlots: Map<EvidenceSlot, String> = emptyMap(),
        videoPath: String? = null,
        videoDurationMs: Long? = null
    ) {
        _uiState.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            try {
                val now = System.currentTimeMillis()

                // Walked in slot order so the stored rows follow the order the operator
                // captured them in, which is the order the report reads them back.
                val evidences = buildList {
                    EvidenceSlot.entries.forEach { slot ->
                        val path = photoSlots[slot]?.takeIf { it.isNotBlank() }
                        if (path != null) {
                            add(
                                Evidence(
                                    deliveryId = delivery.id,
                                    type = slot.evidenceType(),
                                    filePath = path,
                                    durationMs = null,
                                    createdAt = now
                                )
                            )
                        }
                    }

                    videoPath?.takeIf { it.isNotBlank() }?.let { path ->
                        add(
                            Evidence(
                                deliveryId = delivery.id,
                                type = EvidenceType.VIDEO,
                                filePath = path,
                                // Measured by the recorder when it closed the file, so the row
                                // reports the length that was actually stored, not the one the
                                // operator aimed for.
                                durationMs = videoDurationMs,
                                createdAt = now
                            )
                        )
                    }
                }

                // Regla 8: la entrega completa se escribe como una sola unidad. Si falla
                // cualquier insert, Room revierte también los demás y el paquete no queda
                // marcado como entregado a medias.
                val deliveryId = deliveryRepository.completeDelivery(
                    delivery = delivery,
                    evidences = evidences,
                    deliveredPackageId = delivery.packageId
                )
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        submitted = true,
                        lastDeliveryId = deliveryId
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isSubmitting = false, error = e.message) }
            }
        }
    }

    /**
     * Writes the delivery the operator just confirmed on the summary.
     *
     * The wizard collects its values across seven steps and holds them all in this state, so
     * assembling the [Delivery] belongs here rather than in the screen: the summary renders a
     * verdict, it does not get to hand the domain a half-filled record.
     *
     * Refused unless [canSubmit] still holds, even though the button that calls this is already
     * disabled on that same verdict. The button is feedback; this is the gate. Every value the
     * delivery needs is read back from the state it was captured in, and a missing one stops
     * the write instead of being coerced into a default - a delivery with a fabricated
     * coordinate or a zero reading would be worse than no delivery at all.
     */
    fun submitConfirmedDelivery() {
        val state = _uiState.value
        val pkg = state.packageData ?: return
        val reading = state.registeredTemp ?: return
        val fix = state.gpsFix ?: return
        val distance = state.gpsDistance ?: return
        val signature = state.signaturePath?.takeIf { it.isNotBlank() } ?: return
        if (state.isSubmitting || state.submitted) return
        if (!canSubmit()) return

        submitDelivery(
            delivery = buildDelivery(
                pkg = pkg,
                // The operator the wizard loaded, which is the one the session authenticated.
                operatorId = state.operator?.id ?: 0L,
                registeredTemp = reading,
                gpsLat = fix.latitude,
                gpsLng = fix.longitude,
                gpsDistance = distance,
                gpsAccuracy = fix.accuracyMeters,
                labelChecksOk = state.labelChecksOk,
                receiverName = state.receiverName,
                receiverRole = state.receiverRole,
                receiverInstitution = state.receiverInstitution,
                receiverIdDoc = state.receiverIdDoc,
                signaturePath = signature
            ),
            // The whole point of holding the photographs as a slot map: the slot the operator
            // filled decides the evidence type, so this hand-off cannot mislabel a capture.
            photoSlots = state.photoPaths,
            videoPath = state.videoPath,
            videoDurationMs = state.videoDurationMs
        )
    }

    fun registerIncident(
        packageId: String,
        operatorId: Long,
        reason: IncidentReason,
        detail: String?
    ) {
        viewModelScope.launch {
            try {
                incidentRepository.insertIncident(
                    Incident(
                        packageId = packageId,
                        operatorId = operatorId,
                        reason = reason,
                        detail = detail,
                        occurredAt = System.currentTimeMillis()
                    )
                )
                _uiState.update { it.copy(incidentRegistered = true, error = null) }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun resetState() {
        _uiState.value = DeliveryUiState()
    }
}

/**
 * The evidence type each capture slot is filed under.
 *
 * Kept as a mapping instead of written out at the insert site so the two can never drift:
 * a new slot without a type stops the build rather than quietly filing a photograph under
 * the wrong heading.
 */
private fun EvidenceSlot.evidenceType(): EvidenceType = when (this) {
    EvidenceSlot.PACKAGE -> EvidenceType.PHOTO_PACKAGE
    EvidenceSlot.LABEL -> EvidenceType.PHOTO_LABEL
    EvidenceSlot.EXTRA -> EvidenceType.PHOTO_EXTRA
}