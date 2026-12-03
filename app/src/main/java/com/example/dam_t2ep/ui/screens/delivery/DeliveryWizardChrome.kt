package com.example.dam_t2ep.ui.screens.delivery

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ui.components.CryoHeaderAction
import com.example.dam_t2ep.ui.components.CryoScreenHeader
import com.example.dam_t2ep.ui.theme.M3Error
import com.example.dam_t2ep.ui.theme.M3ErrorContainer
import com.example.dam_t2ep.ui.theme.M3OnPrimary
import com.example.dam_t2ep.ui.theme.M3OnSurfaceVariant
import com.example.dam_t2ep.ui.theme.M3Primary
import com.example.dam_t2ep.ui.theme.M3PrimaryContainer
import com.example.dam_t2ep.ui.theme.M3Secondary
import com.example.dam_t2ep.ui.theme.M3SecondaryFixed
import com.example.dam_t2ep.ui.theme.M3Surface
import com.example.dam_t2ep.ui.theme.M3SurfaceContainer
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerHighest
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerLowest
import com.example.dam_t2ep.ui.viewmodel.DeliveryWizardStep
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------------------
// Shared formatting
// ---------------------------------------------------------------------------

/**
 * `28/11/2026` — the expiry format every wizard step prints.
 *
 * Shared rather than repeated per step so a lot, a tracking code and an expiry
 * date can never disagree in presentation across the flow.
 */
fun formatWizardDate(epochMillis: Long): String =
    SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(epochMillis))

// ---------------------------------------------------------------------------
// Step copy
//
// The wizard step enum carries position only. Everything an operator reads lives
// here, next to the layouts that render it, so the eight steps keep their copy in
// one reviewable place instead of spread across the enum and the screens.
// ---------------------------------------------------------------------------

/** Header title of the step, as the artboards print it. */
fun DeliveryWizardStep.title(): String = when (this) {
    DeliveryWizardStep.PACKAGE_DATA -> "Datos Del Paquete"
    DeliveryWizardStep.TEMPERATURE -> "Temperatura"
    DeliveryWizardStep.LABEL_VALIDATION -> "Validación de Etiqueta"
    DeliveryWizardStep.LOCATION -> "Ubicación"
    DeliveryWizardStep.EVIDENCE -> "Evidencia"
    DeliveryWizardStep.RECEIVER -> "Datos del Receptor"
    DeliveryWizardStep.SIGNATURE -> "Firma del Receptor"
    DeliveryWizardStep.SUMMARY -> "Resumen de Entrega"
}

/** Short protocol name used by the progress stepper. */
fun DeliveryWizardStep.stepperLabel(): String = when (this) {
    DeliveryWizardStep.PACKAGE_DATA -> "Verificación inicial"
    DeliveryWizardStep.TEMPERATURE -> "Control Térmico"
    DeliveryWizardStep.LABEL_VALIDATION -> "Validación de Etiqueta"
    DeliveryWizardStep.LOCATION -> "Ubicación de Entrega"
    DeliveryWizardStep.EVIDENCE -> "Evidencia"
    DeliveryWizardStep.RECEIVER -> "Datos del Receptor"
    DeliveryWizardStep.SIGNATURE -> "Firma del Receptor"
    DeliveryWizardStep.SUMMARY -> "Resumen de Entrega"
}

/** One-line description printed under the progress track. */
fun DeliveryWizardStep.description(): String = when (this) {
    DeliveryWizardStep.PACKAGE_DATA -> "Datos, lote y caducidad del paquete"
    DeliveryWizardStep.TEMPERATURE -> "Verificación de cadena de frío en entrega"
    DeliveryWizardStep.LABEL_VALIDATION -> "Verificación física y trazabilidad documental"
    DeliveryWizardStep.LOCATION -> "Validación de geocerca y punto de entrega"
    DeliveryWizardStep.EVIDENCE -> "Captura de evidencia fotográfica y de video"
    DeliveryWizardStep.RECEIVER -> "Registro del receptor autorizado"
    DeliveryWizardStep.SIGNATURE -> "Firma digital del receptor"
    DeliveryWizardStep.SUMMARY -> "Confirmación final de la entrega"
}

// ---------------------------------------------------------------------------
// Progress stepper
// ---------------------------------------------------------------------------

/**
 * The eight-segment custody progress track.
 *
 * Segments behind and at the current step are filled; the current one carries a
 * slow secondary pulse so the operator can see the flow is still open. Segments
 * ahead stay neutral. The whole bar exposes a single accessibility description,
 * because eight separate empty boxes are noise to a screen reader.
 */
@Composable
fun CryoWizardStepper(
    step: DeliveryWizardStep,
    modifier: Modifier = Modifier
) {
    val pulse by rememberInfiniteTransition(label = "stepPulse").animateFloat(
        initialValue = 0.18f,
        targetValue = 0.50f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stepPulseAlpha"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(M3Primary)
            )
            Text(
                text = "Paso ${step.index} de ${DeliveryWizardStep.COUNT}: ${step.stepperLabel()}"
                    .uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = M3Secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${step.index} de ${DeliveryWizardStep.COUNT} (${DeliveryWizardStep.progressLabel(step)})",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = M3OnSurfaceVariant
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .semantics {
                    contentDescription = "Progreso de la entrega"
                    progressBarRangeInfo = ProgressBarRangeInfo(
                        current = step.index.toFloat(),
                        range = 0f..DeliveryWizardStep.COUNT.toFloat()
                    )
                },
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DeliveryWizardStep.entries.forEach { entry ->
                val reached = entry.index <= step.index
                val container = if (reached) M3Primary else M3SurfaceContainerHighest
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(container)
                ) {
                    if (entry.index == step.index && !step.isLast) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight()
                                .background(M3SecondaryFixed.copy(alpha = pulse))
                        )
                    }
                }
            }
        }

        Text(
            text = step.description(),
            style = MaterialTheme.typography.bodyMedium,
            color = M3OnSurfaceVariant
        )
    }
}
// ---------------------------------------------------------------------------
// Reference chips
// ---------------------------------------------------------------------------

/** One pill of the reference chip row beneath the stepper. */
data class CryoChipSpec(
    val text: String,
    val iconRes: Int,
    val container: Color,
    val content: Color,
    val iconTint: Color,
    val monospace: Boolean = false,
    val bold: Boolean = false
)

/** Horizontally scrollable pill row that carries the package's identifiers. */
@Composable
fun CryoWizardChipRow(
    chips: List<CryoChipSpec>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        chips.forEach { chip ->
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(chip.container)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = painterResource(id = chip.iconRes),
                    contentDescription = null,
                    tint = chip.iconTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = chip.text,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = if (chip.monospace) FontFamily.Monospace else null,
                    fontWeight = if (chip.bold) FontWeight.Bold else FontWeight.Medium,
                    color = chip.content,
                    maxLines = 1
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Containers
// ---------------------------------------------------------------------------

/** `rounded-xl` = 12dp white container with the artboard's soft shadow. */
@Composable
fun CryoWizardCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = M3SurfaceContainerLowest,
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            content()
        }
    }
}

/** 40dp rounded icon tile that opens a card header. */
@Composable
fun CryoIconTile(
    iconRes: Int,
    tint: Color,
    container: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp,
    corner: Dp = 8.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(container),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Card header: icon tile, title, optional subtitle.
 *
 * The caller owns the width so the header can sit in a `Row` next to a trailing
 * chip without being forced to fill the row it shares.
 */
@Composable
fun CryoWizardCardHeader(
    iconRes: Int,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    iconTint: Color = M3Primary,
    iconContainer: Color = M3SurfaceContainer
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CryoIconTile(iconRes = iconRes, tint = iconTint, container = iconContainer)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = M3OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Bottom action bar
// ---------------------------------------------------------------------------

/** Emphasis of the secondary action; `DANGER` is the breach/incidence treatment. */
enum class CryoBarTone { NEUTRAL, DANGER }

/**
 * The fixed bottom action row every step shares.
 *
 * The primary action is the only way a step advances, so it also carries the
 * step's readiness: a disabled primary is the visual half of every blocking
 * condition the exam defines (temperature out of range, incomplete checklist).
 *
 * The primary glyph trails its label and defaults to the forward arrow, which is what a
 * step's primary always means. Screens outside the wizard pass their own glyph, because a
 * primary that opens a PDF should not promise to advance anywhere.
 */
@Composable
fun CryoWizardBottomBar(
    secondaryLabel: String,
    secondaryIconRes: Int,
    onSecondaryClick: () -> Unit,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    modifier: Modifier = Modifier,
    primaryEnabled: Boolean = true,
    secondaryTone: CryoBarTone = CryoBarTone.NEUTRAL,
    secondaryWeight: Float = 1f,
    primaryWeight: Float = 2f,
    secondaryHeight: Dp = 52.dp,
    primaryHeight: Dp = 56.dp,
    primaryIconRes: Int = R.drawable.ic_arrow_forward
) {
    val secondaryContainer = when (secondaryTone) {
        CryoBarTone.NEUTRAL -> M3SurfaceContainer
        CryoBarTone.DANGER -> M3ErrorContainer
    }
    val secondaryContent = when (secondaryTone) {
        CryoBarTone.NEUTRAL -> M3Primary
        CryoBarTone.DANGER -> M3Error
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = M3Surface,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BarButton(
                label = secondaryLabel,
                iconRes = secondaryIconRes,
                container = secondaryContainer,
                content = secondaryContent,
                height = secondaryHeight,
                enabled = true,
                leadingIcon = true,
                onClick = onSecondaryClick,
                modifier = Modifier.weight(secondaryWeight)
            )
            BarButton(
                label = primaryLabel,
                iconRes = primaryIconRes,
                container = if (primaryEnabled) M3PrimaryContainer else M3SurfaceContainerHighest,
                content = if (primaryEnabled) M3OnPrimary else M3OnSurfaceVariant.copy(alpha = 0.5f),
                height = primaryHeight,
                enabled = primaryEnabled,
                leadingIcon = false,
                onClick = onPrimaryClick,
                modifier = Modifier.weight(primaryWeight)
            )
        }
    }
}

@Composable
private fun BarButton(
    label: String,
    iconRes: Int,
    container: Color,
    content: Color,
    height: Dp,
    enabled: Boolean,
    leadingIcon: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .background(container)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingIcon) {
            BarGlyph(iconRes = iconRes, tint = content)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp)
        )
        if (!leadingIcon) {
            BarGlyph(iconRes = iconRes, tint = content)
        }
    }
}

@Composable
private fun BarGlyph(iconRes: Int, tint: Color) {
    Icon(
        painter = painterResource(id = iconRes),
        contentDescription = null,
        tint = tint,
        modifier = Modifier.size(20.dp)
    )
}

// ---------------------------------------------------------------------------
// Step frame
// ---------------------------------------------------------------------------

/**
 * Escape hatch offered by the wizard chrome: abandoning the delivery in progress.
 *
 * The wizard is one navigation destination whose steps each render their own frame, so a
 * host-level action has to reach every step's header. Threading it through each step's
 * signature would add a parameter no step uses itself, so the host provides it here and
 * the shared frame reads it. A `null` — the default outside the wizard — draws no trailing
 * action at all.
 */
val LocalWizardExit: ProvidableCompositionLocal<(() -> Unit)?> =
    staticCompositionLocalOf { null }

/**
 * Page frame shared by every wizard step: the custody header, the progress
 * stepper, the package reference chips and the step's own action bar around a
 * single scrollable body.
 *
 * Each step supplies its own bar because the primary action changes meaning
 * between steps — "Siguiente" on a healthy reading, "Reportar incidencia" on a
 * temperature breach, "Reinspeccionar" on the label checklist — and the wizard is
 * one destination, so no navigation graph can carry that decision for it.
 *
 * @param chips reference pills shown under the stepper; empty on step 1, which
 *   prints the package identifiers inside its own card instead.
 * @param bar the step's bottom action row, rendered outside the scroll so it
 *   stays reachable no matter how long the body is.
 */
@Composable
fun DeliveryStepScaffold(
    step: DeliveryWizardStep,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    chips: List<CryoChipSpec> = emptyList(),
    bar: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    // Offered by the host on every step, so an operator stopped by a failed rule
    // can leave the delivery in one tap instead of walking the protocol backwards.
    val exitAction = LocalWizardExit.current
    val headerTrailing: (@Composable RowScope.() -> Unit)? = if (exitAction == null) {
        null
    } else {
        {
            CryoHeaderAction(
                iconRes = R.drawable.ic_close,
                contentDescription = "Volver al panel principal",
                onClick = exitAction
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(M3Surface)
    ) {
        CryoScreenHeader(
            title = step.title(),
            onLeadingClick = onBack,
            leadingIconRes = R.drawable.ic_arrow_back,
            eyebrow = "Paso ${step.index} de ${DeliveryWizardStep.COUNT}",
            trailing = headerTrailing
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CryoWizardStepper(step = step)
            if (chips.isNotEmpty()) {
                CryoWizardChipRow(chips = chips)
            }
            content()
        }

        bar()
    }
}

