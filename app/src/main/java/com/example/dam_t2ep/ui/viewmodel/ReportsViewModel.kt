package com.example.dam_t2ep.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dam_t2ep.domain.model.Delivery
import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.domain.model.Operator
import com.example.dam_t2ep.domain.repository.DeliveryRepository
import com.example.dam_t2ep.domain.repository.DestinationRepository
import com.example.dam_t2ep.domain.repository.EvidenceRepository
import com.example.dam_t2ep.domain.repository.IncidentRepository
import com.example.dam_t2ep.domain.repository.OperatorRepository
import com.example.dam_t2ep.domain.repository.PackageRepository
import com.example.dam_t2ep.ui.screens.reports.ReportType
import com.example.dam_t2ep.ui.screens.reports.reportDayLabel
import com.example.dam_t2ep.ui.screens.reports.reportMonthLabel
import com.example.dam_t2ep.util.DeliveryActa
import com.example.dam_t2ep.util.DeliveryReportRow
import com.example.dam_t2ep.util.PdfReportGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/**
 * A package that has at least one stored delivery, offered by the traceable selector.
 *
 * @param packageId the package identifier, which is what the scope is filtered by.
 * @param tracking the tracking code, the identifier the operator recognises.
 * @param productName the product, printed next to the code because two lots of the same product
 *   share a name and only the code tells them apart.
 */
data class TraceableOption(
    val packageId: String,
    val tracking: String,
    val productName: String
) {
    /** The selector's own text, in the shape the artboard shows it. */
    val label: String get() = "$tracking ($productName)"
}

/**
 * The window a period criterion covers, plus how it reads on screen.
 *
 * @param start inclusive lower bound in epoch millis.
 * @param end inclusive upper bound in epoch millis.
 * @param label the period as the operator reads it.
 */
private data class ReportPeriod(val start: Long, val end: Long, val label: String)

/**
 * State of the reports screen.
 *
 * @param type the consolidation criterion currently selected.
 * @param scopeLabel the resolved period or criterion, printed above the list.
 * @param traceables the delivered packages the selector can offer, sorted by tracking.
 * @param selectedPackageId the chosen element, or null when nothing is traceable yet.
 * @param rows the deliveries the scope covers, newest first.
 * @param isLoading whether the first read is still in flight.
 * @param isGenerating whether the PDF is being written right now.
 * @param generatedFile the last document written. While it is set the screen keeps its confirmation
 *   modal up, and every way out of that modal clears it, so the document is actioned exactly once.
 * @param message a confirmation or explanation for the operator.
 * @param error a failure worth interrupting for.
 */
data class ReportsUiState(
    val type: ReportType = ReportType.DAY,
    val scopeLabel: String = "",
    val traceables: List<TraceableOption> = emptyList(),
    val selectedPackageId: String? = null,
    val rows: List<DeliveryReportRow> = emptyList(),
    val isLoading: Boolean = true,
    val isGenerating: Boolean = false,
    val generatedFile: File? = null,
    val message: String? = null,
    val error: String? = null
) {
    /**
     * Whether a document may be produced for the current scope.
     *
     * A report of nothing would be a page that claims a scope it does not contain, so the answer
     * lives here rather than on the button: the screen reads it to disable the action, and
     * [ReportsViewModel.generate] refuses anyway, because a disabled button is a courtesy and not
     * an authority.
     */
    val canGenerate: Boolean get() = rows.isNotEmpty() && !isGenerating

    /** What the selector reads when it has nothing to offer. */
    val hasTraceables: Boolean get() = traceables.isNotEmpty()
}

/**
 * Scopes the stored deliveries to one consolidation criterion and writes the report for it.
 *
 * Everything is read once and filtered in memory. Switching criterion therefore costs nothing and
 * never re-queries the database, which is the same reason the dashboard filters the way it does:
 * the six criteria are six views of one dataset, not six different questions for Room.
 *
 * @param operatorId the signed-in operator, printed on the document as its author.
 */
class ReportsViewModel(
    private val deliveryRepository: DeliveryRepository,
    private val packageRepository: PackageRepository,
    private val destinationRepository: DestinationRepository,
    private val operatorRepository: OperatorRepository,
    private val evidenceRepository: EvidenceRepository,
    private val incidentRepository: IncidentRepository,
    private val operatorId: Long?
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportsUiState())
    val uiState: StateFlow<ReportsUiState> = _uiState.asStateFlow()

    // The three lookups the scope needs, held between emissions so a criterion switch only has to
    // re-read the state instead of the database.
    private var deliveries: List<Delivery> = emptyList()
    private var packagesById: Map<String, MedicalPackage> = emptyMap()
    private var destinationsById: Map<String, Destination> = emptyMap()
    private var operator: Operator? = null

    init {
        viewModelScope.launch {
            // Destinations and the operator are plain reads with no stream behind them, so they are
            // awaited before the first scope is computed. Collecting first would paint rows whose
            // destination had not arrived yet and then correct them a frame later.
            destinationsById = runCatching {
                destinationRepository.getAllDestinations().associateBy { it.id }
            }.getOrDefault(emptyMap())

            operator = operatorId?.let { id ->
                runCatching { operatorRepository.getOperatorById(id) }.getOrNull()
            }

            combine(
                deliveryRepository.getAllDeliveries(),
                packageRepository.getAllPackages()
            ) { deliveryList, packageList -> deliveryList to packageList }
                .collect { (deliveryList, packageList) ->
                    deliveries = deliveryList
                    packagesById = packageList.associateBy { it.id }
                    applyScope()
                }
        }
    }

    /** Switches criterion. The previous message described the previous scope, so it is dropped. */
    fun selectType(type: ReportType) {
        _uiState.update { it.copy(type = type, message = null, error = null) }
        applyScope()
    }

    /** Chooses the element the criterion names. Ignored by the four period criteria. */
    fun selectTraceable(packageId: String) {
        _uiState.update { it.copy(selectedPackageId = packageId, message = null, error = null) }
        applyScope()
    }

    /** Re-reads the scope. The data itself arrives on its own, so this only recomputes the window. */
    fun refresh() {
        _uiState.update { it.copy(message = null, error = null) }
        applyScope()
    }

    /** Puts the screen back to its opening state; the empty state's action points here. */
    fun resetScope() {
        _uiState.update {
            it.copy(
                type = ReportType.DAY,
                selectedPackageId = null,
                message = null,
                error = null
            )
        }
        applyScope()
    }

    /**
     * Dismisses the failure dialog.
     *
     * The scope is left exactly as it was: the report failed to be written, not to be scoped, so
     * the button stays available and the operator can try again without losing the criterion.
     */
    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }

    /**
     * Writes the document for the current scope.
     *
     * The PDF is rasterised off the main thread: a scope of many rows is real work, and the
     * framework's document writer is synchronous.
     */
    fun generate(context: Context) {
        val state = _uiState.value
        if (!state.canGenerate) return

        _uiState.update { it.copy(isGenerating = true, message = null, error = null) }

        viewModelScope.launch {
            val attempt = withContext(Dispatchers.IO) {
                runCatching {
                    // The rows are already the scope the operator is looking at, in the
                    // order the screen shows them. Each one is expanded back into the
                    // stored delivery so the full acta can carry the evidence and the
                    // incidents that the listing deliberately leaves out.
                    val deliveriesById = deliveries.associateBy { it.id }
                    val actas = state.rows.mapNotNull { row ->
                        val delivery = deliveriesById[row.deliveryId] ?: return@mapNotNull null
                        val pkg = packagesById[delivery.packageId] ?: return@mapNotNull null
                        DeliveryActa(
                            delivery = delivery,
                            pkg = pkg,
                            destination = destinationsById[pkg.destinationId],
                            operator = operator,
                            evidences = evidenceRepository.getEvidencesByDeliveryId(delivery.id),
                            incidents = incidentRepository.getIncidentsByPackageId(pkg.id).first()
                        )
                    }
                    PdfReportGenerator.generateDeliveriesReport(
                        context = context.applicationContext,
                        fileStem = fileStem(state),
                        scopeLabel = "${state.type.label} · ${state.scopeLabel}",
                        rows = state.rows,
                        actas = actas,
                        operator = operator
                    )
                }
            }

            _uiState.update { current ->
                attempt.fold(
                    onSuccess = { file ->
                        current.copy(
                            isGenerating = false,
                            generatedFile = file,
                            message = "Reporte generado: ${file.name}"
                        )
                    },
                    onFailure = { failure ->
                        current.copy(
                            isGenerating = false,
                            error = "No se pudo generar el reporte: " +
                                (failure.message ?: "error desconocido")
                        )
                    }
                )
            }
        }
    }

    /** Marks the written document as seen once the screen has opened it. */
    fun consumeGeneratedFile() {
        _uiState.update { it.copy(generatedFile = null) }
    }

    // ------------------------------------------------------------------ scope

    /**
     * Recomputes the window, the selected element and the rows that fall inside them.
     *
     * The selection is re-resolved on every pass because the traceable list is derived from the
     * deliveries: if the chosen package were ever removed from it, keeping the stale choice would
     * leave the screen scoped to something the operator can no longer see.
     */
    private fun applyScope() {
        val state = _uiState.value
        val traceables = buildTraceables()
        val selectedPackageId = state.selectedPackageId
            ?.takeIf { id -> traceables.any { it.packageId == id } }
            ?: traceables.firstOrNull()?.packageId

        val period = periodFor(state.type)
        val inScope = when (state.type) {
            ReportType.INDIVIDUAL -> selectedPackageId
                ?.let { id -> deliveries.filter { it.packageId == id } }
                ?: emptyList()

            ReportType.PRODUCT -> {
                val chosen = selectedPackageId?.let { packagesById[it] }
                if (chosen == null) {
                    emptyList()
                } else {
                    val productIds = packagesById.values
                        .filter { it.productName == chosen.productName }
                        .map { it.id }
                        .toSet()
                    deliveries.filter { it.packageId in productIds }
                }
            }

            ReportType.DAY, ReportType.WEEK, ReportType.MONTH, ReportType.YEAR ->
                deliveries.filter { it.deliveredAt in period.start..period.end }
        }

        _uiState.update {
            it.copy(
                scopeLabel = period.label,
                traceables = traceables,
                selectedPackageId = selectedPackageId,
                rows = inScope
                    .sortedByDescending { delivery -> delivery.deliveredAt }
                    .mapNotNull { delivery -> toRow(delivery) },
                isLoading = false
            )
        }
    }

    /** Only packages that were actually delivered: an element with no acta is not traceable. */
    private fun buildTraceables(): List<TraceableOption> {
        val deliveredIds = deliveries.map { it.packageId }.toSet()
        return packagesById.values
            .filter { it.id in deliveredIds }
            .sortedBy { it.tracking }
            .map { TraceableOption(it.id, it.tracking, it.productName) }
    }

    /**
     * The window each criterion covers, and the sentence that describes it.
     *
     * Day, week, month and year are calendar windows and not "the last 24 hours" or "the last 30
     * days": the operator reads a report date and expects the period that ends that day. Both
     * bounds are inclusive, which is why the end is the first instant of the next period minus one
     * millisecond rather than midnight, and the week starts on Monday because that is how the
     * Spanish calendar the operator lives in is read.
     */
    private fun periodFor(type: ReportType): ReportPeriod {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        fun dayStart(date: LocalDate): Long = date.atStartOfDay(zone).toInstant().toEpochMilli()
        fun dayEnd(date: LocalDate): Long = dayStart(date.plusDays(1)) - 1

        return when (type) {
            ReportType.DAY -> ReportPeriod(
                start = dayStart(today),
                end = dayEnd(today),
                label = "${reportDayLabel(today)} · Hoy (00:00 - 23:59)"
            )

            ReportType.WEEK -> {
                val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val sunday = monday.plusDays(6)
                ReportPeriod(
                    start = dayStart(monday),
                    end = dayEnd(sunday),
                    label = "Semana del ${reportDayLabel(monday)} al ${reportDayLabel(sunday)}"
                )
            }

            ReportType.MONTH -> {
                val first = today.withDayOfMonth(1)
                val last = today.with(TemporalAdjusters.lastDayOfMonth())
                ReportPeriod(
                    start = dayStart(first),
                    end = dayEnd(last),
                    label = reportMonthLabel(today)
                )
            }

            ReportType.YEAR -> {
                val first = today.with(TemporalAdjusters.firstDayOfYear())
                val last = today.with(TemporalAdjusters.lastDayOfYear())
                ReportPeriod(
                    start = dayStart(first),
                    end = dayEnd(last),
                    label = "Año ${today.year}"
                )
            }

            ReportType.INDIVIDUAL -> ReportPeriod(
                start = Long.MIN_VALUE,
                end = Long.MAX_VALUE,
                label = "Acta individual, sin filtro de fecha"
            )

            ReportType.PRODUCT -> ReportPeriod(
                start = Long.MIN_VALUE,
                end = Long.MAX_VALUE,
                label = "Todas las entregas del producto seleccionado"
            )
        }
    }

    /** Joins a stored delivery with the package and destination it points at. */
    private fun toRow(delivery: Delivery): DeliveryReportRow? {
        val pkg = packagesById[delivery.packageId] ?: return null
        return DeliveryReportRow(
            deliveryId = delivery.id,
            tracking = pkg.tracking,
            lot = pkg.lot,
            productName = pkg.productName,
            category = pkg.category,
            // Falls back to the identifier when the site is unknown: printing the raw key is honest,
            // inventing a hospital name would not be.
            destinationName = destinationsById[pkg.destinationId]?.name ?: pkg.destinationId,
            receiverName = delivery.receiverName,
            receiverRole = delivery.receiverRole,
            registeredTemp = delivery.registeredTemp,
            tempMinAllowed = delivery.tempMinAllowed,
            tempMaxAllowed = delivery.tempMaxAllowed,
            deliveredAt = delivery.deliveredAt,
            hasSignature = !delivery.signaturePath.isNullOrBlank()
        )
    }

    /**
     * Names the file after what it covers, so a directory of reports tells the operator which is
     * which without opening any of them.
     */
    private fun fileStem(state: ReportsUiState): String {
        val element = state.rows.firstOrNull()?.tracking
        return when (state.type) {
            ReportType.INDIVIDUAL -> "reporte_entrega_${element ?: "sin_elemento"}"
            ReportType.PRODUCT -> "reporte_producto_${element ?: "sin_elemento"}"
            ReportType.DAY, ReportType.WEEK, ReportType.MONTH, ReportType.YEAR ->
                "reporte_entregas_${LocalDate.now()}"
        }
    }

}
