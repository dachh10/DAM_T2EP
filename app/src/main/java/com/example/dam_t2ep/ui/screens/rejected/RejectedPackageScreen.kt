package com.example.dam_t2ep.ui.screens.rejected

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dam_t2ep.App
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ViewModelFactory
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.ui.components.CryoOperatorAvatar
import com.example.dam_t2ep.ui.components.CryoScreenHeader
import com.example.dam_t2ep.ui.components.ErrorBanner
import com.example.dam_t2ep.ui.screens.dashboard.categoryLabel
import com.example.dam_t2ep.ui.screens.dashboard.temperatureRange
import com.example.dam_t2ep.ui.theme.CryoElevation
import com.example.dam_t2ep.ui.theme.CryoSize
import com.example.dam_t2ep.ui.theme.CryoSpacing
import com.example.dam_t2ep.ui.theme.M3Error
import com.example.dam_t2ep.ui.theme.M3OnSurfaceVariant
import com.example.dam_t2ep.ui.theme.M3Primary
import com.example.dam_t2ep.ui.theme.M3Surface
import com.example.dam_t2ep.ui.viewmodel.RejectedPackageViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One day in milliseconds; the unit the "expired N days ago" line is counted in. */
private const val MILLIS_PER_DAY = 86_400_000L

/**
 * The dead end of rule 2: an insumo that expired before it could be handed over.
 *
 * The screen exists because the exam is explicit that an expired package cannot continue.
 * Before it landed, an expired scan walked into the delivery wizard and died on its first
 * step, which told the operator the package was blocked but left them inside a protocol they
 * could never finish. This route replaces that walk with the single statement the rule
 * requires - "Paquete rechazado." - and with the two things that still make sense: leave, or
 * record what happened.
 *
 * Nothing here is invented. Every value is read from the package the tracking code resolved,
 * and the incident is persisted rather than announced as a toast.
 *
 * @param trackingId the code the scanner detected. It is the only input: the package, its lot,
 *   its expiry and its permitted range are all resolved from it.
 * @param onBack returns to the scanner.
 * @param onExitToDashboard leaves for the route start, which is where a rejected insumo is
 *   taken out of the operator's hands.
 */
@Composable
fun RejectedPackageScreen(
    trackingId: String,
    onBack: () -> Unit,
    onExitToDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as App
    val factory = ViewModelFactory {
        RejectedPackageViewModel(
            trackingId = trackingId,
            sessionOperatorId = app.container.currentOperatorId ?: 0L,
            packageRepository = app.container.packageRepository,
            operatorRepository = app.container.operatorRepository,
            incidentRepository = app.container.incidentRepository
        )
    }
    val viewModel: RejectedPackageViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    BackHandler(onBack = onBack)

    // The outcome is shown once and then dropped from the state, so a recomposition - or a
    // rotation - can never replay a confirmation for a write that happened earlier.
    LaunchedEffect(uiState.incidentMessage) {
        val message = uiState.incidentMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = message, withDismissAction = true)
        viewModel.incidentMessageShown()
    }

    val pkg = uiState.pkg

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(M3Surface)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CryoScreenHeader(
                title = "Paquete Rechazado",
                onLeadingClick = onBack,
                leadingContentDescription = "Volver",
                trailing = { CryoOperatorAvatar(name = uiState.operator?.fullName.orEmpty()) }
            )

            when {
                uiState.isLoading -> RejectedLoading(modifier = Modifier.weight(1f))

                pkg == null -> RejectedUnavailable(
                    message = uiState.error,
                    modifier = Modifier.weight(1f)
                )

                else -> Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = CryoSpacing.margin, vertical = CryoSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CryoSpacing.md)
                ) {
                    RejectionHero()
                    ProductCard(pkg = pkg)
                    MetricGrid(pkg = pkg)
                    ProtocolNotice()
                    QuarantineCard()
                    RejectionActions(
                        onExitToDashboard = onExitToDashboard,
                        onReportIncident = viewModel::registerIncident
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(CryoSpacing.md)
        )
    }
}

// ---------------------------------------------------------------------------
// Hero: the reason, stated once
// ---------------------------------------------------------------------------

/**
 * The alert mark, the GxP lock badge, the headline and the rule's own sentence.
 *
 * The artboard animates the mark with a pulsing glow. Drawable animation is not used here:
 * a resting screen that keeps moving draws the eye away from the sentence that actually
 * carries the rule, so the glow is approximated with a static outer ring and left still.
 */
@Composable
private fun RejectionHero() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(CryoSpacing.gutter)
    ) {
        Box(
            modifier = Modifier
                .size(112.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.errorContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_do_not_disturb_on),
                    contentDescription = null,
                    tint = M3Error,
                    modifier = Modifier.size(52.dp)
                )
            }
        }

        CryoBadge(
            iconRes = R.drawable.ic_policy,
            text = "Bloqueo GxP Activo",
            container = MaterialTheme.colorScheme.errorContainer,
            content = M3Error
        )

        Text(
            text = "Producto caducado",
            style = MaterialTheme.typography.headlineSmall,
            color = M3Error,
            textAlign = TextAlign.Center
        )

        // The exam's literal wording, kept whole: the period after "rechazado" is part of the
        // required text, so this line is one string and never split across two composables.
        Text(
            text = "Paquete rechazado. Este producto no puede continuar con el proceso de entrega",
            style = MaterialTheme.typography.bodyLarge,
            color = M3OnSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

// ---------------------------------------------------------------------------
// Product
// ---------------------------------------------------------------------------

/** What was rejected: category, product, and how long it has been expired for. */
@Composable
private fun ProductCard(pkg: MedicalPackage) {
    // Read once per expiry date: the count is a fact about the insumo, not a live clock, and
    // a value that ticked while the operator looked at it would be no more accurate.
    val days = remember(pkg.expirationDate) {
        expiredDaysAgo(pkg.expirationDate, System.currentTimeMillis())
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = CryoElevation.card
    ) {
        Column(
            modifier = Modifier.padding(CryoSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CryoSpacing.gutter)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(CryoSpacing.xs)) {
                Text(
                    text = categoryLabel(pkg.category).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = pkg.productName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            CryoBadge(
                iconRes = R.drawable.ic_event_busy,
                text = daysLabel(days),
                container = MaterialTheme.colorScheme.errorContainer,
                content = MaterialTheme.colorScheme.onErrorContainer,
                uppercase = false
            )
        }
    }
}

/**
 * The four facts the protocol is refused against, in the artboard's 2x2 grid.
 *
 * The expiry tile prints the stored date and the range tile the package's own tolerance: the
 * artboard's invented readings ("-195.8 °C") have no field in the domain, so the tile states
 * the permitted band instead of a measurement nobody took.
 */
@Composable
private fun MetricGrid(pkg: MedicalPackage) {
    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }

    Column(verticalArrangement = Arrangement.spacedBy(CryoSpacing.gutter)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CryoSpacing.gutter)
        ) {
            MetricTile(
                iconRes = R.drawable.ic_qr_code_2,
                label = "No. Seguimiento",
                value = pkg.tracking,
                valueColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                iconRes = R.drawable.ic_inventory_2,
                label = "Lote de Producción",
                value = pkg.lot,
                valueColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(CryoSpacing.gutter)
        ) {
            MetricTile(
                iconRes = R.drawable.ic_calendar_today,
                label = "Fecha Caducidad",
                value = dateFormatter.format(Date(pkg.expirationDate)),
                valueColor = M3Error,
                modifier = Modifier.weight(1f)
            )
            MetricTile(
                iconRes = R.drawable.ic_ac_unit,
                label = "Rango Permitido",
                value = temperatureRange(pkg),
                valueColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** One cell of the facts grid: glyph, upper-case label and value. */
@Composable
private fun MetricTile(
    iconRes: Int,
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(CryoSpacing.gutter),
        verticalArrangement = Arrangement.spacedBy(CryoSpacing.xs)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = M3OnSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = M3OnSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontFamily = FontFamily.Monospace,
            color = valueColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ---------------------------------------------------------------------------
// Protocol and quarantine
// ---------------------------------------------------------------------------

/** What the rejection means for the insumo, in the protocol's own terms. */
@Composable
private fun ProtocolNotice() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(CryoSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CryoSpacing.sm)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_security),
            contentDescription = null,
            tint = M3Error,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = "Protocolo de Contención Inmediata",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onErrorContainer
        )
    }
}

/** The seal the rejection places on the insumo, and who may open it again. */
@Composable
private fun QuarantineCard() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(CryoSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CryoSpacing.gutter)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_lock),
            contentDescription = null,
            tint = M3OnSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Precinto Digital Bloqueado",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Acceso restringido por auditoría",
                style = MaterialTheme.typography.bodySmall,
                color = M3OnSurfaceVariant
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Actions
// ---------------------------------------------------------------------------

/**
 * The two ways out of a rejection: leave for the route start, or file the incident.
 *
 * Neither is a navigation into the delivery protocol, because rule 2 says there is no
 * protocol left to walk. The incident is the only action that writes anything, and it is
 * labelled as the report it is rather than as a confirmation.
 */
@Composable
private fun RejectionActions(
    onExitToDashboard: () -> Unit,
    onReportIncident: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(CryoSpacing.gutter)) {
        FullWidthAction(
            label = "Volver al Dashboard",
            iconRes = R.drawable.ic_local_shipping,
            container = MaterialTheme.colorScheme.primaryContainer,
            content = MaterialTheme.colorScheme.onPrimary,
            onClick = onExitToDashboard
        )
        FullWidthAction(
            label = "Reportar incidencia",
            iconRes = R.drawable.ic_report_problem,
            container = Color.Transparent,
            content = M3Primary,
            onClick = onReportIncident,
            outlined = true
        )
    }
}

/**
 * Full-width action row.
 *
 * Written as a row rather than as two Material buttons because the app's own controls are
 * pill-shaped rows, and mixing the two idioms would make this screen's actions the only ones
 * that behave differently under a gloved tap.
 */
@Composable
private fun FullWidthAction(
    label: String,
    iconRes: Int,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    outlined: Boolean = false
) {
    val shape = CircleShape

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (outlined) CryoSize.secondaryButton else CryoSize.primaryButton)
            .clip(shape)
            .background(container)
            .then(
                if (outlined) {
                    Modifier.border(CryoSize.hairline, MaterialTheme.colorScheme.outline, shape)
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = CryoSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(CryoSpacing.sm))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// ---------------------------------------------------------------------------
// Shared pieces
// ---------------------------------------------------------------------------

/** Pill with a leading glyph and an upper-case caption, used by the two rejection badges. */
@Composable
private fun CryoBadge(
    iconRes: Int,
    text: String,
    container: Color,
    content: Color,
    uppercase: Boolean = true
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = CryoSpacing.gutter, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = if (uppercase) text.uppercase() else text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = content,
            maxLines = 1
        )
    }
}

@Composable
private fun RejectedLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = M3Primary)
    }
}

/**
 * The tracking code matched nothing on this device.
 *
 * A dead end on purpose, worded like the confirmation screen's own dead end: there is nothing
 * to retry here, because the operator is looking at a code that resolves to no stored package.
 */
@Composable
private fun RejectedUnavailable(message: String?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(CryoSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(CryoSpacing.gutter)
    ) {
        ErrorBanner(message = message ?: "No se pudo leer el paquete rechazado.")
        Text(
            text = "Vuelva al escáner y verifique el código de seguimiento.",
            style = MaterialTheme.typography.bodyMedium,
            color = M3OnSurfaceVariant
        )
    }
}

// ---------------------------------------------------------------------------
// Formatting
// ---------------------------------------------------------------------------

/**
 * Whole days between the expiry date and now, floored at zero.
 *
 * The clamp matters: the route is also reachable for a package that has not expired yet, and
 * "Caducó hace -3 días" would be a false statement rather than a harmless rounding.
 */
private fun expiredDaysAgo(expirationDate: Long, nowMillis: Long): Long =
    ((nowMillis - expirationDate) / MILLIS_PER_DAY).coerceAtLeast(0L)

/** `Caducó hace 1 día` / `Caducó hace 24 días`. */
private fun daysLabel(days: Long): String =
    "Caducó hace $days ${if (days == 1L) "día" else "días"}"
