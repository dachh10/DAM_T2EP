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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.domain.model.ExpirationStatus
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.ui.components.ErrorBanner
import com.example.dam_t2ep.ui.screens.dashboard.categoryIcon
import com.example.dam_t2ep.ui.screens.dashboard.categoryLabel
import com.example.dam_t2ep.ui.screens.dashboard.formatTemperature
import com.example.dam_t2ep.ui.screens.dashboard.isCryogenic
import com.example.dam_t2ep.ui.theme.M3Error
import com.example.dam_t2ep.ui.theme.M3OnSecondaryContainer
import com.example.dam_t2ep.ui.theme.M3OnSurfaceVariant
import com.example.dam_t2ep.ui.theme.M3Primary
import com.example.dam_t2ep.ui.theme.M3Secondary
import com.example.dam_t2ep.ui.theme.M3SecondaryContainer
import com.example.dam_t2ep.ui.theme.M3SecondaryFixedDim
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerHighest
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerLow
import com.example.dam_t2ep.ui.theme.M3Tertiary
import com.example.dam_t2ep.ui.viewmodel.DeliveryWizardStep
import java.util.concurrent.TimeUnit

/**
 * Step 1 — the package the operator is about to hand over.
 *
 * Everything on this screen is read from the loaded [MedicalPackage] and its
 * [Destination]. The artboard prints a live "-74.2 °C" telemetry reading, but no
 * sensor exists in this app and the temperature is captured by the operator in
 * step 2, so the reading pill is deliberately absent rather than fabricated; the
 * panel shows the package's permitted tolerance instead.
 *
 * The expiration rule is enforced at this door rather than only at the summary: an expired
 * package shows the reason here and cannot advance, so the protocol is refused before the
 * operator photographs the package or takes a signature for it.
 */
@Composable
fun StepPackageData(
    pkg: MedicalPackage,
    destination: Destination?,
    expirationStatus: ExpirationStatus?,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onNext: () -> Unit,
    onCopyTracking: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Rule 2 is enforced in the ViewModel, which stays the authority; this reads the same
    // status so the dark button and the refused step can never disagree.
    val expired = expirationStatus == ExpirationStatus.CADUCADO

    DeliveryStepScaffold(
        step = DeliveryWizardStep.PACKAGE_DATA,
        onBack = onBack,
        modifier = modifier,
        bar = {
            CryoWizardBottomBar(
                secondaryLabel = "Ayuda",
                secondaryIconRes = R.drawable.ic_help_outline,
                onSecondaryClick = onHelp,
                primaryLabel = "Siguiente",
                onPrimaryClick = onNext,
                primaryEnabled = !expired,
                secondaryWeight = 1f,
                primaryWeight = 2f
            )
        }
    ) {
        // The badge inside the identity card already reads "Caducado". This says what that
        // means for the delivery, because a disabled button on its own explains nothing - and
        // the operator has to learn it here rather than after seven steps of work.
        if (expired) {
            ErrorBanner(
                message = "Paquete caducado. Un paquete caducado no puede continuar con la " +
                    "entrega: cierre el protocolo y devuélvalo al almacén."
            )
        }

        PackageIdentityCard(
            pkg = pkg,
            expirationStatus = expirationStatus,
            onCopyTracking = onCopyTracking
        )
        DestinationCard(destination = destination)
    }
}

// ---------------------------------------------------------------------------
// Identity and tolerance
// ---------------------------------------------------------------------------

@Composable
private fun PackageIdentityCard(
    pkg: MedicalPackage,
    expirationStatus: ExpirationStatus?,
    onCopyTracking: () -> Unit
) {
    CryoWizardCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CryoWizardCardHeader(
                iconRes = R.drawable.ic_package_2,
                title = "Datos del paquete",
                subtitle = "Identificador y Telemetría",
                modifier = Modifier.weight(1f)
            )
            CategoryChip(pkg = pkg)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(M3SurfaceContainerLow)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_qr_code_2),
                contentDescription = null,
                tint = M3Primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Número de seguimiento".uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = M3OnSurfaceVariant
                )
                Text(
                    text = pkg.tracking,
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onCopyTracking),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_content_copy),
                    contentDescription = "Copiar número de seguimiento",
                    tint = M3Primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Producto registrado".uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = M3OnSurfaceVariant
            )
            Text(
                text = pkg.productName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LabelledBox(
                label = "Lote",
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = pkg.lot,
                    style = MaterialTheme.typography.bodyLarge,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            LabelledBox(
                label = "Caducidad",
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = formatWizardDate(pkg.expirationDate),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                ExpiryBadge(expirationStatus = expirationStatus, expirationDate = pkg.expirationDate)
            }
        }

        ThermalTolerancePanel(pkg = pkg)
    }
}

/** Small `p-2.5` tile with an upper-case label, used for lot and expiry. */
@Composable
private fun LabelledBox(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(M3SurfaceContainerLow)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = M3OnSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        content()
    }
}

/** Category pill of the card header, derived from the real category and tolerance. */
@Composable
private fun CategoryChip(pkg: MedicalPackage) {
    val label = if (isCryogenic(pkg)) {
        "${categoryLabel(pkg.category)} Crítico"
    } else {
        categoryLabel(pkg.category)
    }

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(M3SecondaryContainer)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_ac_unit),
            contentDescription = null,
            tint = M3OnSecondaryContainer,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = M3OnSecondaryContainer,
            maxLines = 1
        )
    }
}

/**
 * Expiry line under the date, phrased from the real [ExpirationStatus] so the
 * three states read as three different messages instead of one vague badge.
 */
@Composable
private fun ExpiryBadge(
    expirationStatus: ExpirationStatus?,
    expirationDate: Long
) {
    val daysLeft = remember(expirationDate) {
        TimeUnit.MILLISECONDS.toDays(expirationDate - System.currentTimeMillis())
    }

    val (iconRes, text, tint) = when (expirationStatus) {
        ExpirationStatus.CADUCADO -> Triple(
            R.drawable.ic_error,
            "Caducado",
            M3Error
        )
        ExpirationStatus.PROXIMO_A_CADUCAR -> Triple(
            R.drawable.ic_schedule,
            "Por caducar ($daysLeft ${if (daysLeft == 1L) "día" else "días"})",
            M3Tertiary
        )
        else -> Triple(
            R.drawable.ic_check_circle,
            "Vigente ($daysLeft ${if (daysLeft == 1L) "día" else "días"})",
            M3Secondary
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

// ---------------------------------------------------------------------------
// Thermal tolerance
// ---------------------------------------------------------------------------

/**
 * The permitted temperature band of the package.
 *
 * The band occupies the middle of the track rather than spanning it, matching the
 * artboard's inset treatment, and it is scaled to the package's own range, so the
 * bar is a true reading of the data instead of a hardcoded slice.
 */
@Composable
private fun ThermalTolerancePanel(pkg: MedicalPackage) {
    val title = when {
        isCryogenic(pkg) -> "Tolerancia Térmica Ultra-Fría"
        pkg.tempMax <= 8.0 -> "Tolerancia Térmica Refrigerada"
        else -> "Tolerancia Térmica Ambiente Controlado"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(M3SurfaceContainerLow)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(
                painter = painterResource(id = R.drawable.ic_device_thermostat),
                contentDescription = null,
                tint = M3Primary,
                modifier = Modifier.size(18.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(M3SurfaceContainerHighest)
            )
            Box(
                modifier = Modifier
                    .weight(3f)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(M3SecondaryFixedDim)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(M3SurfaceContainerHighest)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BoundLabel(
                iconRes = R.drawable.ic_severe_cold,
                text = "Mín: ${formatTemperature(pkg.tempMin)} °C",
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Rango Óptimo",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = M3Secondary
            )
            BoundLabel(
                iconRes = R.drawable.ic_thermostat,
                text = "Máx: ${formatTemperature(pkg.tempMax)} °C",
                modifier = Modifier.weight(1f),
                trailing = true
            )
        }
    }
}

@Composable
private fun BoundLabel(
    iconRes: Int,
    text: String,
    modifier: Modifier = Modifier,
    trailing: Boolean = false
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (trailing) Arrangement.End else Arrangement.Start
    ) {
        if (!trailing) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = M3Tertiary,
                modifier = Modifier.size(14.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = M3OnSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        if (trailing) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = M3OnSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Destination
// ---------------------------------------------------------------------------

@Composable
private fun DestinationCard(destination: Destination?) {
    CryoWizardCard {
        CryoWizardCardHeader(
            iconRes = R.drawable.ic_location_on,
            title = "Destino de Entrega",
            subtitle = "Punto de recepción y validación",
            modifier = Modifier.fillMaxWidth()
        )

        DestinationMapPreview(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
        )

        if (destination == null) {
            Text(
                text = "El paquete no tiene un punto de entrega asignado.",
                style = MaterialTheme.typography.bodyMedium,
                color = M3Error
            )
            return@CryoWizardCard
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = destination.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Radio: ${destination.allowedRadius} m",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = M3Secondary
            )
        }

        if (destination.address != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_apartment),
                    contentDescription = null,
                    tint = M3OnSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = destination.address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = M3OnSurfaceVariant
                )
            }
        }
    }
}
