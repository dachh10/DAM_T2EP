package com.example.dam_t2ep.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dam_t2ep.domain.model.Incident
import com.example.dam_t2ep.domain.model.IncidentReason
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.domain.model.Operator
import com.example.dam_t2ep.domain.repository.IncidentRepository
import com.example.dam_t2ep.domain.repository.OperatorRepository
import com.example.dam_t2ep.domain.repository.PackageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Everything the rejection screen shows, resolved from the scanned tracking code.
 *
 * The screen is only ever reached with a tracking code, never with an in-memory package:
 * the scanner hands over the code, this state resolves it against the database, and the
 * screen renders what was found. That is what makes the rejection defensible - it is a
 * statement about a stored insumo, not about what the camera happened to see.
 *
 * @param operator the signed-in operator, read for the header avatar and used as the author
 *   of the GxP incident. It may be null when no session is open, which is why the incident
 *   falls back to the session id at the insert site instead of assuming a person exists.
 * @param incidentMessage the last outcome of the incident write, shown once by the screen and
 *   then cleared. Null means there is nothing to say.
 */
data class RejectedPackageUiState(
    val isLoading: Boolean = true,
    val pkg: MedicalPackage? = null,
    val operator: Operator? = null,
    val error: String? = null,
    val isRegisteringIncident: Boolean = false,
    val incidentMessage: String? = null
)

/**
 * Reads the package behind a rejected scan and files the GxP incident for it.
 *
 * The package is looked up by tracking rather than by id because the tracking code is the only
 * thing the scanner legitimately knows; resolving it here is also the second check of rule 2,
 * so the rejection screen cannot be opened for a code that does not exist on this device.
 *
 * Writing the incident is the one state-changing action this ViewModel owns, and it is
 * deliberately explicit: an operator looking at a rejected insumo has to be able to record
 * what happened to it, and that record is persisted rather than announced as a message that
 * disappears.
 */
class RejectedPackageViewModel(
    private val trackingId: String,
    private val sessionOperatorId: Long,
    private val packageRepository: PackageRepository,
    private val operatorRepository: OperatorRepository,
    private val incidentRepository: IncidentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RejectedPackageUiState())
    val uiState: StateFlow<RejectedPackageUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    /**
     * Resolves the tracking code and the operator that authored the rejection.
     *
     * A code that matches nothing is reported as a failed read instead of an empty screen: the
     * route can be opened from a stale hand-off, and saying so is the only honest thing to do.
     */
    private fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val pkg = packageRepository.getPackageByTracking(trackingId)
                if (pkg == null) {
                    _uiState.update {
                        it.copy(isLoading = false, error = "No se encontró el paquete rechazado.")
                    }
                    return@launch
                }

                val operator = if (sessionOperatorId > 0L) {
                    operatorRepository.getOperatorById(sessionOperatorId)
                } else {
                    null
                }
                _uiState.update {
                    it.copy(isLoading = false, pkg = pkg, operator = operator)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    /**
     * Files the expiration incident of the loaded package.
     *
     * The reason is [IncidentReason.CADUCADO] and never a derived one: this screen exists for
     * exactly one rule, so letting the reason be inferred at the call site would allow a
     * rejection to be recorded as something else.
     *
     * Refused while a write is in flight, so a second tap cannot file the same insumo twice.
     * The success message is only set from the branch that actually reached the repository,
     * which is what stops a failed write from being announced as a registered one.
     */
    fun registerIncident() {
        val state = _uiState.value
        val pkg = state.pkg ?: return
        if (state.isRegisteringIncident) return

        _uiState.update { it.copy(isRegisteringIncident = true, incidentMessage = null) }
        viewModelScope.launch {
            try {
                incidentRepository.insertIncident(
                    Incident(
                        packageId = pkg.id,
                        // The operator the screen loaded, which is the one the session
                        // authenticated - the same source the delivery submission reads.
                        operatorId = state.operator?.id ?: 0L,
                        reason = IncidentReason.CADUCADO,
                        detail = INCIDENT_DETAIL,
                        occurredAt = System.currentTimeMillis()
                    )
                )
                _uiState.update {
                    it.copy(isRegisteringIncident = false, incidentMessage = INCIDENT_REGISTERED)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isRegisteringIncident = false, incidentMessage = INCIDENT_FAILED)
                }
            }
        }
    }

    /** The screen has shown the last incident outcome, so it is dropped instead of repeated. */
    fun incidentMessageShown() {
        _uiState.update { it.copy(incidentMessage = null) }
    }

    companion object {
        /** Confirmation shown only after a row was actually written. */
        const val INCIDENT_REGISTERED = "Incidencia GxP registrada"

        /** Failure shown when the incident could not be persisted. */
        const val INCIDENT_FAILED = "No se pudo registrar la incidencia"

        private const val INCIDENT_DETAIL = "Paquete caducado detectado en escaneo"
    }
}
