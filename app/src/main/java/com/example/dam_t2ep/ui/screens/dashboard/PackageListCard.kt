package com.example.dam_t2ep.ui.screens.dashboard

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.domain.model.ExpirationStatus
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.domain.model.PackageCategory
import com.example.dam_t2ep.domain.model.PackageStatus
import com.example.dam_t2ep.ui.components.CryoPillTone
import com.example.dam_t2ep.ui.components.CryoStatusPill
import com.example.dam_t2ep.ui.theme.AccentNormalContent
import com.example.dam_t2ep.ui.theme.AccentNormalDeep
import com.example.dam_t2ep.ui.theme.AccentNormalSolid
import com.example.dam_t2ep.ui.theme.AccentNormalSurface
import com.example.dam_t2ep.ui.theme.AccentWarningContent
import com.example.dam_t2ep.ui.theme.AccentWarningDeep
import com.example.dam_t2ep.ui.theme.AccentWarningDeepest
import com.example.dam_t2ep.ui.theme.AccentWarningDot
import com.example.dam_t2ep.ui.theme.AccentWarningSoft
import com.example.dam_t2ep.ui.theme.AccentWarningSurface
import com.example.dam_t2ep.ui.theme.StatusExpiredContainer
import com.example.dam_t2ep.ui.theme.StatusExpiredContent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/** Visual treatment of a route card. */
enum class PackageCardVariant {
    NORMAL,
    WARNING,
    CRYOGENIC,
    BLOCKED,
    DELIVERED
}

/**
 * A cryogenic chain is one whose permitted range never rises above 0 °C.
 *
 * This is the only condition in the real domain that legitimately earns the red
 * treatment. Sensor excursions are not modelled — [MedicalPackage] carries the
 * permitted range, never a live reading — so the high-alert card is driven by data
 * that actually exists instead of a fabricated reading.
 */
fun isCryogenic(pkg: MedicalPackage): Boolean = pkg.tempMax <= 0.0

/**
 * Resolves which treatment a package gets.
 *
 * Order matters, and the first check is the one that matters most: a delivered package
 * outranks every other state, because the delivery already happened and was signed for.
 * Letting an expiry rule win afterwards would stamp "Caducado · entrega inhabilitada" on
 * a handover that is already closed, which reads as a contradiction.
 *
 * After that: an expired package is always blocked and a cryogenic chain is always
 * highlighted, both before the softer "closing in on the deadline" case.
 */
fun packageCardVariant(
    pkg: MedicalPackage,
    expirationStatus: ExpirationStatus?
): PackageCardVariant = when {
    pkg.status == PackageStatus.ENTREGADO -> PackageCardVariant.DELIVERED
    expirationStatus == ExpirationStatus.CADUCADO -> PackageCardVariant.BLOCKED
    isCryogenic(pkg) -> PackageCardVariant.CRYOGENIC
    expirationStatus == ExpirationStatus.PROXIMO_A_CADUCAR -> PackageCardVariant.WARNING
    else -> PackageCardVariant.NORMAL
}

fun categoryLabel(category: PackageCategory): String = when (category) {
    PackageCategory.VACUNA -> "Vacuna"
    PackageCategory.ARM -> "Controlado ARM"
    PackageCategory.BIOLOGICO -> "Biológico"
    PackageCategory.FARMACO -> "Fármaco"
}

/**
 * Drawable of the category glyph.
 *
 * Public so the delivery wizard labels the package with the exact same glyph the
 * route card uses; a second mapping would drift the moment a category is added.
 */
@DrawableRes
fun categoryIcon(category: PackageCategory): Int = when (category) {
    PackageCategory.VACUNA -> R.drawable.ic_vaccines
    PackageCategory.ARM -> R.drawable.ic_science
    PackageCategory.BIOLOGICO -> R.drawable.ic_severe_cold
    PackageCategory.FARMACO -> R.drawable.ic_medication
}

/** `2 °C – 8 °C`, collapsing to a single value when both bounds are equal. */
fun temperatureRange(pkg: MedicalPackage): String {
    val min = formatTemperature(pkg.tempMin)
    val max = formatTemperature(pkg.tempMax)
    return if (min == max) "$min °C" else "$min °C – $max °C"
}

/**
 * `2`, `2.5`, `-74.2` — one decimal, trailing `.0` collapsed.
 *
 * Public because the delivery wizard must print a temperature exactly the way the
 * route card does; two formatters would silently disagree on the same reading.
 */
fun formatTemperature(value: Double): String {
    val rounded = Math.round(value * 10.0) / 10.0
    return if (rounded == Math.floor(rounded)) {
        rounded.toInt().toString()
    } else {
        String.format(Locale.getDefault(), "%.1f", rounded)
    }
}

private fun daysLabel(days: Long): String = if (days == 1L) "1 día" else "$days días"

/**
 * One assigned package, rendered in the treatment its real data earns.
 *
 * All four treatments share the artboard's anatomy — accent rail, tracking row with
 * status pill, tagged product block, two telemetry cells and a priority + action
 * footer. Only the semantics, colours and copy change per variant.
 */
/**
 * One assigned package, rendered in the treatment its real data earns.
 *
 * Every treatment shares the artboard's anatomy — accent rail, tracking row with status
 * pill, tagged product block, two telemetry cells and a priority + action footer. Only
 * the semantics, colours and copy change per variant.
 *
 * @param deliveredAt when the package was handed over. The delivered treatment states the
 *   fact with a real date instead of a bare badge.
 * @param onOpenRecord opens the stored record of an already delivered package. A delivery
 *   cannot be repeated, so the delivered card routes here instead of [onClick]; when this
 *   is null the card is left inert rather than quietly reopening the wizard.
 */
@Composable
fun PackageListCard(
    pkg: MedicalPackage,
    expirationStatus: ExpirationStatus?,
    nowMillis: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    deliveredAt: Long? = null,
    onOpenRecord: (() -> Unit)? = null
) {
    val variant = packageCardVariant(pkg, expirationStatus)
    val daysLeft = TimeUnit.MILLISECONDS.toDays(pkg.expirationDate - nowMillis)
    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    val deliveredFormatter = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
    val deliveredLabel = deliveredAt?.let { deliveredFormatter.format(Date(it)) }
    val style = cardStyle(
        variant = variant,
        pkg = pkg,
        daysLeft = daysLeft,
        deliveredLabel = deliveredLabel
    )
    val shape = RoundedCornerShape(16.dp)

    val cardAction: (() -> Unit)? = if (variant == PackageCardVariant.DELIVERED) {
        onOpenRecord
    } else {
        onClick
    }
    val actionEnabled = style.actionEnabled && cardAction != null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .alpha(style.alpha)
            .shadow(style.elevation, shape)
            .clip(shape)
            .background(style.container)
            .drawBehind {
                drawRect(color = style.accent, size = Size(style.accentWidth.toPx(), size.height))
            }
            .clickable(enabled = actionEnabled) { cardAction?.invoke() }
    ) {
        Column(
            modifier = Modifier.padding(start = 20.dp, top = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // --- Tracking, lot and status pill ------------------------------
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(style.iconBoxContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = categoryIcon(pkg.category)),
                            contentDescription = null,
                            tint = style.iconBoxContent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = pkg.tracking,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Lote: ${pkg.lot}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                CryoStatusPill(
                    text = style.pillText,
                    iconRes = style.pillIcon,
                    tone = style.pillTone
                )
            }

            // --- Tagged product block ---------------------------------------
            Column {
                Row(
                    modifier = Modifier.padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    style.tags.forEach { tag ->
                        CryoTag(tag = tag)
                    }
                }
                Text(
                    text = pkg.productName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 22.sp
                )
            }

            // --- Telemetry ---------------------------------------------------
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(style.gridContainer)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TelemetryCell(
                    iconRes = R.drawable.ic_device_thermostat,
                    iconTint = style.tempIconTint,
                    caption = "Rango permitido",
                    value = temperatureRange(pkg),
                    valueColor = style.tempValueColor,
                    sub = style.tempSub,
                    modifier = Modifier.weight(1f),
                    bounceIcon = style.gridIconBounce
                )
                TelemetryCell(
                    iconRes = style.expiryIcon,
                    iconTint = style.expiryIconTint,
                    caption = "Caducidad",
                    value = dateFormatter.format(Date(pkg.expirationDate)),
                    valueColor = style.expiryValueColor,
                    sub = style.expirySub,
                    modifier = Modifier.weight(1f)
                )
            }

            // --- Priority and action ------------------------------------------
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (style.usesLockGlyph) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_lock),
                            contentDescription = null,
                            tint = style.priorityColor,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        StatusDot(
                            color = style.dotColor,
                            pulse = style.dotPulse,
                            ping = style.dotPing
                        )
                    }
                    Text(
                        text = style.priorityText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = style.priorityColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                CardAction(
                    text = style.actionText,
                    iconRes = style.actionIcon,
                    container = style.actionContainer,
                    content = style.actionContent,
                    enabled = actionEnabled,
                    onClick = { cardAction?.invoke() }
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Styling
// ---------------------------------------------------------------------------

@Composable
private fun cardStyle(
    variant: PackageCardVariant,
    pkg: MedicalPackage,
    daysLeft: Long,
    deliveredLabel: String?
): CardStyle {
    val scheme = MaterialTheme.colorScheme
    val weakTagContainer = scheme.surfaceContainer
    val weakTagContent = scheme.onSurfaceVariant
    val categoryTag = CryoTagModel(
        text = categoryLabel(pkg.category),
        container = weakTagContainer,
        content = weakTagContent,
        strong = false
    )

    return when (variant) {
        // The handover is closed, so this treatment reports it and offers the only thing
        // that still makes sense: reading the stored record back. Nothing here refills
        // package data, which is what keeps a second delivery of the same package
        // unreachable from the inventory.
        PackageCardVariant.DELIVERED -> CardStyle(
            container = scheme.surfaceContainerLow,
            accent = AccentNormalSolid,
            accentWidth = 8.dp,
            elevation = 2.dp,
            alpha = 1f,
            iconBoxContainer = AccentNormalSurface,
            iconBoxContent = AccentNormalContent,
            tempIconTint = AccentNormalContent,
            tempValueColor = AccentNormalDeep,
            tempSub = "Validada en la entrega",
            expiryIcon = R.drawable.ic_verified,
            expiryIconTint = AccentNormalDeep,
            expiryValueColor = scheme.onSurface,
            expirySub = "Cadena de custodia cerrada",
            gridContainer = scheme.surfaceContainerLowest,
            gridIconBounce = false,
            dotColor = AccentNormalSolid,
            dotPulse = false,
            dotPing = false,
            usesLockGlyph = false,
            priorityText = deliveredLabel?.let { "Entregada el $it" } ?: "Entrega registrada",
            priorityColor = AccentNormalDeep,
            pillText = "Entregada",
            pillIcon = R.drawable.ic_verified_fill,
            pillTone = CryoPillTone.NORMAL,
            tags = listOf(
                CryoTagModel("Entregada", AccentNormalSurface, AccentNormalDeep, true),
                categoryTag
            ),
            actionText = "Ver acta de entrega",
            actionIcon = R.drawable.ic_receipt_long,
            actionContainer = scheme.surfaceContainerHigh,
            actionContent = scheme.primary,
            actionEnabled = true
        )

        PackageCardVariant.NORMAL -> CardStyle(
            container = scheme.surfaceContainerLowest,
            accent = AccentNormalSolid,
            accentWidth = 8.dp,
            elevation = 3.dp,
            alpha = 1f,
            iconBoxContainer = AccentNormalSurface,
            iconBoxContent = AccentNormalContent,
            tempIconTint = AccentNormalContent,
            tempValueColor = AccentNormalDeep,
            tempSub = "Se valida en la entrega",
            expiryIcon = R.drawable.ic_event_available,
            expiryIconTint = scheme.onSurfaceVariant,
            expiryValueColor = scheme.onSurface,
            expirySub = "Vigencia óptima",
            gridContainer = scheme.surfaceContainerLow,
            gridIconBounce = false,
            dotColor = AccentNormalSolid,
            dotPulse = false,
            dotPing = false,
            usesLockGlyph = false,
            priorityText = "Prioridad estándar",
            priorityColor = AccentNormalDeep,
            pillText = "Normal",
            pillIcon = R.drawable.ic_check_circle_fill,
            pillTone = CryoPillTone.NORMAL,
            tags = listOf(categoryTag),
            actionText = "Verificar entrega",
            actionIcon = R.drawable.ic_arrow_forward,
            actionContainer = scheme.primary,
            actionContent = scheme.onPrimary,
            actionEnabled = true
        )

        PackageCardVariant.WARNING -> CardStyle(
            container = scheme.surfaceContainerLowest,
            accent = AccentWarningDot,
            accentWidth = 8.dp,
            elevation = 3.dp,
            alpha = 1f,
            iconBoxContainer = AccentWarningSurface,
            iconBoxContent = AccentWarningContent,
            tempIconTint = scheme.primary,
            tempValueColor = scheme.onSurface,
            tempSub = "Se valida en la entrega",
            expiryIcon = R.drawable.ic_schedule,
            expiryIconTint = AccentWarningContent,
            expiryValueColor = AccentWarningDeep,
            expirySub = "Próximo a caducar",
            gridContainer = scheme.surfaceContainerLow,
            gridIconBounce = false,
            dotColor = AccentWarningDot,
            dotPulse = true,
            dotPing = false,
            usesLockGlyph = false,
            priorityText = if (pkg.isControlled) "Prioridad: alta rotación" else "Prioridad: caducidad próxima",
            priorityColor = AccentWarningDeep,
            pillText = "Caduca en ${daysLabel(daysLeft.coerceAtLeast(0))}",
            pillIcon = R.drawable.ic_warning_fill,
            pillTone = CryoPillTone.WARNING,
            tags = if (pkg.isControlled) {
                listOf(
                    categoryTag.copy(
                        container = AccentWarningSoft,
                        content = AccentWarningDeepest,
                        strong = true
                    ),
                    CryoTagModel("Doble testigo requerido", weakTagContainer, weakTagContent, false)
                )
            } else {
                listOf(categoryTag)
            },
            actionText = "Verificar firma",
            actionIcon = R.drawable.ic_verified_user,
            actionContainer = scheme.surfaceContainerHigh,
            actionContent = scheme.primary,
            actionEnabled = true
        )

        PackageCardVariant.CRYOGENIC -> CardStyle(
            container = scheme.surfaceContainerLowest,
            accent = scheme.error,
            accentWidth = 10.dp,
            elevation = 6.dp,
            alpha = 1f,
            iconBoxContainer = scheme.errorContainer,
            iconBoxContent = scheme.onErrorContainer,
            tempIconTint = scheme.error,
            tempValueColor = scheme.error,
            tempSub = "Refuerzo criogénico",
            expiryIcon = R.drawable.ic_event,
            expiryIconTint = scheme.error,
            expiryValueColor = scheme.error,
            expirySub = "Controles reforzados",
            gridContainer = scheme.errorContainer.copy(alpha = 0.4f),
            gridIconBounce = true,
            dotColor = scheme.error,
            dotPulse = false,
            dotPing = true,
            usesLockGlyph = false,
            priorityText = "Requiere control criogénico",
            priorityColor = scheme.error,
            pillText = "Cadena criogénica",
            pillIcon = R.drawable.ic_severe_cold_fill,
            pillTone = CryoPillTone.ALERT,
            tags = listOf(
                CryoTagModel("Cadena criogénica", scheme.errorContainer, scheme.error, true),
                categoryTag
            ),
            actionText = "Verificar custodia",
            actionIcon = R.drawable.ic_report_problem,
            actionContainer = scheme.error,
            actionContent = scheme.onError,
            actionEnabled = true
        )

        PackageCardVariant.BLOCKED -> CardStyle(
            container = scheme.surfaceContainerLow,
            accent = StatusExpiredContent,
            accentWidth = 10.dp,
            elevation = 3.dp,
            alpha = 0.95f,
            iconBoxContainer = StatusExpiredContainer,
            iconBoxContent = StatusExpiredContent,
            tempIconTint = scheme.onSurfaceVariant,
            tempValueColor = scheme.onSurface,
            tempSub = "Retenido",
            expiryIcon = R.drawable.ic_event_busy,
            expiryIconTint = StatusExpiredContent,
            expiryValueColor = StatusExpiredContent,
            expirySub = "Retenido para cuarentena",
            gridContainer = scheme.surfaceContainer,
            gridIconBounce = false,
            dotColor = StatusExpiredContent,
            dotPulse = false,
            dotPing = false,
            usesLockGlyph = true,
            priorityText = "Entrega inhabilitada",
            priorityColor = StatusExpiredContent,
            pillText = "Caducado",
            pillIcon = R.drawable.ic_cancel_fill,
            pillTone = CryoPillTone.BLOCKED,
            tags = listOf(
                CryoTagModel("Bloqueado por sistema", StatusExpiredContainer, StatusExpiredContent, true),
                categoryTag
            ),
            actionText = "Retención obligatoria",
            actionIcon = R.drawable.ic_do_not_disturb_on,
            actionContainer = scheme.surfaceContainerHighest,
            actionContent = scheme.onSurfaceVariant,
            actionEnabled = false
        )
    }
}

private data class CardStyle(
    val container: Color,
    val accent: Color,
    val accentWidth: Dp,
    val elevation: Dp,
    val alpha: Float,
    val iconBoxContainer: Color,
    val iconBoxContent: Color,
    val tempIconTint: Color,
    val tempValueColor: Color,
    val tempSub: String?,
    @param:DrawableRes val expiryIcon: Int,
    val expiryIconTint: Color,
    val expiryValueColor: Color,
    val expirySub: String?,
    val gridContainer: Color,
    val gridIconBounce: Boolean,
    val dotColor: Color,
    val dotPulse: Boolean,
    val dotPing: Boolean,
    val usesLockGlyph: Boolean,
    val priorityText: String,
    val priorityColor: Color,
    val pillText: String,
    @param:DrawableRes val pillIcon: Int,
    val pillTone: CryoPillTone,
    val tags: List<CryoTagModel>,
    val actionText: String,
    @param:DrawableRes val actionIcon: Int,
    val actionContainer: Color,
    val actionContent: Color,
    val actionEnabled: Boolean
)

private data class CryoTagModel(
    val text: String,
    val container: Color,
    val content: Color,
    val strong: Boolean
)

// ---------------------------------------------------------------------------
// Pieces
// ---------------------------------------------------------------------------

/** `px-2 py-0.5 rounded-md` qualification chip of the product block. */
@Composable
private fun CryoTag(tag: CryoTagModel) {
    Text(
        text = tag.text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = if (tag.strong) FontWeight.Bold else FontWeight.SemiBold,
        color = tag.content,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(tag.container)
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

/**
 * One half of the telemetry grid.
 *
 * The artboard labels this cell "Sensor actual" with a live reading. The domain has
 * no sensor field, so the cell states the package's real permitted range instead of
 * inventing a measurement.
 */
@Composable
private fun TelemetryCell(
    @DrawableRes iconRes: Int,
    iconTint: Color,
    caption: String,
    value: String,
    valueColor: Color,
    sub: String?,
    modifier: Modifier = Modifier,
    bounceIcon: Boolean = false
) {
    val bounceOffset = rememberTelemetryBounce(bounceIcon)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier
                .size(20.dp)
                .offset { IntOffset(0, bounceOffset.dp.roundToPx()) }
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (sub != null) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        lineHeight = 13.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Vertical oscillation of the cryogenic telemetry glyph.
 *
 * Returns 0 when disabled so the caller can apply its offset modifier
 * unconditionally instead of branching per variant.
 */
@Composable
private fun rememberTelemetryBounce(enabled: Boolean): Float {
    if (!enabled) return 0f
    val offset by rememberInfiniteTransition(label = "telemetryBounce").animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "telemetryBounceOffset"
    )
    return offset
}

/** 8dp status dot; `pulse` fades it, `ping` emits an expanding halo. */
@Composable
private fun StatusDot(
    color: Color,
    pulse: Boolean,
    ping: Boolean
) {
    val transition = rememberInfiniteTransition(label = "statusDot")
    val pulseAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "statusDotAlpha"
    )
    val pingProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400),
            repeatMode = RepeatMode.Restart
        ),
        label = "statusDotPing"
    )

    Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
        if (ping) {
            Box(
                modifier = Modifier
                    .size((8f + 8f * pingProgress).dp)
                    .alpha(1f - pingProgress)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Box(
            modifier = Modifier
                .size(8.dp)
                .alpha(if (pulse) pulseAlpha else 1f)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/** `h-10 px-4 rounded-full` footer action; label first, glyph trailing. */
@Composable
private fun CardAction(
    text: String,
    @DrawableRes iconRes: Int,
    container: Color,
    content: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(48.dp)
            .alpha(if (enabled) 1f else 0.8f)
            .clip(CircleShape)
            .background(container)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = content,
            maxLines = 1
        )
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(18.dp)
        )
    }
}
