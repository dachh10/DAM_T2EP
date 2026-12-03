package com.example.dam_t2ep.ui.screens.delivery

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.ui.screens.dashboard.formatTemperature
import com.example.dam_t2ep.ui.screens.dashboard.isCryogenic
import com.example.dam_t2ep.ui.screens.dashboard.temperatureRange
import com.example.dam_t2ep.ui.theme.AccentNormalDeep
import com.example.dam_t2ep.ui.theme.AccentNormalSurface
import com.example.dam_t2ep.ui.viewmodel.DeliveryWizardStep
import kotlin.math.roundToInt

/** Step size of the `-` / `+` temperature buttons, in degrees Celsius. */
private const val TEMPERATURE_STEP = 0.5

/**
 * Step 2 — "Temperatura".
 *
 * The operator enters the reading taken from the transport logger and the screen
 * answers one question: does this package still qualify to be delivered?
 *
 * The permitted window, the breach side and the status copy are all derived from the
 * loaded [MedicalPackage]. The artboard's sensor narrative (a named BLE logger, a
 * calibration timestamp, a GxP tolerance band) is deliberately absent: the domain
 * models permitted ranges, not live telemetry, so none of it could be real.
 *
 * @param input raw text of the input field, owned by the ViewModel.
 * @param reading the parsed value, or `null` while the field is empty or malformed.
 * @param inRange whether [reading] sits inside the permitted window. Only meaningful
 *   when [reading] is not `null`.
 */
@Composable
private fun StepTemperature(
    pkg: MedicalPackage,
    input: String,
    reading: Double?,
    inRange: Boolean,
    onInputChange: (String) -> Unit,
    onAdjust: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ThermalMonitorCard(
            pkg = pkg,
            reading = reading,
            inRange = inRange
        )
        TemperatureInputCard(
            pkg = pkg,
            input = input,
            reading = reading,
            inRange = inRange,
            onInputChange = onInputChange,
            onAdjust = onAdjust
        )
        TemperatureStatusBox(
            pkg = pkg,
            reading = reading,
            inRange = inRange
        )
    }
}

// ---------------------------------------------------------------------------
// Step frame
// ---------------------------------------------------------------------------

/**
 * Step 2 as the wizard renders it: the shared chrome, the reference chips and the
 * thermal body, plus the two action bars the artboard defines.
 *
 * The bar carries the screen's verdict. A reading inside the permitted window keeps
 * "Siguiente" live; a breach replaces it with the incidence action and leaves the
 * primary action disabled, because the exam forbids confirming the handover of an
 * excursion. The reading stays editable in both cases — the operator typed it, and
 * there is no sensor in this app to re-synchronise it from.
 */
@Composable
fun TemperatureStep(
    pkg: MedicalPackage,
    input: String,
    reading: Double?,
    onInputChange: (String) -> Unit,
    onAdjust: (Double) -> Unit,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onReportIncident: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inRange = reading != null && reading >= pkg.tempMin && reading <= pkg.tempMax
    val outOfRange = reading != null && !inRange

    DeliveryStepScaffold(
        step = DeliveryWizardStep.TEMPERATURE,
        onBack = onBack,
        modifier = modifier,
        chips = temperatureChips(pkg = pkg, outOfRange = outOfRange),
        bar = {
            if (outOfRange) {
                CryoWizardBottomBar(
                    secondaryLabel = "Reportar incidencia",
                    secondaryIconRes = R.drawable.ic_report_problem,
                    onSecondaryClick = onReportIncident,
                    primaryLabel = "Siguiente",
                    onPrimaryClick = onNext,
                    primaryEnabled = false,
                    secondaryTone = CryoBarTone.DANGER,
                    secondaryWeight = 1f,
                    primaryWeight = 1f
                )
            } else {
                // Gate on the positive condition: only a reading proven to sit inside
                // the permitted window may leave this step. Deciding on `outOfRange`
                // instead let an empty field through, because "no reading" is not the
                // same as "breach" and fell into this branch.
                CryoWizardBottomBar(
                    secondaryLabel = "Ayuda",
                    secondaryIconRes = R.drawable.ic_help_outline,
                    onSecondaryClick = onHelp,
                    primaryLabel = "Siguiente",
                    onPrimaryClick = onNext,
                    primaryEnabled = inRange,
                    secondaryWeight = 1f,
                    primaryWeight = 2f
                )
            }
        }
    ) {
        StepTemperature(
            pkg = pkg,
            input = input,
            reading = reading,
            inRange = inRange,
            onInputChange = onInputChange,
            onAdjust = onAdjust
        )
    }
}

/**
 * Reference pills above the body.
 *
 * Only the range chip changes: a breach swaps it for the excursion flag and returns
 * the range to a neutral fill, because the red flag already carries the alert and two
 * red pills would compete for the same signal.
 */
@Composable
private fun temperatureChips(pkg: MedicalPackage, outOfRange: Boolean): List<CryoChipSpec> {
    val scheme = MaterialTheme.colorScheme
    val chips = mutableListOf(
        CryoChipSpec(
            text = temperatureRange(pkg),
            iconRes = R.drawable.ic_thermostat,
            container = if (outOfRange) scheme.surfaceContainerHigh else scheme.secondaryContainer,
            content = if (outOfRange) scheme.onSurface else scheme.onSecondaryContainer,
            iconTint = if (outOfRange) scheme.onSurfaceVariant else scheme.onSecondaryContainer
        ),
        CryoChipSpec(
            text = pkg.tracking,
            iconRes = R.drawable.ic_inventory_2,
            container = scheme.surfaceContainerHigh,
            content = scheme.onSurface,
            iconTint = scheme.onSurfaceVariant,
            monospace = true
        )
    )
    if (outOfRange) {
        chips += CryoChipSpec(
            text = "Desviación térmica",
            iconRes = R.drawable.ic_warning,
            container = scheme.errorContainer,
            content = scheme.error,
            iconTint = scheme.error,
            bold = true
        )
    }
    return chips
}

// ---------------------------------------------------------------------------
// Thermal monitor
// ---------------------------------------------------------------------------

@Composable
private fun ThermalMonitorCard(
    pkg: MedicalPackage,
    reading: Double?,
    inRange: Boolean
) {
    val scheme = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = scheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(scheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_sensors),
                            contentDescription = null,
                            tint = scheme.secondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Monitoreo Térmico",
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface
                        )
                        Text(
                            text = "Rango permitido del paquete",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }

                MonitorStatusPill(hasReading = reading != null, inRange = inRange)
            }

            ThermalRangeGauge(
                tempMin = pkg.tempMin,
                tempMax = pkg.tempMax,
                reading = reading,
                inRange = inRange
            )
        }
    }
}

/** Reads out the current custody verdict of the entered temperature. */
@Composable
private fun MonitorStatusPill(hasReading: Boolean, inRange: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val container: Color
    val content: Color
    val label: String
    when {
        !hasReading -> {
            container = scheme.surfaceContainerHigh
            content = scheme.onSurfaceVariant
            label = "Sin lectura"
        }
        inRange -> {
            container = AccentNormalSurface
            content = AccentNormalDeep
            label = "Seguro"
        }
        else -> {
            container = scheme.errorContainer
            content = scheme.error
            label = "Fuera de rango"
        }
    }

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
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = content
        )
    }
}

/**
 * Horizontal scale of the permitted window.
 *
 * Three zones share the track: cold below the window, the permitted band itself and
 * warm above it. The permitted band occupies the same 30%-wide slot the reading maps
 * into, so an in-range value always lands visually inside the band.
 */
@Composable
private fun ThermalRangeGauge(
    tempMin: Double,
    tempMax: Double,
    reading: Double?,
    inRange: Boolean,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val trackWidthPx = constraints.maxWidth.toFloat()

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            // Floating value pill, positioned over the reading.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
            ) {
                if (reading != null) {
                    val fraction = gaugeFraction(reading, tempMin, tempMax)
                    var pillWidth by remember { mutableStateOf(0) }
                    Row(
                        modifier = Modifier
                            .offset {
                                val maxOffset = (trackWidthPx - pillWidth).coerceAtLeast(0f)
                                IntOffset(
                                    x = (fraction * trackWidthPx - pillWidth / 2f)
                                        .coerceIn(0f, maxOffset)
                                        .roundToInt(),
                                    y = 6
                                )
                            }
                            .onSizeChanged { pillWidth = it.width }
                            .clip(CircleShape)
                            .background(scheme.inverseSurface)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_thermostat),
                            contentDescription = null,
                            tint = scheme.inverseOnSurface,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "${formatTemperature(reading)} °C",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.inverseOnSurface
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(0.25f)
                            .fillMaxHeight()
                            .background(scheme.tertiaryFixedDim)
                    )
                    Box(
                        modifier = Modifier
                            .weight(0.10f)
                            .fillMaxHeight()
                            .background(scheme.surfaceContainerHighest)
                    )
                    Box(
                        modifier = Modifier
                            .weight(0.30f)
                            .fillMaxHeight()
                            .background(scheme.secondaryFixedDim)
                    )
                    Box(
                        modifier = Modifier
                            .weight(0.10f)
                            .fillMaxHeight()
                            .background(scheme.surfaceContainerHighest)
                    )
                    Box(
                        modifier = Modifier
                            .weight(0.25f)
                            .fillMaxHeight()
                            .background(scheme.errorContainer)
                    )
                }

                if (reading != null) {
                    val fraction = gaugeFraction(reading, tempMin, tempMax)
                    val markerSize = 12.dp
                    Box(
                        modifier = Modifier
                            .offset {
                                val markerPx = markerSize.toPx()
                                IntOffset(
                                    x = (fraction * trackWidthPx - markerPx / 2f)
                                        .coerceIn(0f, (trackWidthPx - markerPx).coerceAtLeast(0f))
                                        .roundToInt(),
                                    y = 0
                                )
                            }
                            .size(markerSize)
                            .background(scheme.surfaceContainerLowest, CircleShape)
                            .border(
                                width = 2.dp,
                                color = if (inRange) scheme.secondary else scheme.error,
                                shape = CircleShape
                            )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                GaugeLegend(label = "Mín", value = tempMin, color = scheme.onSurfaceVariant)
                GaugeLegend(
                    label = "Óptimo",
                    value = (tempMin + tempMax) / 2.0,
                    color = scheme.secondary
                )
                GaugeLegend(label = "Máx", value = tempMax, color = scheme.onSurfaceVariant)
                if (reading != null) {
                    GaugeLegend(
                        label = "Actual",
                        value = reading,
                        color = if (inRange) scheme.onSurface else scheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun GaugeLegend(label: String, value: Double, color: Color) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = "${formatTemperature(value)} °C",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

// ---------------------------------------------------------------------------
// Input
// ---------------------------------------------------------------------------

@Composable
private fun TemperatureInputCard(
    pkg: MedicalPackage,
    input: String,
    reading: Double?,
    inRange: Boolean,
    onInputChange: (String) -> Unit,
    onAdjust: (Double) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val outOfRange = reading != null && !inRange

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = scheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Temperatura registrada (°C)",
                    style = MaterialTheme.typography.labelLarge,
                    color = scheme.onSurface
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_keyboard),
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Ingreso manual",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TemperatureStepButton(
                    iconRes = R.drawable.ic_remove,
                    contentDescription = "Disminuir $TEMPERATURE_STEP °C",
                    onClick = { onAdjust(-TEMPERATURE_STEP) }
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(MaterialTheme.shapes.small)
                        .background(scheme.surfaceContainerLow)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            if (input.isBlank()) {
                                Text(
                                    text = "- - . -",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = scheme.outline
                                )
                            }
                            BasicTextField(
                                value = input,
                                onValueChange = onInputChange,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                textStyle = MaterialTheme.typography.headlineMedium.copy(
                                    color = if (outOfRange) scheme.error else scheme.onSurface,
                                    textAlign = TextAlign.Center
                                ),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Done
                                ),
                                cursorBrush = SolidColor(scheme.primary)
                            )
                        }
                        Text(
                            text = "°C",
                            style = MaterialTheme.typography.titleLarge,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }

                TemperatureStepButton(
                    iconRes = R.drawable.ic_add,
                    contentDescription = "Aumentar $TEMPERATURE_STEP °C",
                    onClick = { onAdjust(TEMPERATURE_STEP) }
                )
            }

            val cryogenic = isCryogenic(pkg)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(
                    painter = painterResource(
                        id = if (cryogenic) {
                            R.drawable.ic_ac_unit
                        } else {
                            R.drawable.ic_thermostat
                        }
                    ),
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (cryogenic) {
                        "Soporta valores negativos para frío profundo y ultracongelación."
                    } else {
                        "Rango permitido para este paquete: ${temperatureRange(pkg)}."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TemperatureStepButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(scheme.surfaceContainer)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription,
            tint = scheme.onSurface,
            modifier = Modifier.size(24.dp)
        )
    }
}

// ---------------------------------------------------------------------------
// Verdict
// ---------------------------------------------------------------------------

@Composable
private fun TemperatureStatusBox(
    pkg: MedicalPackage,
    reading: Double?,
    inRange: Boolean
) {
    if (reading == null) return
    val scheme = MaterialTheme.colorScheme
    val container = if (inRange) scheme.secondaryContainer else scheme.errorContainer
    val content = if (inRange) scheme.onSecondaryContainer else scheme.onErrorContainer

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(container)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(
                    id = if (inRange) {
                        R.drawable.ic_check_circle_fill
                    } else {
                        R.drawable.ic_warning_fill
                    }
                ),
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = if (inRange) {
                    "Temperatura dentro de rango"
                } else {
                    "⚠ Temperatura fuera de rango"
                },
                style = MaterialTheme.typography.titleMedium,
                color = content
            )
        }

        if (inRange) {
            Text(
                text = "La lectura está dentro del rango permitido " +
                    "${temperatureRange(pkg)}.",
                style = MaterialTheme.typography.bodyMedium,
                color = content
            )
        } else {
            val high = reading > pkg.tempMax
            val deviation = if (high) reading - pkg.tempMax else pkg.tempMin - reading
            Text(
                text = "Lectura ${if (high) "ALTA" else "BAJA"}: ${formatTemperature(reading)} °C. " +
                    "Rango permitido: ${temperatureRange(pkg)}. " +
                    "${if (high) "Exceso" else "Defecto"}: " +
                    "${if (high) "+" else "-"}${formatTemperature(deviation)} °C.",
                style = MaterialTheme.typography.bodyMedium,
                color = content
            )
            Text(
                text = "El producto no puede continuar con la entrega.",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = content
            )
        }
    }
}

/**
 * Where [reading] sits on the gauge.
 *
 * `tempMin` maps to 0.35 and `tempMax` to 0.65, so the permitted band is the wider
 * middle slot of the track and a breach leaves the band with room to spare instead of
 * pinning the marker to the edge.
 */
private fun gaugeFraction(reading: Double, tempMin: Double, tempMax: Double): Float {
    val span = tempMax - tempMin
    if (span <= 0.0) return 0.5f
    return (0.35 + 0.30 * (reading - tempMin) / span).toFloat().coerceIn(0f, 1f)
}
