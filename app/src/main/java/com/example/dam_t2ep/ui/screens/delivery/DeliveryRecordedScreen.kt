package com.example.dam_t2ep.ui.screens.delivery

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dam_t2ep.App
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ViewModelFactory
import com.example.dam_t2ep.domain.model.Delivery
import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.ui.components.CryoScreenHeader
import com.example.dam_t2ep.ui.components.CryoStatusKind
import com.example.dam_t2ep.ui.components.ErrorBanner
import com.example.dam_t2ep.ui.components.StatusCapsule
import com.example.dam_t2ep.ui.screens.dashboard.categoryIcon
import com.example.dam_t2ep.ui.screens.dashboard.categoryLabel
import com.example.dam_t2ep.ui.screens.dashboard.formatTemperature
import com.example.dam_t2ep.ui.screens.dashboard.temperatureRange
import com.example.dam_t2ep.ui.theme.M3OnSurfaceVariant
import com.example.dam_t2ep.ui.theme.M3Primary
import com.example.dam_t2ep.ui.theme.M3Surface
import com.example.dam_t2ep.ui.theme.M3SurfaceContainer
import com.example.dam_t2ep.ui.theme.StatusNormalContainer
import com.example.dam_t2ep.ui.theme.StatusNormalContent
import com.example.dam_t2ep.ui.viewmodel.DeliveryRecordedViewModel
import com.example.dam_t2ep.util.FileOpener
import com.example.dam_t2ep.util.PdfReportGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Receipt for the delivery that was just stored, and the entry point to its acta.
 *
 * The screen is the last state of the protocol, so it has no back arrow into the wizard: both
 * the header glyph and the system gesture leave for the route start. Everything it shows is
 * read back from the database by id - never from the wizard's in-memory copy - because the one
 * thing this screen has to prove is that the record exists. That is rule 8 made visible.
 *
 * @param deliveryId the row written by step 8. It is the only input: the delivery, its package,
 *   that package's destination, the operator, the evidence and the incidents are all resolved
 *   from it.
 * @param onExitToDashboard leaves for the route start. Offered twice, because an operator who
 *   has finished a delivery has nothing left to do on this screen.
 */
@Composable
fun DeliveryRecordedScreen(
    deliveryId: Long,
    onExitToDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as App
    val factory = ViewModelFactory {
        DeliveryRecordedViewModel(
            deliveryId = deliveryId,
            deliveryRepository = app.container.deliveryRepository,
            packageRepository = app.container.packageRepository,
            destinationRepository = app.container.destinationRepository,
            operatorRepository = app.container.operatorRepository,
            evidenceRepository = app.container.evidenceRepository,
            incidentRepository = app.container.incidentRepository
        )
    }
    val viewModel: DeliveryRecordedViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()

    BackHandler(onBack = onExitToDashboard)

    val delivery = uiState.delivery
    val pkg = uiState.pkg

    // Artifact generation needs a Context, so it lives in the screen while the state of the
    // result lives in the ViewModel: the ViewModel never grows a Context and the screen never
    // grows a business rule.
    val onGenerateReport = {
        if (delivery != null && pkg != null) {
            scope.launch {
                try {
                    val file = PdfReportGenerator.generateDeliveryReport(
                        context = context,
                        delivery = delivery,
                        pkg = pkg,
                        destination = uiState.destination,
                        operator = uiState.operator,
                        evidences = uiState.evidences,
                        incidents = uiState.incidents
                    )
                    viewModel.reportGenerated(file.absolutePath)
                    FileOpener.openPdf(context, file)
                } catch (e: Exception) {
                    viewModel.reportFailed("No se pudo generar el acta: ${e.message}")
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(M3Surface)
    ) {
        CryoScreenHeader(
            title = "Entrega registrada",
            onLeadingClick = onExitToDashboard
        )

        when {
            uiState.isLoading -> RecordedLoading(modifier = Modifier.weight(1f))

            delivery == null || pkg == null -> RecordedUnavailable(
                message = uiState.error,
                modifier = Modifier.weight(1f)
            )

            else -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SuccessHero()
                    CustodySummaryCard(
                        pkg = pkg,
                        delivery = delivery,
                        destination = uiState.destination
                    )
                    ReportCard(
                        reportPath = uiState.reportPath,
                        reportError = uiState.reportError
                    )
                }

                CryoWizardBottomBar(
                    secondaryLabel = "Volver al Dashboard",
                    secondaryIconRes = R.drawable.ic_domain_verification,
                    onSecondaryClick = onExitToDashboard,
                    primaryLabel = "Generar Acta PDF",
                    onPrimaryClick = onGenerateReport,
                    primaryIconRes = R.drawable.ic_picture_as_pdf
                )
            }
        }
    }
}

/** The one good outcome of the protocol, stated before any of its details. */
@Composable
private fun SuccessHero() {
    CryoWizardCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(StatusNormalContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_check_circle),
                    contentDescription = null,
                    tint = StatusNormalContent,
                    modifier = Modifier.size(36.dp)
                )
            }
            Text(
                text = "¡Entrega registrada!",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = "La entrega quedó guardada en este dispositivo y se conserva sin conexión.",
                style = MaterialTheme.typography.bodyMedium,
                color = M3OnSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * The stored record, field by field.
 *
 * Every line is read from the delivery or its package; nothing here is recomputed from the
 * wizard's inputs, so a value that failed to persist shows up as missing instead of being
 * papered over by state that never reached the database.
 */
@Composable
private fun CustodySummaryCard(
    pkg: MedicalPackage,
    delivery: Delivery,
    destination: Destination?
) {
    // Read from the stored bounds, not from the package: the record keeps the range it was
    // accepted against, so the verdict below cannot drift if the package is re-tuned later.
    val inRange = delivery.registeredTemp >= delivery.tempMinAllowed &&
        delivery.registeredTemp <= delivery.tempMaxAllowed

    CryoWizardCard {
        CryoWizardCardHeader(
            iconRes = R.drawable.ic_receipt_long,
            title = "Resumen de Custodia Final",
            subtitle = "Registro #${delivery.id}"
        )

        RecordRow(
            iconRes = R.drawable.ic_inventory_2,
            label = "Bulto / Seguimiento",
            value = pkg.tracking,
            details = listOf(categoryLabel(pkg.category))
        )

        RecordRow(
            iconRes = categoryIcon(pkg.category),
            label = "Producto y trazabilidad",
            value = pkg.productName,
            details = listOf(
                "Lote: ${pkg.lot}",
                "Caducidad: ${formatWizardDate(pkg.expirationDate)}"
            )
        )

        RecordRow(
            iconRes = R.drawable.ic_schedule,
            label = "Marca temporal",
            value = formatRecordedTimestamp(delivery.deliveredAt),
            details = listOf("Hora del dispositivo")
        )

        RecordRow(
            iconRes = R.drawable.ic_badge,
            label = "Receptor clínico",
            value = delivery.receiverName,
            details = buildList {
                delivery.receiverRole.takeIf { it.isNotBlank() }?.let { add(it) }
                add("Identificación: ${delivery.receiverIdDoc}")
            }
        )

        RecordRow(
            iconRes = R.drawable.ic_thermostat,
            label = "Cadena de frío",
            value = "${formatTemperature(delivery.registeredTemp)} °C",
            details = listOf("Rango permitido: ${temperatureRange(pkg)}"),
            trailing = {
                StatusCapsule(
                    label = if (inRange) "Conforme" else "Fuera de rango",
                    kind = if (inRange) CryoStatusKind.NORMAL else CryoStatusKind.ALERT
                )
            }
        )

        RecordRow(
            iconRes = R.drawable.ic_location_on,
            label = "Geocerca GPS",
            value = if (delivery.gpsValid) "Verificada" else "Fuera de la geocerca",
            details = buildList {
                destination?.let { add("Destino: ${it.name}") }
                add("Distancia: ${formatDistance(delivery.gpsDistance)}")
                destination?.let { add("Radio permitido: ${it.allowedRadius} m") }
            }
        )
    }
}

/** The acta, plus whatever the last attempt at it produced. */
@Composable
private fun ReportCard(reportPath: String?, reportError: String?) {
    CryoWizardCard {
        CryoWizardCardHeader(
            iconRes = R.drawable.ic_picture_as_pdf,
            title = "Acta de entrega",
            subtitle = "Documento PDF de la entrega"
        )
        Text(
            text = "El acta reúne el seguimiento, la temperatura registrada, el receptor, " +
                "la ubicación, las evidencias y la firma de esta entrega.",
            style = MaterialTheme.typography.bodyMedium,
            color = M3OnSurfaceVariant
        )
        if (reportPath != null) {
            Text(
                text = "Acta generada: ${reportPath.substringAfterLast('/')}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = StatusNormalContent
            )
        }
        if (reportError != null) {
            ErrorBanner(message = reportError)
        }
    }
}

/** One line of the record: glyph, label, value, and the details that qualify it. */
@Composable
private fun RecordRow(
    iconRes: Int,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    details: List<String> = emptyList(),
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CryoIconTile(
            iconRes = iconRes,
            tint = M3Primary,
            container = M3SurfaceContainer,
            size = 36.dp,
            iconSize = 20.dp
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = M3OnSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            details.forEach {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = M3OnSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
private fun RecordedLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = M3Primary)
    }
}

/**
 * The record could not be read.
 *
 * A dead end on purpose: there is nothing to retry, because the operator is looking at a
 * delivery that is not in the database. The message says what happened and where to go.
 */
@Composable
private fun RecordedUnavailable(message: String?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ErrorBanner(message = message ?: "No se pudo leer la entrega registrada.")
        Text(
            text = "Vuelva al inicio de ruta para consultar las entregas guardadas.",
            style = MaterialTheme.typography.bodyMedium,
            color = M3OnSurfaceVariant
        )
    }
}

/**
 * `24/10/2024 · 14:32:08`.
 *
 * The wizard stops at the minute because it labels a protocol step; the receipt of a custody
 * transfer is timed to the second, so this screen formats its own.
 */
private fun formatRecordedTimestamp(epochMillis: Long): String =
    SimpleDateFormat("dd/MM/yyyy · HH:mm:ss", Locale.getDefault()).format(Date(epochMillis))

/** Metres below a kilometre, kilometres above it, so a geofence breach reads at a glance. */
private fun formatDistance(meters: Double): String =
    if (meters < 1000.0) {
        "${meters.roundToInt()} m"
    } else {
        String.format(Locale.getDefault(), "%.2f km", meters / 1000.0)
    }
