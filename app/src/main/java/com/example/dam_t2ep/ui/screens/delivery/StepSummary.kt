package com.example.dam_t2ep.ui.screens.delivery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.domain.model.ExpirationStatus
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.ui.screens.dashboard.formatTemperature
import com.example.dam_t2ep.ui.screens.dashboard.temperatureRange
import com.example.dam_t2ep.ui.theme.M3ErrorContainer
import com.example.dam_t2ep.ui.theme.M3OnErrorContainer
import com.example.dam_t2ep.ui.theme.M3OnSurfaceVariant
import com.example.dam_t2ep.ui.theme.M3Secondary
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerLow
import com.example.dam_t2ep.ui.theme.StatusNormalContent
import com.example.dam_t2ep.ui.theme.StatusNormalSoft
import com.example.dam_t2ep.ui.viewmodel.DeliveryWizardStep
import com.example.dam_t2ep.ui.viewmodel.EvidenceSlot
import com.example.dam_t2ep.ui.viewmodel.LabelCheck
import com.example.dam_t2ep.ui.viewmodel.SummaryCheck
import com.example.dam_t2ep.ui.viewmodel.SummaryCheckId
import com.example.dam_t2ep.util.GeoFix
import com.example.dam_t2ep.util.rememberIsOnline
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Step 8: the delivery summary, and the last look the operator gets before the record is
 * written.
 *
 * The screen is a report, not a form: every value on it is read back from what the previous
 * seven steps actually captured, and nothing here can be edited. What it adds to the flow is
 * the two things a submit button alone could never say - WHICH rules are satisfied right now
 * and WHERE to go for the ones that are not. That is why each failed line carries an action
 * instead of only a red mark: an operator stopped by the protocol is told what is missing and
 * handed the way back to it, rather than simply refused.
 *
 * Note what the summary does NOT do: it does not re-check the delivery. The verdict on every
 * line arrives in [checks] already computed by the step that owns the rule, so this screen
 * cannot disagree with the gate the operator already walked through. Its own job is to render
 * that verdict and to say "Confirmar entrega" only when all of them hold.
 *
 * Three things the artboards advertise are deliberately not reproduced, because the app does
 * none of them and a summary is the worst place to start lying:
 *  1. No cryptographic seal. The artboard's "SHA-256" line, its "SECURE HASH" badge and its
 *     "21 CFR Part 11" marks are absent; the signature line reports the clock time the file
 *     was written instead, which is a fact the device actually has.
 *  2. No calibrated sensor and no differential GPS. "Sensor calibrado BLE" and
 *     "GPS diferencial/GLONASS" are dropped; the accuracy shown is the real one the platform
 *     reported for the fix, and it is omitted entirely when the platform reported none.
 *  3. No satellite session. The operator's position is the single fix taken in step 4, and
 *     the map is the same one step 4 draws, with the destination's real radius as its circle.
 *
 * @param checks the verdict of every protocol rule, already decided by [SummaryCheck]'s owner.
 *   An empty list means no package is loaded, which renders as "nothing proven" rather than as
 *   a complete delivery.
 * @param filledSlots the photo slots that actually hold a capture, so the evidence line counts
 *   what was taken instead of what was asked for.
 * @param onResolve takes the operator to [DeliveryWizardStep] that owns a failed rule.
 * @param onSubmit writes the delivery. Gated here by whether every check holds, and again in
 *   the ViewModel, because a disabled button is only feedback.
 */
@Composable
fun SummaryStep(
    pkg: MedicalPackage,
    destination: Destination?,
    checks: List<SummaryCheck>,
    registeredTemp: Double?,
    expirationStatus: ExpirationStatus?,
    labelChecksDone: Int,
    gpsFix: GeoFix?,
    gpsDistance: Double?,
    filledSlots: Set<EvidenceSlot>,
    hasVideo: Boolean,
    receiverName: String,
    receiverRole: String,
    receiverIdDoc: String,
    signaturePath: String?,
    errorMessage: String?,
    onResolve: (DeliveryWizardStep) -> Unit,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onSubmit: () -> Unit
) {
    val pending = checks.filter { !it.ok }
    val ready = checks.isNotEmpty() && pending.isEmpty()

    DeliveryStepScaffold(
        step = DeliveryWizardStep.SUMMARY,
        onBack = onBack,
        chips = summaryChips(
            pkg = pkg,
            destination = destination,
            receiverName = receiverName,
            ready = ready
        ),
        bar = {
            CryoWizardBottomBar(
                secondaryLabel = "Ayuda",
                secondaryIconRes = R.drawable.ic_help_outline,
                onSecondaryClick = onHelp,
                primaryLabel = "Confirmar entrega",
                onPrimaryClick = onSubmit,
                primaryEnabled = ready
            )
        }
    ) {
        ProtocolStateCard(ready = ready, pendingCount = pending.size)

        // Only ever set by a failed write: the ViewModel clears it when a submit starts and the
        // step is unreachable while the package is still loading.
        if (errorMessage != null) {
            SubmitFailureBanner(message = errorMessage)
        }

        if (pending.isNotEmpty()) {
            PendingChecksCard(pending = pending, onResolve = onResolve)
        }

        // Rendered in the order the operator walked them, which is the order the enum
        // declares, so the summary reads as the protocol instead of as a checklist.
        checks.forEach { check ->
            CheckCard(
                check = check,
                pkg = pkg,
                registeredTemp = registeredTemp,
                expirationStatus = expirationStatus,
                labelChecksDone = labelChecksDone,
                destination = destination,
                gpsFix = gpsFix,
                gpsDistance = gpsDistance,
                filledSlots = filledSlots,
                hasVideo = hasVideo,
                receiverName = receiverName,
                receiverRole = receiverRole,
                receiverIdDoc = receiverIdDoc,
                signaturePath = signaturePath,
                onResolve = onResolve
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Reference chips
// ---------------------------------------------------------------------------

/**
 * Tracking, destination with the receiver, and the live verdict on the whole protocol.
 *
 * The third pill reports the state the summary itself computed, the way steps 5, 6 and 7
 * report theirs; a static "Auditoría GxP" label would claim a certification this app has no
 * way to grant.
 */
@Composable
private fun summaryChips(
    pkg: MedicalPackage,
    destination: Destination?,
    receiverName: String,
    ready: Boolean
): List<CryoChipSpec> {
    val scheme = MaterialTheme.colorScheme
    val chips = mutableListOf(
        CryoChipSpec(
            text = pkg.tracking,
            iconRes = R.drawable.ic_inventory_2,
            container = scheme.surfaceContainerHigh,
            content = scheme.onSurface,
            iconTint = scheme.onSurfaceVariant,
            monospace = true
        )
    )
    if (destination != null) {
        chips += CryoChipSpec(
            // The artboard prints delivery point and receiver together, which is what the
            // transfer of custody is really between.
            text = if (receiverName.isBlank()) {
                destination.name
            } else {
                "${destination.name} · $receiverName"
            },
            iconRes = R.drawable.ic_local_hospital,
            container = scheme.surfaceContainerHigh,
            content = scheme.onSurface,
            iconTint = M3Secondary
        )
    }
    chips += if (ready) {
        CryoChipSpec(
            text = "Protocolo completo",
            iconRes = R.drawable.ic_verified,
            container = StatusNormalSoft,
            content = StatusNormalContent,
            iconTint = StatusNormalContent
        )
    } else {
        CryoChipSpec(
            text = "Bloqueado para entrega",
            iconRes = R.drawable.ic_lock,
            container = scheme.errorContainer,
            content = scheme.error,
            iconTint = scheme.error,
            bold = true
        )
    }
    return chips
}

// ---------------------------------------------------------------------------
// Overall verdict and pending requirements
// ---------------------------------------------------------------------------

/** The headline: how much of the protocol is satisfied, and what it means. */
@Composable
private fun ProtocolStateCard(ready: Boolean, pendingCount: Int) {
    val scheme = MaterialTheme.colorScheme
    CryoWizardCard {
        CryoWizardCardHeader(
            iconRes = R.drawable.ic_person,
            title = if (ready) "Completado 100%" else pendingHeadline(pendingCount),
            subtitle = "${DeliveryWizardStep.COUNT} de ${DeliveryWizardStep.COUNT} pasos",
            iconTint = if (ready) StatusNormalContent else M3OnErrorContainer,
            iconContainer = if (ready) StatusNormalSoft else M3ErrorContainer
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(
                    id = if (ready) R.drawable.ic_check_circle else R.drawable.ic_error
                ),
                contentDescription = null,
                tint = if (ready) StatusNormalContent else scheme.error,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (ready) {
                    "Todas las validaciones completas"
                } else {
                    "Validaciones pendientes"
                },
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (ready) StatusNormalContent else scheme.error
            )
        }

        Text(
            text = if (ready) {
                "El protocolo de custodia quedó completo. La entrega está lista para " +
                    "registrarse."
            } else {
                "El protocolo de custodia todavía tiene requisitos sin cumplir. La entrega " +
                    "no puede registrarse hasta resolverlos."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = M3OnSurfaceVariant
        )
    }
}

/**
 * What the operator sees when the write itself failed.
 *
 * The checklist above it is green, so this banner has to say that the protocol is fine and the
 * problem was elsewhere; otherwise a storage failure reads as a failed delivery. The action is
 * simply to try again, which is what the primary button already does.
 */
@Composable
private fun SubmitFailureBanner(message: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(M3ErrorContainer)
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_error),
            contentDescription = null,
            tint = scheme.error,
            modifier = Modifier.size(20.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "No se pudo registrar la entrega",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = scheme.error
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = M3OnErrorContainer
            )
            Text(
                text = "El protocolo sigue completo. Vuelva a intentar el registro.",
                style = MaterialTheme.typography.labelSmall,
                color = M3OnErrorContainer
            )
        }
    }
}

/**
 * The requirements still to satisfy, each one a direct route back to its step.
 *
 * The list is built from the same verdicts as the checklist below it, so the two can never
 * disagree about what is missing.
 */
@Composable
private fun PendingChecksCard(
    pending: List<SummaryCheck>,
    onResolve: (DeliveryWizardStep) -> Unit
) {
    CryoWizardCard {
        CryoWizardCardHeader(
            iconRes = R.drawable.ic_error,
            title = "Pendientes por resolver",
            subtitle = if (pending.size == 1) {
                "1 requisito por completar"
            } else {
                "${pending.size} requisitos por completar"
            },
            iconTint = MaterialTheme.colorScheme.error,
            iconContainer = M3ErrorContainer
        )

        pending.forEach { check ->
            PendingRow(check = check, onResolve = onResolve)
        }
    }
}

@Composable
private fun PendingRow(check: SummaryCheck, onResolve: (DeliveryWizardStep) -> Unit) {
    val target = check.id.target
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(M3SurfaceContainerLow)
            .clickable { onResolve(target) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(scheme.error)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = check.id.pendingLabel(),
                style = MaterialTheme.typography.labelLarge,
                color = scheme.onSurface
            )
            // Built from the step itself, so the route named here is always the step that
            // owns the rule and never a hand-written step number that could drift.
            Text(
                text = "Paso ${target.index}: ${target.title()}",
                style = MaterialTheme.typography.labelSmall,
                color = M3OnSurfaceVariant
            )
        }
        Text(
            text = "Resolver",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = scheme.error
        )
        Icon(
            painter = painterResource(id = R.drawable.ic_arrow_forward),
            contentDescription = null,
            tint = scheme.error,
            modifier = Modifier.size(16.dp)
        )
    }
}

// ---------------------------------------------------------------------------
// One rule per card
// ---------------------------------------------------------------------------

/**
 * A single rule of the protocol: what was checked, what the delivery holds for it, and the
 * verdict the owning step reached.
 *
 * The card also carries the two pieces of evidence that are worth more than a sentence - the
 * geofence map and the list of captures - because "dentro de la geocerca" and "2 fotografías"
 * are claims a reviewer is entitled to see rather than be told.
 */
@Composable
private fun CheckCard(
    check: SummaryCheck,
    pkg: MedicalPackage,
    registeredTemp: Double?,
    expirationStatus: ExpirationStatus?,
    labelChecksDone: Int,
    destination: Destination?,
    gpsFix: GeoFix?,
    gpsDistance: Double?,
    filledSlots: Set<EvidenceSlot>,
    hasVideo: Boolean,
    receiverName: String,
    receiverRole: String,
    receiverIdDoc: String,
    signaturePath: String?,
    onResolve: (DeliveryWizardStep) -> Unit
) {
    val copy = check.id.describe(
        ok = check.ok,
        pkg = pkg,
        registeredTemp = registeredTemp,
        expirationStatus = expirationStatus,
        labelChecksDone = labelChecksDone,
        gpsDistance = gpsDistance,
        filledSlots = filledSlots,
        hasVideo = hasVideo,
        receiverName = receiverName,
        receiverRole = receiverRole,
        receiverIdDoc = receiverIdDoc,
        signaturePath = signaturePath
    )
    val scheme = MaterialTheme.colorScheme

    CryoWizardCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CryoIconTile(
                iconRes = copy.iconRes,
                tint = if (check.ok) M3Secondary else scheme.error,
                container = if (check.ok) scheme.surfaceContainer else M3ErrorContainer
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = copy.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                Text(
                    text = copy.value,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (check.ok) scheme.onSurface else scheme.error
                )
                if (copy.detail != null) {
                    Text(
                        text = copy.detail,
                        style = MaterialTheme.typography.labelSmall,
                        color = M3OnSurfaceVariant
                    )
                }
            }
            if (check.ok) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_check_circle),
                    contentDescription = "Cumplido",
                    tint = StatusNormalContent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (check.id == SummaryCheckId.LOCATION && destination != null) {
            GeofenceEvidence(destination = destination, fix = gpsFix, distance = gpsDistance)
        }

        if (check.id == SummaryCheckId.EVIDENCE && (filledSlots.isNotEmpty() || hasVideo)) {
            CapturedEvidenceChips(filledSlots = filledSlots, hasVideo = hasVideo)
        }

        // Only a failed rule gets an action. A completed line offering "Corregir" would
        // invite the operator to undo work the protocol already accepted.
        if (!check.ok) {
            ResolveAction(target = check.id.target, onResolve = onResolve)
        }
    }
}

/** The route back to the step that can satisfy a failed rule. */
@Composable
private fun ResolveAction(
    target: DeliveryWizardStep,
    onResolve: (DeliveryWizardStep) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(M3ErrorContainer)
            .clickable { onResolve(target) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_cancel),
            contentDescription = null,
            tint = scheme.error,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = "Corregir",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = scheme.error,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "Paso ${target.index}",
            style = MaterialTheme.typography.labelSmall,
            color = scheme.error
        )
        Icon(
            painter = painterResource(id = R.drawable.ic_arrow_forward),
            contentDescription = null,
            tint = scheme.error,
            modifier = Modifier.size(18.dp)
        )
    }
}

// ---------------------------------------------------------------------------
// Evidence worth showing
// ---------------------------------------------------------------------------

/**
 * The delivery point, the operator's single fix and the radius that judged them.
 *
 * The map is the same pane step 4 draws - online it is a real map with the destination's
 * actual `allowedRadius` as its circle, offline it says so - so the operator is not shown a
 * second, prettier picture of the same rule. The accuracy line is only printed when the
 * platform reported one for the fix.
 */
@Composable
private fun GeofenceEvidence(
    destination: Destination,
    fix: GeoFix?,
    distance: Double?
) {
    DestinationMapPane(
        destination = destination,
        fix = fix,
        isOnline = rememberIsOnline(),
        height = 180.dp
    )

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = "Geocerca de ${destination.allowedRadius} m · ${destination.name}",
            style = MaterialTheme.typography.labelSmall,
            color = M3OnSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (fix != null) {
            val accuracy = fix.accuracyMeters
            Text(
                text = buildString {
                    append("Lat: ")
                    append(formatCoordinate(fix.latitude))
                    append(", Lon: ")
                    append(formatCoordinate(fix.longitude))
                    if (accuracy != null) {
                        append(" · Precisión: ±")
                        append(formatMeters(accuracy.toDouble()))
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = M3OnSurfaceVariant
            )
        }
        if (distance != null) {
            Text(
                text = geofenceVerdict(distance = distance, radius = destination.allowedRadius),
                style = MaterialTheme.typography.labelSmall,
                color = M3OnSurfaceVariant
            )
        }
    }
}

/** One pill per capture the delivery actually holds, named the way step 5 named it. */
@Composable
private fun CapturedEvidenceChips(filledSlots: Set<EvidenceSlot>, hasVideo: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        EvidenceSlot.entries
            .filter { slot -> slot in filledSlots }
            .forEach { slot ->
                CapturedEvidenceChip(label = slot.summaryLabel())
            }
        if (hasVideo) {
            CapturedEvidenceChip(label = "Video de custodia")
        }
    }
}

@Composable
private fun CapturedEvidenceChip(label: String) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(StatusNormalSoft)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_verified),
            contentDescription = null,
            tint = StatusNormalContent,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = StatusNormalContent,
            maxLines = 1
        )
    }
}

// ---------------------------------------------------------------------------
// Rule copy
// ---------------------------------------------------------------------------

/** What one rule is called, what the delivery holds for it, and how it reads. */
private data class CheckCopy(
    val title: String,
    val value: String,
    val detail: String?,
    val iconRes: Int
)

/**
 * Builds the copy of one rule from the real values the wizard collected.
 *
 * Every value here is read back from the step that captured it - the reading the operator
 * typed, the lot the package carries, the distance the device measured - so no line of the
 * summary is a number nobody entered. A value that is genuinely absent says so instead of
 * showing a zero: "Sin lectura registrada" is a fact, "0 °C" would be a lie.
 */
private fun SummaryCheckId.describe(
    ok: Boolean,
    pkg: MedicalPackage,
    registeredTemp: Double?,
    expirationStatus: ExpirationStatus?,
    labelChecksDone: Int,
    gpsDistance: Double?,
    filledSlots: Set<EvidenceSlot>,
    hasVideo: Boolean,
    receiverName: String,
    receiverRole: String,
    receiverIdDoc: String,
    signaturePath: String?
): CheckCopy = when (this) {
    SummaryCheckId.TEMPERATURE -> CheckCopy(
        title = "Temperatura en Tránsito",
        value = if (registeredTemp == null) {
            "Sin lectura registrada"
        } else {
            // The word comes from the verdict the ViewModel reached, never from a second
            // range comparison here: two comparisons are two answers waiting to disagree.
            "${formatTemperature(registeredTemp)} °C · " +
                if (ok) "Dentro de rango" else "Fuera de rango"
        },
        detail = "Rango permitido: ${temperatureRange(pkg)}",
        iconRes = R.drawable.ic_thermostat
    )

    SummaryCheckId.EXPIRATION -> CheckCopy(
        title = "Control de Caducidad",
        value = "${expirationStatusLabel(expirationStatus)} · ${formatWizardDate(pkg.expirationDate)}",
        detail = "Lote ${pkg.lot}",
        iconRes = R.drawable.ic_event_available
    )

    SummaryCheckId.LABEL -> CheckCopy(
        title = "Etiqueta e Integridad",
        value = "$labelChecksDone de ${LabelCheck.entries.size} verificaciones",
        detail = if (labelChecksDone >= LabelCheck.entries.size) {
            "Las cinco confirmaciones del etiquetado quedaron registradas"
        } else {
            "Faltan ${LabelCheck.entries.size - labelChecksDone} confirmaciones"
        },
        iconRes = R.drawable.ic_qr_code_scanner
    )

    SummaryCheckId.LOCATION -> CheckCopy(
        title = "Geolocalización GPS",
        value = when {
            gpsDistance == null -> "Sin lectura de ubicación"
            else -> "Ubicación medida · ${formatMeters(gpsDistance)}"
        },
        detail = null,
        iconRes = R.drawable.ic_location_on
    )

    SummaryCheckId.EVIDENCE -> CheckCopy(
        title = "Registro Fotográfico",
        value = evidenceValue(pkg = pkg, filledSlots = filledSlots, hasVideo = hasVideo),
        detail = if (filledSlots.isEmpty()) null else "Capturas adjuntas a la entrega",
        iconRes = R.drawable.ic_photo_camera
    )

    SummaryCheckId.RECEIVER -> CheckCopy(
        title = "Receptor Designado",
        value = if (receiverName.isBlank()) "Sin receptor registrado" else receiverName,
        detail = receiverDetail(receiverRole = receiverRole, receiverIdDoc = receiverIdDoc),
        iconRes = R.drawable.ic_badge
    )

    SummaryCheckId.SIGNATURE -> CheckCopy(
        title = "Firma Manuscrita",
        value = if (signaturePath.isNullOrBlank()) {
            "Sin firma"
        } else {
            "Firma registrada"
        },
        detail = signatureDetail(signaturePath),
        iconRes = R.drawable.ic_draw
    )
}

/**
 * What was captured, counted against what this package asks for.
 *
 * A container that requires neither photographs nor video reports that, because "no
 * evidence" on such a delivery is compliance and not a gap.
 */
private fun evidenceValue(
    pkg: MedicalPackage,
    filledSlots: Set<EvidenceSlot>,
    hasVideo: Boolean
): String {
    if (!pkg.requiresPhoto && !pkg.requiresVideo) {
        return "No requerida para este paquete"
    }
    val photoCount = filledSlots.size
    val photos = if (pkg.requiresPhoto) {
        val required = EvidenceSlot.entries.count { it.mandatory }
        "$photoCount de $required fotografías"
    } else {
        "$photoCount " + if (photoCount == 1) "fotografía (opcional)" else "fotografías (opcionales)"
    }
    if (!pkg.requiresVideo) return photos
    return photos + if (hasVideo) " · video registrado" else " · falta video"
}

/** `Jefa de Farmacia · Identificación: MP-8492019`, or what is missing from it. */
private fun receiverDetail(receiverRole: String, receiverIdDoc: String): String? {
    val role = receiverRole.trim().takeIf { it.isNotEmpty() }
    val doc = receiverIdDoc.trim().takeIf { it.isNotEmpty() }
    return when {
        role != null && doc != null -> "$role · Identificación: $doc"
        role != null -> role
        doc != null -> "Identificación: $doc"
        else -> null
    }
}

/**
 * When the signature was written, from the file's own timestamp.
 *
 * The time comes off the file rather than from a value kept alongside it, so what the summary
 * reports is the moment the bytes that will be stored reached the disk.
 */
private fun signatureDetail(signaturePath: String?): String? {
    val path = signaturePath?.takeIf { it.isNotBlank() } ?: return null
    val writtenAt = File(path).lastModified()
    if (writtenAt <= 0L) return "Firmada por el receptor en este dispositivo"
    val clock = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(writtenAt))
    return "Registrada a las $clock"
}

/** The requirement sentence of a rule that is not satisfied, as the summary lists it. */
private fun SummaryCheckId.pendingLabel(): String = when (this) {
    SummaryCheckId.TEMPERATURE -> "La temperatura registrada debe estar dentro del rango del paquete"
    SummaryCheckId.EXPIRATION -> "El paquete está caducado y no puede entregarse"
    SummaryCheckId.LABEL -> "Faltan confirmaciones de la verificación de etiqueta"
    SummaryCheckId.LOCATION -> "La entrega debe estar dentro de la geocerca del destino"
    SummaryCheckId.EVIDENCE -> "Falta evidencia obligatoria"
    SummaryCheckId.RECEIVER -> "Faltan datos obligatorios del receptor"
    SummaryCheckId.SIGNATURE -> "La firma es obligatoria"
}

private fun expirationStatusLabel(status: ExpirationStatus?): String = when (status) {
    ExpirationStatus.NORMAL -> "Normal"
    ExpirationStatus.PROXIMO_A_CADUCAR -> "Próximo a caducar"
    ExpirationStatus.CADUCADO -> "Caducado"
    null -> "Sin verificar"
}

/**
 * The name step 5 gives each capture slot.
 *
 * Repeated here rather than shared because step 5 keeps its labels private; if the two ever
 * drift, the summary is the one that lies, so this is deliberately the one place to check.
 */
private fun EvidenceSlot.summaryLabel(): String = when (this) {
    EvidenceSlot.PACKAGE -> "Foto del paquete"
    EvidenceSlot.LABEL -> "Foto de etiqueta"
    EvidenceSlot.EXTRA -> "Foto adicional"
}

/** `Incompleto · 2 pendientes`, singular when there is only one. */
private fun pendingHeadline(pendingCount: Int): String =
    if (pendingCount == 1) "Incompleto · 1 pendiente" else "Incompleto · $pendingCount pendientes"

/** The sentence that says whether the measured distance clears the destination's radius. */
private fun geofenceVerdict(distance: Double, radius: Int): String =
    if (distance <= radius.toDouble()) {
        "Dentro de la geocerca permitida (${formatMeters(distance)} de $radius m máx.)"
    } else {
        "Fuera de la geocerca permitida (${formatMeters(distance)} de $radius m máx.)"
    }

/** `42 m` — the same one-metre precision the rest of the flow reports distances with. */
private fun formatMeters(value: Double): String = "${value.roundToInt()} m"

/** `19.254707` — six decimals, which is under a tenth of a metre at this latitude. */
private fun formatCoordinate(value: Double): String =
    String.format(Locale.getDefault(), "%.6f", value)
