package com.example.dam_t2ep.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dam_t2ep.domain.model.Delivery
import com.example.dam_t2ep.domain.model.ExpirationStatus
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.domain.model.PackageCategory
import com.example.dam_t2ep.domain.model.PackageStatus
import com.example.dam_t2ep.domain.repository.DeliveryRepository
import com.example.dam_t2ep.domain.repository.PackageRepository
import com.example.dam_t2ep.domain.usecase.ValidateExpirationUseCase
import com.example.dam_t2ep.domain.usecase.ValidateTemperatureUseCase
import com.example.dam_t2ep.ui.screens.PackageFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Route inventory state.
 *
 * The three filter dimensions are independent and compose: [filter] is the state
 * ("Todos", "Pendientes", "Entregadas"), [selectedCategory] is the product category and
 * [controlledOnly] is the package's own controlled flag, which is neither. Keeping them
 * apart is what makes "vacunas entregadas" a reachable combination instead of a chip that
 * silently clears the others.
 *
 * @param deliveries stored deliveries keyed by package id, so a card can tell it was
 *   already handed over without querying per row.
 */
data class PackageUiState(
    val packages: List<MedicalPackage> = emptyList(),
    val filteredPackages: List<MedicalPackage> = emptyList(),
    val expirationStatuses: Map<String, ExpirationStatus> = emptyMap(),
    val deliveries: Map<String, Delivery> = emptyMap(),
    val selectedCategory: PackageCategory? = null,
    val searchQuery: String = "",
    val filter: PackageFilter = PackageFilter.ALL,
    val controlledOnly: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null
)

class PackageViewModel(
    private val packageRepository: PackageRepository,
    private val deliveryRepository: DeliveryRepository,
    private val validateTemperature: ValidateTemperatureUseCase,
    private val validateExpiration: ValidateExpirationUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(PackageUiState())
    val uiState: StateFlow<PackageUiState> = _uiState.asStateFlow()

    init {
        loadPackages()
    }

    private fun loadPackages() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                combine(
                    packageRepository.getAllPackages(),
                    deliveryRepository.getAllDeliveries()
                ) { packages, deliveries -> packages to deliveries }
                    .collect { (packages, deliveries) ->
                        val statuses = packages.associate { pkg ->
                            pkg.id to validateExpiration(pkg.expirationDate)
                        }
                        val deliveredByPackage = deliveries.associateBy { it.packageId }
                        _uiState.update { current ->
                            // The filters are applied against the state that already carries
                            // this emission's packages and expiry statuses, so a list filtered
                            // by "por caducar" can never be computed from stale data.
                            val next = current.copy(
                                packages = packages,
                                expirationStatuses = statuses,
                                deliveries = deliveredByPackage,
                                isLoading = false
                            )
                            next.copy(filteredPackages = applyFilters(packages, next))
                        }
                    }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    /**
     * Sets the state dimension: "Todos", "Pendientes" or "Entregadas".
     *
     * Filtering stays in memory over the already-loaded list. The brief requires filtering
     * without re-querying the database, and `applyFilters` is the single place that decides
     * what survives, so every dimension change funnels through it.
     */
    fun setStatusFilter(filter: PackageFilter) {
        _uiState.update { it.copy(filter = filter) }
        applyCurrentFilters()
    }

    /** Sets the category dimension, or null for every category ("Todas"). */
    fun setCategoryFilter(category: PackageCategory?) {
        _uiState.update { it.copy(selectedCategory = category) }
        applyCurrentFilters()
    }

    /** Toggles the controlled flag, which is orthogonal to both the state and the category. */
    fun setControlledOnly(controlledOnly: Boolean) {
        _uiState.update { it.copy(controlledOnly = controlledOnly) }
        applyCurrentFilters()
    }

    /** Clears every dimension at once; the empty-state action points here. */
    fun clearFilters() {
        _uiState.update {
            it.copy(
                filter = PackageFilter.ALL,
                selectedCategory = null,
                controlledOnly = false
            )
        }
        applyCurrentFilters()
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        applyCurrentFilters()
    }

    fun updateFilter(filter: PackageFilter) {
        _uiState.update { it.copy(filter = filter) }
        applyCurrentFilters()
    }

    private fun applyCurrentFilters() {
        val filtered = applyFilters(_uiState.value.packages, _uiState.value)
        _uiState.update { it.copy(filteredPackages = filtered) }
    }

    /**
     * Every dimension, in one pass: category, the controlled flag, the state and the
     * search text. Dimensions compose rather than replace each other, which is the whole
     * point of keeping them as separate fields instead of one mutually exclusive chip.
     */
    private fun applyFilters(
        packages: List<MedicalPackage>,
        state: PackageUiState
    ): List<MedicalPackage> {
        return packages
            .filter { pkg ->
                state.selectedCategory == null || pkg.category == state.selectedCategory
            }
            .filter { pkg ->
                !state.controlledOnly || pkg.isControlled
            }
            .filter { pkg ->
                when (state.filter) {
                    PackageFilter.PENDING -> pkg.status == PackageStatus.PENDIENTE
                    PackageFilter.DELIVERED -> pkg.status == PackageStatus.ENTREGADO
                    PackageFilter.EXPIRING_SOON ->
                        state.expirationStatuses[pkg.id] == ExpirationStatus.PROXIMO_A_CADUCAR
                    PackageFilter.EXPIRED ->
                        state.expirationStatuses[pkg.id] == ExpirationStatus.CADUCADO
                    PackageFilter.ALL -> true
                }
            }
            .filter { pkg ->
                state.searchQuery.isBlank() ||
                    pkg.productName.contains(state.searchQuery, ignoreCase = true) ||
                    pkg.tracking.contains(state.searchQuery, ignoreCase = true)
            }
    }

    fun getExpirationStatus(packageId: String): ExpirationStatus? {
        val pkg = _uiState.value.packages.find { it.id == packageId } ?: return null
        return validateExpiration(pkg.expirationDate)
    }

    fun isTemperatureValid(registeredTemp: Double, packageId: String): Boolean {
        val pkg = _uiState.value.packages.find { it.id == packageId } ?: return false
        return validateTemperature(registeredTemp, pkg.tempMin, pkg.tempMax)
    }

    fun refreshPackages() {
        loadPackages()
    }

    /** Clears the surfaced load error once the operator dismisses its dialog. */
    fun clearError() {
        _uiState.update { it.copy(error = null) }
    }

    companion object {
        fun getCategories(): List<PackageCategory> = PackageCategory.entries.toList()
        fun getStatuses(): List<PackageStatus> = PackageStatus.entries.toList()
    }
}
