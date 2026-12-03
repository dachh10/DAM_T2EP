package com.example.dam_t2ep.ui.screens.delivery

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.domain.model.ExpirationStatus
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.ui.screens.dashboard.categoryIcon
import com.example.dam_t2ep.ui.screens.dashboard.temperatureRange
import com.example.dam_t2ep.ui.theme.M3OnPrimary
import com.example.dam_t2ep.ui.theme.M3OnSecondaryContainer
import com.example.dam_t2ep.ui.theme.M3OnSurfaceVariant
import com.example.dam_t2ep.ui.theme.M3Primary
import com.example.dam_t2ep.ui.theme.M3PrimaryContainer
import com.example.dam_t2ep.ui.theme.M3Secondary
import com.example.dam_t2ep.ui.theme.M3SecondaryContainer
import com.example.dam_t2ep.ui.theme.M3SurfaceContainer
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerHighest
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerLow
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerLowest
import com.example.dam_t2ep.ui.theme.M3Tertiary
import com.example.dam_t2ep.ui.viewmodel.DeliveryWizardStep
import com.example.dam_t2ep.ui.viewmodel.LabelCheck

/**
 * Step 3 — the five mandatory label confirmations.
 *
 * All five are required before the flow advances, so the primary action is driven
 * directly by the number of confirmations rather than by a separate validity flag.
 * Confirming each one is a tap on its own row: that is the whole interaction, which
 * keeps the five checks usable with one hand while the operator is holding a box.
 *
 * The five checks are wizard state, not persisted rows — see [LabelCheck] for why
 * the domain keeps a single flag.
 */
@Composable
fun LabelValidationStep(
    pkg: MedicalPackage,
    expirationStatus: ExpirationStatus?,
    checks: Set<LabelCheck>,
    onToggle: (LabelCheck) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val done = checks.size
    val total = LabelCheck.entries.size
    val complete = done == total

    DeliveryStepScaffold(
        step = DeliveryWizardStep.LABEL_VALIDATION,
        onBack = onBack,
        modifier = modifier,
        chips = labelChips(pkg = pkg),
        bar = {
            CryoWizardBottomBar(
                secondaryLabel = "Reinspeccionar",
                secondaryIconRes = R.drawable.ic_refresh,
                onSecondaryClick = onReset,
                primaryLabel = "Siguiente",
                onPrimaryClick = onNext,
                primaryEnabled = complete,
                secondaryWeight = 1f,
                primaryWeight = 2f
            )
        }
    ) {
        VerificationProgressCard(done = done, total = total)

        LabelCheck.entries.forEach { check ->
            LabelCheckRow(
                check = check,
                pkg = pkg,
                expirationStatus = expirationStatus,
                checked = check in checks,
                onToggle = { onToggle(check) }
            )
        }
    }
}

/** Reference pills of step 3: what is being verified, and against which window. */
@Composable
private fun labelChips(pkg: MedicalPackage): List<CryoChipSpec> {
    val scheme = MaterialTheme.colorScheme
    return listOf(
        CryoChipSpec(
            text = pkg.tracking,
            iconRes = R.drawable.ic_qr_code_scanner,
            container = scheme.surfaceContainerHigh,
            content = scheme.onSurface,
            iconTint = scheme.primary,
            monospace = true,
            bold = true
        ),
        CryoChipSpec(
            text = "Lote: ${pkg.lot}",
            iconRes = R.drawable.ic_inventory_2,
            container = scheme.surfaceContainerHigh,
            content = scheme.onSurface,
            iconTint = M3Tertiary,
            monospace = true
        ),
        CryoChipSpec(
            text = temperatureRange(pkg),
            iconRes = R.drawable.ic_device_thermostat,
            container = M3SecondaryContainer,
            content = M3OnSecondaryContainer,
            iconTint = M3OnSecondaryContainer
        )
    )
}

// ---------------------------------------------------------------------------
// Progress
// ---------------------------------------------------------------------------

@Composable
private fun VerificationProgressCard(done: Int, total: Int) {
    val complete = done == total

    CryoWizardCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CryoIconTile(
                iconRes = if (complete) {
                    R.drawable.ic_check_circle_fill
                } else {
                    R.drawable.ic_task_alt
                },
                tint = if (complete) M3OnSecondaryContainer else M3Primary,
                container = if (complete) M3SecondaryContainer else M3SurfaceContainer
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "$done de $total verificados",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (complete) {
                        "Registro completo"
                    } else {
                        "Confirmaciones obligatorias pendientes"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = M3OnSurfaceVariant
                )
            }
            StatusBadge(complete = complete)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(M3SurfaceContainerHighest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(done.toFloat() / total.toFloat())
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(M3Secondary)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_verified_user),
                contentDescription = null,
                tint = M3Tertiary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Todas las verificaciones son obligatorias y vinculantes.",
                style = MaterialTheme.typography.labelSmall,
                color = M3OnSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatusBadge(complete: Boolean) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (complete) M3SecondaryContainer else M3SurfaceContainerHighest)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (!complete) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(M3Tertiary)
            )
        }
        Text(
            text = if (complete) "Completo" else "En progreso",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (complete) M3OnSecondaryContainer else M3OnSurfaceVariant
        )
    }
}

// ---------------------------------------------------------------------------
// Confirmation rows
// ---------------------------------------------------------------------------

@Composable
private fun LabelCheckRow(
    check: LabelCheck,
    pkg: MedicalPackage,
    expirationStatus: ExpirationStatus?,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (checked) M3SurfaceContainerLowest else M3SurfaceContainerLow)
            .clickable(onClick = onToggle)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CryoIconTile(
            iconRes = checkIcon(check),
            tint = if (checked) M3Primary else M3OnSurfaceVariant,
            container = M3SurfaceContainer
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = checkTitle(check),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (checked) {
                    checkDetail(check, pkg, expirationStatus)
                } else {
                    checkPendingDetail(check)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = M3OnSurfaceVariant
            )
        }

        CheckGlyph(checked = checked)
    }
}

/** The whole row is the touch target, so the glyph only has to read as a checkbox. */
@Composable
private fun CheckGlyph(checked: Boolean) {
    Box(
        modifier = Modifier.size(48.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (checked) M3PrimaryContainer else M3SurfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_check),
                    contentDescription = null,
                    tint = M3OnPrimary,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(M3SurfaceContainerLowest)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Copy
// ---------------------------------------------------------------------------

private fun checkIcon(check: LabelCheck): Int = when (check) {
    LabelCheck.LOT -> R.drawable.ic_label
    LabelCheck.TRACKING -> R.drawable.ic_qr_code_2
    LabelCheck.EXPIRATION_DATE -> R.drawable.ic_event
    LabelCheck.LEGIBLE_LABEL -> R.drawable.ic_visibility
    LabelCheck.INTACT_PACKAGING -> R.drawable.ic_inventory_2
}

private fun checkTitle(check: LabelCheck): String = when (check) {
    LabelCheck.LOT -> "Número de lote coincide"
    LabelCheck.TRACKING -> "Número de seguimiento coincide"
    LabelCheck.EXPIRATION_DATE -> "Fecha de caducidad coincide"
    LabelCheck.LEGIBLE_LABEL -> "Etiqueta legible"
    LabelCheck.INTACT_PACKAGING -> "Empaque sin daños"
}

private fun checkPendingDetail(check: LabelCheck): String = when (check) {
    LabelCheck.LOT -> "Pendiente: confirmar lote contra hoja de ruta"
    LabelCheck.TRACKING -> "Pendiente: confirmar número de seguimiento"
    LabelCheck.EXPIRATION_DATE -> "Pendiente: confirmar fecha de caducidad"
    LabelCheck.LEGIBLE_LABEL -> "Pendiente: confirmar legibilidad del código DataMatrix"
    LabelCheck.INTACT_PACKAGING -> "Pendiente: verificar ausencia de roturas, fisuras o fugas"
}

/** Confirmed detail, quoting the loaded package rather than an artboard sample. */
private fun checkDetail(
    check: LabelCheck,
    pkg: MedicalPackage,
    expirationStatus: ExpirationStatus?
): String = when (check) {
    LabelCheck.LOT -> "${pkg.lot} verificado contra hoja de ruta"
    LabelCheck.TRACKING -> "${pkg.tracking} escaneado y validado en sistema"
    LabelCheck.EXPIRATION_DATE -> "${formatWizardDate(pkg.expirationDate)} (${expiryPhrase(expirationStatus)})"
    LabelCheck.LEGIBLE_LABEL -> "Texto, código de barras y DataMatrix 100% legibles"
    LabelCheck.INTACT_PACKAGING -> "Contenedor isotérmico intacto, sin abolladuras ni fugas"
}

private fun expiryPhrase(expirationStatus: ExpirationStatus?): String = when (expirationStatus) {
    ExpirationStatus.CADUCADO -> "Caducado"
    ExpirationStatus.PROXIMO_A_CADUCAR -> "Próximo a caducar"
    else -> "Vigente, sin riesgo de caducidad"
}
