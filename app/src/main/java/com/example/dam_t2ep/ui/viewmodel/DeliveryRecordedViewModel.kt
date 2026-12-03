package com.example.dam_t2ep.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dam_t2ep.domain.model.Delivery
import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.domain.model.Evidence
import com.example.dam_t2ep.domain.model.Incident
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.domain.model.Operator
import com.example.dam_t2ep.domain.repository.DeliveryRepository
import com.example.dam_t2ep.domain.repository.DestinationRepository
import com.example.dam_t2ep.domain.repository.EvidenceRepository
import com.example.dam_t2ep.domain.repository.IncidentRepository
import com.example.dam_t2ep.domain.repository.OperatorRepository
import com.example.dam_t2ep.domain.repository.PackageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Everything the confirmation screen shows, read back from the stored record.
 *
 * The screen is fed from the database rather than from the wizard that just finished. The
 * wizard is gone by the time this renders, and a summary drawn from live state would prove
 * nothing about what was actually written - reading it back is what makes this screen
 * evidence that the delivery reached the database at all.
 */
data class DeliveryRecordedUiState(
    val isLoading: Boolean = true,
    val delivery: Delivery? = null,
    val pkg: MedicalPackage? = null,
    val destination: Destination? = null,
    val operator: Operator? = null,
    val evidences: List<Evidence> = emptyList(),
    val incidents: List<Incident> = emptyList(),
    val error: String? = null,
    val reportPath: String? = null,
    val reportError: String? = null
)

/**
 * Reads one stored delivery and the records it points at.
 *
 * Read-only by design: this screen is the receipt for a delivery that has already been
 * written, so it has no state to change and no way to change the record. The only action it
 * owns is the acta, and even that writes a PDF alongside the record rather than in it.
 */
class DeliveryRecordedViewModel(
    private val deliveryId: Long,
    private val deliveryRepository: DeliveryRepository,
    private val packageRepository: PackageRepository,
    private val destinationRepository: DestinationRepository,
    private val operatorRepository: OperatorRepository,
    private val evidenceRepository: EvidenceRepository,
    private val incidentRepository: IncidentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeliveryRecordedUiState())
    val uiState: StateFlow<DeliveryRecordedUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    /**
     * Resolves the delivery, then the package it names, then that package's destination.
     *
     * The destination hangs off the package and not off the delivery, so it is only looked up
     * once the package has resolved. A missing delivery is reported as a failed read instead
     * of an empty screen: if this route is ever opened with an id that is not in the database,
     * saying so is the only honest thing to do, and it is how a broken hand-off from step 8
     * would surface.
     */
    private fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val delivery = deliveryRepository.getDeliveryById(deliveryId)
                if (delivery == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = "No se encontró la entrega registrada."
                        )
                    }
                    return@launch
                }

                val pkg = packageRepository.getPackageById(delivery.packageId)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        delivery = delivery,
                        pkg = pkg,
                        destination = pkg?.destinationId?.let { id ->
                            destinationRepository.getDestinationById(id)
                        },
                        operator = operatorRepository.getOperatorById(delivery.operatorId),
                        evidences = evidenceRepository.getEvidencesByDeliveryId(delivery.id),
                        // The acta prints the incidents of the package, so they are read here
                        // rather than inside the report: the generator stays a pure function of
                        // what it is handed, and a blocked package reports the reason it was
                        // blocked for instead of an empty section.
                        incidents = pkg?.let { incidentRepository.getIncidentsByPackageId(it.id).first() }
                            ?: emptyList()
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    /** The acta was written to [path]; the screen is the one that opens it. */
    fun reportGenerated(path: String) {
        _uiState.update { it.copy(reportPath = path, reportError = null) }
    }

    fun reportFailed(message: String) {
        _uiState.update { it.copy(reportError = message) }
    }
}
