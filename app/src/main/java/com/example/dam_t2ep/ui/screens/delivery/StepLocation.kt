package com.example.dam_t2ep.ui.screens.delivery

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.ui.theme.M3Error
import com.example.dam_t2ep.ui.theme.M3ErrorContainer
import com.example.dam_t2ep.ui.theme.M3OnErrorContainer
import com.example.dam_t2ep.ui.theme.M3OnSurfaceVariant
import com.example.dam_t2ep.ui.theme.M3Primary
import com.example.dam_t2ep.ui.theme.M3PrimaryFixed
import com.example.dam_t2ep.ui.theme.M3Secondary
import com.example.dam_t2ep.ui.theme.M3SurfaceContainer
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerHigh
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerLow
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerLowest
import com.example.dam_t2ep.ui.theme.StatusNormalBorder
import com.example.dam_t2ep.ui.theme.StatusNormalContainer
import com.example.dam_t2ep.ui.theme.StatusNormalContent
import com.example.dam_t2ep.ui.theme.StatusNormalSoft
import com.example.dam_t2ep.ui.viewmodel.DeliveryWizardStep
import com.example.dam_t2ep.ui.viewmodel.LocationFixState
import com.example.dam_t2ep.util.GeoFix
import com.example.dam_t2ep.util.LocationProvider
import com.example.dam_t2ep.util.rememberIsOnline
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * Step 4 — "Ubicación".
 *
 * The operator has to prove they are standing at the assigned delivery point before
 * custody can be handed over. The screen reads a real device fix, measures it against
 * the destination's `allowedRadius` and answers one question: is this delivery inside
 * its geofence?
 *
 * The position is never simulated. When the platform hands over nothing — permission
 * refused, the system location switch off, or no reading within the provider's own
 * timeout — the step says so and stays blocked. Falling back to a remembered or made-up
 * coordinate would defeat the only thing the step exists to prove.
 *
 * Two copy deviations from the artboard are deliberate and must be kept: the artboard
 * attributes the lock to a "Bloqueo Biométrico" and mentions a biometric signature on
 * "paso 5", but this app has neither a biometric backend nor a signature on step 5
 * (the signature is step 7). Those lines state what the system actually does instead.
 *
 * @param regionMeters the destination's permitted radius, sourced from the loaded package.
 */
@Composable
fun LocationStep(
    pkg: MedicalPackage,
    destination: Destination?,
    locationState: LocationFixState,
    fix: GeoFix?,
    distanceMeters: Double?,
    insideGeofence: Boolean,
    onBack: () -> Unit,
    onSearchStarted: () -> Unit,
    onFix: (GeoFix) -> Unit,
    onUnavailable: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isOnline = rememberIsOnline()
    val scope = rememberCoroutineScope()

    var showPermissionDialog by remember { mutableStateOf(false) }
    var showGpsOffDialog by remember { mutableStateOf(false) }

    // The two failures that need an operator decision before the platform can be asked
    // for a reading. They are kept apart on purpose: a refused permission and a switched
    // off radio have different escapes, and collapsing them into one "no fix" would send
    // the operator to the wrong fix.
    val acquire: () -> Unit = {
        when {
            !LocationProvider.hasLocationPermission(context) -> showPermissionDialog = true
            !LocationProvider.isDeviceLocationEnabled(context) -> showGpsOffDialog = true
            else -> scope.launch {
                onSearchStarted()
                val reading = LocationProvider.getCurrentFix(context)
                if (reading != null) onFix(reading) else onUnavailable()
            }
        }
    }

    // Android 12+ requires the fine and the coarse location permission to be requested
    // together; asking for fine alone is silently ignored on those versions.
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) acquire() else onUnavailable()
    }

    // Ask once, the first time the step appears. A fix taken for this package is kept
    // when the operator walks back to the step; only an untouched step asks by itself.
    LaunchedEffect(Unit) {
        if (locationState == LocationFixState.IDLE) acquire()
    }

    if (showPermissionDialog) {
        GpsNoticeDialog(
            iconRes = R.drawable.ic_location_on,
            title = "Se necesita acceso a tu ubicación",
            body = "CryoCustody valida que estés dentro del perímetro autorizado antes " +
                "de confirmar la entrega.",
            confirmLabel = "Permitir",
            confirmIconRes = R.drawable.ic_check,
            onConfirm = {
                showPermissionDialog = false
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            },
            onDismiss = {
                showPermissionDialog = false
                onUnavailable()
            }
        )
    }

    if (showGpsOffDialog) {
        GpsNoticeDialog(
            iconRes = R.drawable.ic_location_off,
            title = "Activa tu ubicación",
            body = "El GPS está desactivado. Actívalo para validar tu posición.",
            confirmLabel = "Activar",
            confirmIconRes = R.drawable.ic_location_on,
            onConfirm = {
                showGpsOffDialog = false
                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
            },
            onDismiss = {
                showGpsOffDialog = false
                onUnavailable()
            }
        )
    }

    DeliveryStepScaffold(
        step = DeliveryWizardStep.LOCATION,
        onBack = onBack,
        modifier = modifier,
        chips = locationChips(
            pkg = pkg,
            destination = destination,
            locationState = locationState,
            insideGeofence = insideGeofence
        ),
        bar = {
            CryoWizardBottomBar(
                secondaryLabel = if (insideGeofence) "Verificar de nuevo" else "Verificar ubicación",
                secondaryIconRes = R.drawable.ic_refresh,
                onSecondaryClick = { acquire() },
                primaryLabel = "Siguiente",
                onPrimaryClick = onNext,
                // Gate on the positive condition: only a position proven to sit inside the
                // radius may leave the step. No fix and a fix outside the fence are both
                // simply "not inside", so an unproven position can never read as valid.
                primaryEnabled = insideGeofence,
                secondaryWeight = 1f,
                primaryWeight = if (insideGeofence) 2f else 1f
            )
        }
    ) {
        if (destination == null) {
            DestinationMissingCard()
        } else {
            MapPanel(destination = destination, fix = fix, isOnline = isOnline)

            when {
                locationState == LocationFixState.FIXED && insideGeofence ->
                    GeofenceValidCard(
                        distanceMeters = distanceMeters,
                        fix = fix
                    )

                locationState == LocationFixState.FIXED ->
                    GeofenceBreachCard(
                        distanceMeters = distanceMeters,
                        fix = fix,
                        radiusMeters = destination.allowedRadius
                    )

                locationState == LocationFixState.UNAVAILABLE ->
                    PerimeterPendingCard(isSearching = false)

                else ->
                    PerimeterPendingCard(isSearching = true)
            }

            if (locationState == LocationFixState.FIXED) {
                if (insideGeofence) {
                    CoordinatesCard(fix = fix)
                    SignatureProximityNote(
                        iconRes = R.drawable.ic_info,
                        title = "La firma del receptor (paso 7) requiere proximidad confirmada " +
                            "dentro del radio de ${destination.allowedRadius} m.",
                        tone = M3Secondary
                    )
                } else {
                    SignatureProximityNote(
                        iconRes = R.drawable.ic_verified_user,
                        title = "Bloqueo de entrega",
                        body = "La validación de firma y entrega requiere estar dentro del " +
                            "radio de ${destination.allowedRadius} m.",
                        tone = M3Error
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Reference chips
// ---------------------------------------------------------------------------

/**
 * Tracking, destination and the live GPS verdict.
 *
 * The destination chip carries the real assigned point, and the GPS chip switches with
 * the acquisition state so the operator always has the current verdict in the same place.
 */
@Composable
private fun locationChips(
    pkg: MedicalPackage,
    destination: Destination?,
    locationState: LocationFixState,
    insideGeofence: Boolean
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
            text = destination.name,
            iconRes = R.drawable.ic_local_hospital,
            container = scheme.surfaceContainerHigh,
            content = scheme.onSurface,
            iconTint = M3Secondary
        )
    }
    chips += gpsChip(scheme = scheme, locationState = locationState, insideGeofence = insideGeofence)
    return chips
}

@Composable
private fun gpsChip(
    scheme: ColorScheme,
    locationState: LocationFixState,
    insideGeofence: Boolean
): CryoChipSpec = when {
    locationState == LocationFixState.FIXED && insideGeofence -> CryoChipSpec(
        text = "GPS Activo (Alta Precisión)",
        iconRes = R.drawable.ic_satellite_alt,
        container = scheme.secondaryContainer,
        content = scheme.onSecondaryContainer,
        iconTint = scheme.onSecondaryContainer
    )

    locationState == LocationFixState.FIXED -> CryoChipSpec(
        text = "Fuera de geocerca",
        iconRes = R.drawable.ic_fmd_bad,
        container = scheme.errorContainer,
        content = scheme.error,
        iconTint = scheme.error,
        bold = true
    )

    locationState == LocationFixState.UNAVAILABLE -> CryoChipSpec(
        text = "GPS Pendiente",
        iconRes = R.drawable.ic_location_disabled,
        container = scheme.errorContainer,
        content = scheme.error,
        iconTint = scheme.error,
        bold = true
    )

    else -> CryoChipSpec(
        text = "Buscando GPS...",
        iconRes = R.drawable.ic_satellite_alt,
        container = scheme.surfaceContainerHigh,
        content = scheme.onSurface,
        iconTint = scheme.onSurfaceVariant
    )
}

// ---------------------------------------------------------------------------
// Map
// ---------------------------------------------------------------------------

/**
 * The map pane with the permitted-radius pill laid over it.
 *
 * Online the pane is the live map of [DestinationMapPane]; offline it is the honest
 * "no map" panel. The radius pill is printed in both cases because the fence is what
 * the operator is judged against and it stays readable without tiles.
 */
@Composable
private fun MapPanel(
    destination: Destination,
    fix: GeoFix?,
    isOnline: Boolean
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        DestinationMapPane(
            destination = destination,
            fix = fix,
            isOnline = isOnline
        )
        OverlayPill(
            iconRes = R.drawable.ic_radar,
            text = "Radio permitido: ${destination.allowedRadius} m",
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        )
    }
}

/** Small floating label printed over the map, on an opaque pill so it stays legible. */
@Composable
private fun OverlayPill(
    @DrawableRes iconRes: Int,
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(M3SurfaceContainerLowest.copy(alpha = 0.94f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = M3Primary,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

// ---------------------------------------------------------------------------
// Verdicts
// ---------------------------------------------------------------------------

/**
 * In-range verdict.
 *
 * Green container with the real distance and the real accuracy the OS reported. The
 * accuracy is printed as it arrives or as "Sin dato" when the reading carries none; the
 * artboard's fixed "±8 m" is not reproducible from a real fix.
 */
@Composable
private fun GeofenceValidCard(distanceMeters: Double?, fix: GeoFix?) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(StatusNormalContainer)
            .border(width = 1.dp, color = StatusNormalBorder, shape = shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CryoIconTile(
                iconRes = R.drawable.ic_check_circle,
                tint = StatusNormalContent,
                container = StatusNormalSoft
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Ubicación válida",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = StatusNormalContent
                )
                Text(
                    text = "Validación de custodia en punto de entrega",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusNormalContent
                )
            }
        }

        // The verdict chip gets its own line instead of sharing the header row. Beside the
        // title it claimed width first and left the text column so narrow that a long word
        // such as "Ubicación" broke mid-letter; on its own line the title always fits.
        VerdictChip(
            text = "En regla",
            container = StatusNormalSoft,
            content = StatusNormalContent
        )

        Text(
            text = "Te encuentras dentro del área permitida para la entrega.",
            style = MaterialTheme.typography.bodyMedium,
            color = StatusNormalContent
        )

        TelemetryRow(
            items = listOf(
                TelemetryItem(label = "Distancia", value = formatDistance(distanceMeters)),
                TelemetryItem(label = "Precisión", value = formatAccuracy(fix))
            ),
            labelColor = StatusNormalContent,
            valueColor = StatusNormalContent
        )
    }
}

/**
 * Out-of-range verdict.
 *
 * The card only reports; it does not offer a way past the fence, because business rule 3
 * forbids confirming a handover from outside the radius. The deviation is the real
 * excess over the radius, not a decoration.
 */
@Composable
private fun GeofenceBreachCard(
    distanceMeters: Double?,
    fix: GeoFix?,
    radiusMeters: Int
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(M3ErrorContainer)
            .border(width = 1.dp, color = M3Error, shape = shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CryoIconTile(
                iconRes = R.drawable.ic_error,
                tint = M3Error,
                container = M3SurfaceContainerLowest
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Ubicación no válida",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = M3OnErrorContainer
                )
                Text(
                    text = "Excursión GPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = M3Error
                )
            }
        }

        // Same reason as the valid card: "FUERA DE GEOCERCA" pushes the title column so
        // narrow that "Ubicación" was breaking mid-letter, so the chip takes its own line.
        VerdictChip(
            text = "Fuera de geocerca",
            container = M3Error,
            content = M3ErrorContainer
        )

        Text(
            text = "Te encuentras a ${formatDistance(distanceMeters)} del punto autorizado. " +
                "Acércate al destino para continuar.",
            style = MaterialTheme.typography.bodyMedium,
            color = M3OnErrorContainer
        )

        TelemetryRow(
            items = listOf(
                TelemetryItem(label = "Distancia", value = formatDistance(distanceMeters)),
                TelemetryItem(label = "Precisión", value = formatAccuracy(fix)),
                TelemetryItem(
                    label = "Desvío",
                    value = formatDeviation(distanceMeters, radiusMeters)
                )
            ),
            labelColor = M3OnErrorContainer,
            valueColor = M3OnErrorContainer
        )
    }
}

/** Waiting-state card, shared by the first attempt and the "no reading" outcome. */
@Composable
private fun PerimeterPendingCard(isSearching: Boolean) {
    CryoWizardCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CryoIconTile(
                iconRes = if (isSearching) {
                    R.drawable.ic_satellite_alt
                } else {
                    R.drawable.ic_fmd_bad
                },
                tint = if (isSearching) M3Primary else M3Error,
                container = M3SurfaceContainer
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isSearching) "Obteniendo ubicación." else "Validación de Perímetro",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isSearching) {
                        "Esto puede tardar unos segundos"
                    } else {
                        "Esperando coordenadas GPS del dispositivo para comprobar " +
                            "geocerca clínica."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = M3OnSurfaceVariant
                )
            }
        }

        if (isSearching) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(M3SurfaceContainerLow)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_security),
                    contentDescription = null,
                    tint = M3Secondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Consultando señal GNSS y constelación satelital para fijar las " +
                        "coordenadas de entrega.",
                    style = MaterialTheme.typography.labelSmall,
                    color = M3OnSurfaceVariant
                )
            }
        }
    }
}

/**
 * Audit card holding the coordinates the device actually fixed.
 *
 * The values are the real fix, hemisphere included; the artboard's sample pair is filler.
 * The lock belongs to the delivery protocol, not to a biometric check the app does not do.
 */
@Composable
private fun CoordinatesCard(fix: GeoFix?) {
    CryoWizardCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CryoIconTile(
                iconRes = R.drawable.ic_lock,
                tint = M3Secondary,
                container = M3PrimaryFixed
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Posición registrada",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Coordenadas fijadas: ${formatCoordinates(fix)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = M3OnSurfaceVariant
                )
            }
        }
    }
}

/** One-line note under the verdict, optionally with a bold body. */
@Composable
private fun SignatureProximityNote(
    @DrawableRes iconRes: Int,
    title: String,
    tone: Color,
    body: String? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(M3SurfaceContainerLow)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = tone,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tone
            )
        }
        if (body != null) {
            Text(
                text = body,
                style = MaterialTheme.typography.labelSmall,
                color = M3OnSurfaceVariant
            )
        }
    }
}

/** Shown when the package carries no assigned delivery point, so the fence cannot run. */
@Composable
private fun DestinationMissingCard() {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(M3ErrorContainer)
            .border(width = 1.dp, color = M3Error, shape = shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Destino no configurado",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = M3OnErrorContainer
        )
        Text(
            text = "El paquete no tiene un punto de entrega asociado, así que no es posible " +
                "validar la geocerca.",
            style = MaterialTheme.typography.bodyMedium,
            color = M3OnErrorContainer
        )
    }
}

// ---------------------------------------------------------------------------
// Small pieces
// ---------------------------------------------------------------------------

/** Rounded status chip used inside the verdict cards. */
@Composable
private fun VerdictChip(text: String, container: Color, content: Color) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(container)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(content, CircleShape)
        )
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = content
        )
    }
}

private data class TelemetryItem(val label: String, val value: String)

/** Evenly spread label/value pairs under a verdict. */
@Composable
private fun TelemetryRow(
    items: List<TelemetryItem>,
    labelColor: Color,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items.forEach { item ->
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
                Text(
                    text = item.value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = valueColor
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Dialogs
// ---------------------------------------------------------------------------

/**
 * Blocking notice for the two acquisition failures.
 *
 * It mirrors the artboard: a large icon, the reason, and the GxP audit line. Dismissing
 * it leaves the step blocked, so cancelling can never be mistaken for a valid position.
 */
@Composable
private fun GpsNoticeDialog(
    @DrawableRes iconRes: Int,
    title: String,
    body: String,
    confirmLabel: String,
    @DrawableRes confirmIconRes: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Icon(
                    painter = painterResource(id = confirmIconRes),
                    contentDescription = null,
                    tint = M3Primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(text = confirmLabel, modifier = Modifier.padding(start = 6.dp))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancelar")
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(M3PrimaryFixed),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        tint = M3Primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = M3OnSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(M3SurfaceContainerLow)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_verified_user),
                        contentDescription = null,
                        tint = M3Secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Verificación de ubicación",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = M3Secondary
                    )
                }
            }
        }
    )
}

// ---------------------------------------------------------------------------
// Formatting
// ---------------------------------------------------------------------------

/** Integer metres, the unit the artboards read in. */
private fun formatDistance(meters: Double?): String =
    meters?.let { "${it.roundToInt()} m" } ?: "Sin dato"

/** The OS-reported accuracy, or an honest "Sin dato" when the reading carries none. */
private fun formatAccuracy(fix: GeoFix?): String =
    fix?.accuracyMeters?.let { "±${it.roundToInt()} m" } ?: "Sin dato"

/** Signed excess over the radius: `+85 m` outside, a dash when the reading is missing. */
private fun formatDeviation(meters: Double?, radiusMeters: Int): String {
    if (meters == null) return "Sin dato"
    val deviation = (meters - radiusMeters).roundToInt()
    return if (deviation >= 0) "+$deviation m" else "$deviation m"
}

/**
 * Real coordinates with a computed hemisphere, e.g. `19.2547° N, 99.5790° W`.
 *
 * The artboard prints fixed decimals; here the sign of the fix decides the hemisphere so
 * a Southern- or Eastern-hemisphere reading is never mislabelled.
 */
private fun formatCoordinates(fix: GeoFix?): String {
    if (fix == null) return "Sin dato"
    val latHemisphere = if (fix.latitude >= 0) "N" else "S"
    val lngHemisphere = if (fix.longitude >= 0) "E" else "W"
    return String.format(
        Locale.US,
        "%.4f° %s, %.4f° %s",
        abs(fix.latitude),
        latHemisphere,
        abs(fix.longitude),
        lngHemisphere
    )
}
