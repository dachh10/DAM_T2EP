package com.example.dam_t2ep.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dam_t2ep.domain.model.ExpirationStatus
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.domain.model.PackageStatus
import com.example.dam_t2ep.domain.repository.PackageRepository
import com.example.dam_t2ep.domain.usecase.ValidateExpirationUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScanUiState(
    val lastTracking: String? = null,
    val lastPackage: MedicalPackage? = null,
    val isSearching: Boolean = false,
    val message: String? = null,

    /**
     * True when the code that resolved is an expired insumo (exam rule 2).
     *
     * It is a verdict about the resolved package and not about [lastPackage], which only ever
     * holds a package the wizard may open. The two answer different questions - "did this
     * code expire?" and "may this code start a delivery?" - and the screen needs the first
     * one to offer the rejection route, so they are kept apart.
     */
    val lastExpired: Boolean = false
)

/**
 * Resolves a custody guide code against the packages actually stored on the device.
 *
 * There is no barcode decoding dependency in this project, so the guide code is the
 * real entry path: the operator reads it and validates it, and this view model is the
 * only thing that decides whether the code matches anything.
 */
class ScanViewModel(
    private val packageRepository: PackageRepository,
    private val validateExpiration: ValidateExpirationUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScanUiState())
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    fun lookup(rawCode: String) {
        val code = rawCode.trim()
        if (code.length < MIN_CODE_LENGTH) {
            _uiState.update {
                it.copy(message = "La guía debe tener al menos $MIN_CODE_LENGTH caracteres")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true, message = null) }
            val found = runCatching {
                packageRepository.getPackageByTracking(code)
                    ?: packageRepository.getPackageByBarcode(code)
            }.getOrNull()

            // A resolved code is not the same as a deliverable package. The wizard refuses to
            // advance a package that is no longer pending, and the route card opens its stored
            // record instead, so this lookup must not hand a delivered package over as if it
            // were new: doing so would walk the operator through eight steps of data entry that
            // could never be written.
            val deliverable = found?.takeIf { it.status == PackageStatus.PENDIENTE }

            // Rule 2 is asked of the package the code resolved, not of `deliverable`: an
            // expired insumo is still a pending one, and it is exactly the case the scanner
            // has to route to the rejection screen instead of the wizard. The verdict comes
            // from the use case rather than from a hand-rolled comparison so the scanner and
            // the wizard cannot disagree on what "expired" means.
            val expired = found?.let {
                validateExpiration(it.expirationDate) == ExpirationStatus.CADUCADO
            } ?: false

            _uiState.update {
                it.copy(
                    isSearching = false,
                    lastTracking = deliverable?.tracking ?: code,
                    lastPackage = deliverable,
                    lastExpired = expired,
                    message = when {
                        found == null -> "No se encontró ninguna guía con el código $code"
                        deliverable == null -> "La guía $code ya fue entregada"
                        else -> null
                    }
                )
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    companion object {
        const val MIN_CODE_LENGTH = 3
    }
}
