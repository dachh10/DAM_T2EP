package com.example.dam_t2ep.ui.screens.reports

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ui.components.CryoPillTone
import com.example.dam_t2ep.ui.components.CryoStatusPill
import com.example.dam_t2ep.ui.screens.dashboard.categoryLabel
import com.example.dam_t2ep.ui.screens.dashboard.formatTemperature
import com.example.dam_t2ep.ui.theme.AccentNormalContent
import com.example.dam_t2ep.ui.theme.CryoElevation
import com.example.dam_t2ep.ui.theme.CryoPillShape
import com.example.dam_t2ep.ui.theme.CryoShapes
import com.example.dam_t2ep.ui.theme.CryoSize
import com.example.dam_t2ep.ui.theme.CryoSpacing
import com.example.dam_t2ep.ui.theme.StatusAlertContent
import com.example.dam_t2ep.ui.viewmodel.TraceableOption
import com.example.dam_t2ep.util.DeliveryReportRow

/** Section caption, optionally led by the glyph the artboard pairs it with. */
@Composable
private fun SectionCaption(
    text: String,
    modifier: Modifier = Modifier,
    iconRes: Int? = null
) {
    Row(
        modifier = modifier.padding(horizontal = CryoSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CryoSpacing.sm)
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * "Alcance del reporte": the six consolidation criteria, in a two-column grid.
 *
 * The grid is built from [ReportType.entries] in declaration order so the buttons always follow the
 * artboard, and the halving keeps the two columns of a row the same width no matter how long a
 * caption is.
 */
@Composable
fun ScopeSection(
    selected: ReportType,
    onSelect: (ReportType) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SectionCaption(text = "Alcance del reporte")
        Text(
            text = "Seleccione el período o criterio de consolidación",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = CryoSpacing.md, vertical = CryoSpacing.xs)
        )
        Spacer(modifier = Modifier.height(CryoSpacing.xs))

        ReportType.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = CryoSpacing.md, vertical = CryoSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(CryoSpacing.sm)
            ) {
                pair.forEach { type ->
                    ScopeTypeButton(
                        type = type,
                        selected = type == selected,
                        onClick = { onSelect(type) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScopeTypeButton(
    type: ReportType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CryoShapes.large,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (selected) CryoSize.emphasisBorder else CryoSize.hairline,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier
            .height(76.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(CryoSpacing.sm),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                painter = painterResource(id = type.iconRes),
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(CryoSpacing.xs))
            Text(
                text = type.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * "Parámetros del alcance": what the chosen criterion resolved to.
 *
 * The first row is always a resolved value and never an editable control, because the period is
 * derived from the calendar and the app has no business letting an operator type an arbitrary audit
 * range into a custody report. The traceable selector is only offered by the two criteria that name
 * an element: for the four period criteria there would be nothing honest to select, and a control
 * that does nothing is worse than no control.
 */
@Composable
fun ScopeParameters(
    type: ReportType,
    scopeLabel: String,
    traceables: List<TraceableOption>,
    selectedPackageId: String?,
    onSelectTraceable: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SectionCaption(text = "Parámetros del alcance", iconRes = R.drawable.ic_tune)
        Spacer(modifier = Modifier.height(CryoSpacing.xs))

        Surface(
            shape = CryoShapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(CryoSize.hairline, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CryoSpacing.md)
        ) {
            Column(modifier = Modifier.padding(CryoSpacing.md)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CryoSpacing.sm)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_calendar_today),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (type.needsTraceable) {
                            "Criterio de consolidación"
                        } else {
                            "Intervalo de auditoría"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = scopeLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = CryoSpacing.xs)
                )

                if (type.needsTraceable) {
                    Spacer(modifier = Modifier.height(CryoSpacing.md))
                    TraceableSelector(
                        traceables = traceables,
                        selectedPackageId = selectedPackageId,
                        onSelect = onSelectTraceable
                    )
                }
            }
        }
    }
}

/** The "buscar elemento trazable" field: a bordered row that opens the delivered packages. */
@Composable
private fun TraceableSelector(
    traceables: List<TraceableOption>,
    selectedPackageId: String?,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = traceables.firstOrNull { it.packageId == selectedPackageId }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Buscar elemento trazable",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(CryoSpacing.xs))

        Box {
            Surface(
                shape = CryoShapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(CryoSize.hairline, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = traceables.isNotEmpty()) { expanded = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CryoSpacing.sm, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CryoSpacing.sm)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_search),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = selected?.label ?: "Aún no hay actas registradas",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (selected == null) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        painter = painterResource(id = R.drawable.ic_arrow_drop_down),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                traceables.forEach { option ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelect(option.packageId)
                        }
                    )
                }
            }
        }
    }
}

/**
 * "Entregas incluidas": how many rows the scope holds, what they add up to, and the manual refresh.
 *
 * The two counters are counted from the rows on screen, so they can never disagree with the list
 * under them. They are hidden while the scope is empty: "0% conforme" reads like a measured result
 * and not like an absence of data.
 */
@Composable
fun IncludedSectionHeader(
    rowCount: Int,
    inRangeCount: Int,
    signatureCount: Int,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CryoSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CryoSpacing.sm)
        ) {
            Text(
                text = "Entregas incluidas",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (rowCount == 1) "1 entrega" else "$rowCount entregas",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .clickable(onClick = onRefresh)
                    .padding(horizontal = CryoSpacing.sm, vertical = CryoSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CryoSpacing.xs)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_sync),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Actualizar",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (rowCount > 0) {
            Column(
                modifier = Modifier.padding(
                    start = CryoSpacing.md,
                    end = CryoSpacing.md,
                    top = CryoSpacing.sm
                ),
                verticalArrangement = Arrangement.spacedBy(CryoSpacing.xs)
            ) {
                val percent = inRangeCount * 100 / rowCount
                CryoStatusPill(
                    text = "$percent% Cadena de frío conforme",
                    iconRes = R.drawable.ic_check_circle_fill,
                    tone = if (inRangeCount == rowCount) {
                        CryoPillTone.NORMAL
                    } else {
                        CryoPillTone.WARNING
                    }
                )
                CryoStatusPill(
                    text = if (signatureCount == 1) {
                        "1 firma registrada"
                    } else {
                        "$signatureCount firmas registradas"
                    },
                    iconRes = R.drawable.ic_draw,
                    tone = CryoPillTone.NORMAL
                )
            }
        }
    }
}

/** One delivery of the scope, with its own way into the acta it came from. */
@Composable
fun ReportRowCard(
    row: DeliveryReportRow,
    onOpenActa: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CryoShapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(CryoSize.hairline, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(CryoSpacing.md)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CryoSpacing.sm)
            ) {
                Text(
                    text = row.tracking,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                CryoStatusPill(
                    text = "Completado",
                    iconRes = R.drawable.ic_verified_fill,
                    tone = CryoPillTone.NORMAL
                )
            }

            Text(
                text = "Lote ${row.lot} · ${categoryLabel(row.category)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(CryoSpacing.sm))
            Text(
                text = row.productName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(CryoSpacing.sm))
            ReportRowDetail(
                iconRes = R.drawable.ic_local_hospital,
                text = "${row.destinationName} · ${row.receiverName} (${row.receiverRole})"
            )
            ReportRowDetail(
                iconRes = R.drawable.ic_thermostat,
                text = "${formatTemperature(row.registeredTemp)} °C " +
                    "(rango ${formatTemperature(row.tempMinAllowed)} °C - " +
                    "${formatTemperature(row.tempMaxAllowed)} °C)",
                trailing = if (row.tempInRange) "Conforme" else "Fuera de rango",
                trailingColor = if (row.tempInRange) AccentNormalContent else StatusAlertContent
            )
            ReportRowDetail(
                iconRes = R.drawable.ic_schedule,
                text = reportDateTimeLabel(row.deliveredAt)
            )

            Spacer(modifier = Modifier.height(CryoSpacing.sm))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CryoSize.hairline)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenActa)
                    .padding(top = CryoSpacing.sm),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ver acta",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    painter = painterResource(id = R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ReportRowDetail(
    iconRes: Int,
    text: String,
    trailing: String? = null,
    trailingColor: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CryoSpacing.sm)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = trailingColor,
                maxLines = 1
            )
        }
    }
}

/** Shown when the scope holds nothing: the criterion or the period found no acta. */
@Composable
fun ReportsEmptyState(
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = CryoSpacing.lg, vertical = CryoSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_event_busy),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(CryoSpacing.md))
        Text(
            text = "Aún no hay entregas registradas",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(CryoSpacing.xs))
        Text(
            text = "No se encontraron actas de entrega para el criterio o rango seleccionado. " +
                "Modifique el alcance o elija otra fecha de custodia.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(CryoSpacing.md))
        Surface(
            shape = CryoPillShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(CryoSize.hairline, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.clickable(onClick = onReset)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = CryoSpacing.md, vertical = CryoSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CryoSpacing.sm)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_restart_alt),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Restablecer filtros",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

/** Progress of the document write, shown over the screen it belongs to. */
@Composable
fun GeneratingOverlay(
    rowCount: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CryoShapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shadowElevation = CryoElevation.modal,
            modifier = Modifier.padding(CryoSpacing.lg)
        ) {
            Column(
                modifier = Modifier.padding(CryoSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_picture_as_pdf),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(CryoSpacing.md))
                Text(
                    text = "Generando reporte...",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(CryoSpacing.xs))
                Text(
                    text = if (rowCount == 1) {
                        "Escribiendo el acta incluida en el alcance."
                    } else {
                        "Escribiendo las $rowCount actas incluidas en el alcance."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(CryoSpacing.md))
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

/** First read of the screen, before the scope has anything to show. */
@Composable
fun ReportsLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(36.dp)
        )
    }
}

/**
 * The document action, pinned to the bottom of the screen.
 *
 * The button is the only action of the screen and the artboard keeps it out of the scrolling area,
 * so a long scope never pushes the way out of the document off the screen. [canGenerate] comes
 * straight from the ViewModel and disables the control, but the refusal that matters is the one
 * [ReportsViewModel.generate] makes: this is the courtesy, not the rule.
 *
 * @param message the confirmation of the last document written for this exact scope. It is dropped
 *   by the ViewModel as soon as the scope changes, so it can never describe a report that is no
 *   longer the one the button would produce.
 */
@Composable
fun ReportsFooter(
    canGenerate: Boolean,
    message: String?,
    onGenerate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = CryoElevation.floating
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = CryoSpacing.md, vertical = CryoSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CryoSpacing.sm)
        ) {
            if (message != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CryoSpacing.xs)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_check_circle_fill),
                        contentDescription = null,
                        tint = AccentNormalContent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.labelMedium,
                        color = AccentNormalContent,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = CryoPillShape,
                color = if (canGenerate) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CryoSize.primaryButton)
                    .clickable(enabled = canGenerate, onClick = onGenerate)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_picture_as_pdf),
                        contentDescription = null,
                        tint = if (canGenerate) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(CryoSpacing.sm))
                    Text(
                        text = "Generar reporte PDF",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (canGenerate) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CryoSpacing.xs)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_policy),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Documento generado en este dispositivo con las actas y las firmas " +
                        "de recepción registradas.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
