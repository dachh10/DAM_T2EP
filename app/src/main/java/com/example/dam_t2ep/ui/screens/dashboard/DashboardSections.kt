package com.example.dam_t2ep.ui.screens.dashboard

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.domain.model.PackageCategory
import com.example.dam_t2ep.ui.screens.PackageFilter
import com.example.dam_t2ep.ui.theme.AccentNormalDeep
import com.example.dam_t2ep.ui.theme.AccentNormalSolid
import com.example.dam_t2ep.ui.theme.AccentNormalSurface
import com.example.dam_t2ep.ui.theme.AccentWarningContent
import com.example.dam_t2ep.ui.theme.AccentWarningDot
import com.example.dam_t2ep.ui.theme.AccentWarningSolid

/**
 * State dimension of the route inventory: what happened to the package.
 *
 * Deliberately separate from [CategoryFilterChip]. A state and a category answer different
 * questions, so choosing one must not clear the other.
 */
enum class StatusFilterChip(
    val label: String,
    val filter: PackageFilter,
    @param:DrawableRes val iconRes: Int
) {
    TODOS("Todos", PackageFilter.ALL, R.drawable.ic_check),
    PENDIENTES("Pendientes", PackageFilter.PENDING, R.drawable.ic_pending_actions),
    ENTREGADAS("Entregadas", PackageFilter.DELIVERED, R.drawable.ic_verified)
}

/**
 * Category dimension of the route inventory: what the package is.
 *
 * [TODAS] carries a null category because "every category" is the absence of a filter, not
 * a category of its own.
 */
enum class CategoryFilterChip(
    val label: String,
    val category: PackageCategory?
) {
    TODAS("Todas", null),
    VACUNAS("Vacunas", PackageCategory.VACUNA),
    ARM("ARM", PackageCategory.ARM),
    BIOLOGICOS("Biológicos", PackageCategory.BIOLOGICO),
    FARMACOS("Fármacos", PackageCategory.FARMACO)
}

@Composable
private fun statusChipIconTint(chip: StatusFilterChip): Color = when (chip) {
    StatusFilterChip.TODOS -> MaterialTheme.colorScheme.primary
    StatusFilterChip.PENDIENTES -> MaterialTheme.colorScheme.secondary
    StatusFilterChip.ENTREGADAS -> AccentNormalSolid
}

/**
 * Category glyph, reusing the single mapping the route cards already use.
 *
 * "Todas" has no category to draw, so it falls back to the generic check glyph rather
 * than inventing a second category-to-icon table that would drift from the cards.
 */
@DrawableRes
private fun categoryChipIcon(chip: CategoryFilterChip): Int =
    chip.category?.let { categoryIcon(it) } ?: R.drawable.ic_check

/**
 * The route inventory's filters: one row per dimension, plus the controlled flag.
 *
 * Three rows instead of the artboard's single chip row. The artboard packed a category, a
 * boolean flag and a state into one mutually exclusive list, which left combinations such
 * as "vacunas entregadas" unreachable: selecting a category silently cleared the state.
 * Giving each dimension its own row is what makes them compose.
 *
 * The count is shown only on the active chip of each dimension, matching the artboard.
 *
 * @param statusCount packages matching the selected state.
 * @param categoryCount packages in the selected category.
 * @param controlledCount packages matching the selected state and category that are also
 *   controlled, so the badge reports what the toggle actually contributes.
 */
@Composable
fun DashboardFilters(
    selectedStatus: StatusFilterChip,
    selectedCategory: CategoryFilterChip,
    controlledOnly: Boolean,
    statusCount: Int,
    categoryCount: Int,
    controlledCount: Int,
    onStatusSelect: (StatusFilterChip) -> Unit,
    onCategorySelect: (CategoryFilterChip) -> Unit,
    onControlledChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChipRow {
            StatusFilterChip.entries.forEach { chip ->
                FilterChip(
                    label = chip.label,
                    iconRes = chip.iconRes,
                    iconTint = statusChipIconTint(chip),
                    active = chip == selectedStatus,
                    count = if (chip == selectedStatus) statusCount else null,
                    onClick = { onStatusSelect(chip) }
                )
            }
        }
        FilterChipRow {
            CategoryFilterChip.entries.forEach { chip ->
                FilterChip(
                    label = chip.label,
                    iconRes = categoryChipIcon(chip),
                    iconTint = MaterialTheme.colorScheme.primary,
                    active = chip == selectedCategory,
                    count = if (chip == selectedCategory) categoryCount else null,
                    onClick = { onCategorySelect(chip) }
                )
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                label = "Controlados",
                iconRes = R.drawable.ic_lock,
                iconTint = AccentWarningSolid,
                active = controlledOnly,
                count = if (controlledOnly) controlledCount else null,
                onClick = { onControlledChange(!controlledOnly) }
            )
        }
    }
}

/**
 * One scrollable row of filter chips (`h-10` pills).
 *
 * Content padding is applied inside the row so the chips can scroll all the way to the
 * screen edges while the rest of the page keeps its 16dp gutter.
 */
@Composable
private fun FilterChipRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

/** One pill. [count] is null unless this chip is the active one of its dimension. */
@Composable
private fun FilterChip(
    label: String,
    @DrawableRes iconRes: Int,
    iconTint: Color,
    active: Boolean,
    count: Int?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(
                if (active) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = if (active) MaterialTheme.colorScheme.onPrimary else iconTint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1
        )
        if (active && count != null) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    lineHeight = 12.sp
                ),
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
    }
}

/**
 * The three summary counters above the list.
 *
 * Values are counted from the packages actually loaded, so an unseeded database
 * honestly shows zeros instead of the artboard's sample figures.
 */
@Composable
fun RouteSummaryCounters(
    pendingCount: Int,
    expiringCount: Int,
    expiredCount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CounterCard(
            label = "Pendientes",
            value = pendingCount,
            iconRes = R.drawable.ic_inventory_2,
            iconTint = MaterialTheme.colorScheme.primary,
            dotColor = MaterialTheme.colorScheme.primary,
            valueColor = MaterialTheme.colorScheme.primary,
            barColor = MaterialTheme.colorScheme.primary,
            dotPing = false,
            modifier = Modifier.weight(1f)
        )
        CounterCard(
            label = "Por caducar",
            value = expiringCount,
            iconRes = R.drawable.ic_warning,
            iconTint = AccentWarningSolid,
            dotColor = AccentWarningDot,
            valueColor = AccentWarningContent,
            barColor = AccentWarningDot,
            dotPing = false,
            modifier = Modifier.weight(1f)
        )
        CounterCard(
            label = "Caducados",
            value = expiredCount,
            iconRes = R.drawable.ic_status_expired,
            iconTint = MaterialTheme.colorScheme.error,
            dotColor = MaterialTheme.colorScheme.error,
            valueColor = MaterialTheme.colorScheme.error,
            barColor = MaterialTheme.colorScheme.error,
            dotPing = true,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CounterCard(
    label: String,
    value: Int,
    @DrawableRes iconRes: Int,
    iconTint: Color,
    dotColor: Color,
    valueColor: Color,
    barColor: Color,
    dotPing: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "counterDot")
    val pingProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400),
            repeatMode = RepeatMode.Restart
        ),
        label = "counterDotPing"
    )

    Box(
        modifier = modifier
            .shadow(2.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.weight(1f))
                Box(modifier = Modifier.size(10.dp), contentAlignment = Alignment.Center) {
                    if (dotPing) {
                        Box(
                            modifier = Modifier
                                .size((8f + 6f * pingProgress).dp)
                                .alpha(1f - pingProgress)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(4.dp)
                .background(barColor)
        )
    }
}

/**
 * Local-only notice shown while the device has no usable network.
 *
 * The artboard also carries an "N en cola" badge; the app has no outbound sync
 * queue, so the badge states the mode instead of a queue depth it cannot count.
 */
@Composable
fun RouteOfflineBanner(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_cloud_off_fill),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Sin conexión: trabajando en modo local",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Las capturas se guardan de forma segura en el dispositivo",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 2
            )
        }
        Text(
            text = "Modo local",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            maxLines = 1,
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/** Empty result state, shown when the active chip matches nothing. */
@Composable
fun EmptyPackagesState(
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_check_box_outline_blank),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "0 LOTES",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "No hay paquetes en esta categoría",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "No se encontraron bultos o medicamentos registrados bajo el filtro " +
                "seleccionado en este turno.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(onClick = onResetFilters) {
            Icon(
                painter = painterResource(id = R.drawable.ic_filter_alt_off),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Ver todos los paquetes")
        }
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_info),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = "Protocolo de recepción",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Antes de transferir la custodia confirma el rango térmico, " +
                        "la caducidad y la firma del receptor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Celebratory state shown once every assigned package has been handed over.
 *
 * The figures come from the loaded packages, not from the artboard's sample route.
 */
@Composable
fun RouteCompletedState(
    deliveredCount: Int,
    onOpenReports: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(AccentNormalSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_verified_fill),
                contentDescription = null,
                tint = AccentNormalDeep,
                modifier = Modifier.size(34.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "¡Todas las entregas completadas!",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Se transfirieron y validaron todos los bultos térmicos asignados a " +
                "esta ruta sin incidencias abiertas.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Resumen de cadena de custodia",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        CompletionFact(
            iconRes = R.drawable.ic_inventory_2,
            title = "$deliveredCount bultos entregados",
            detail = "Recepción confirmada con firma del receptor"
        )
        Spacer(modifier = Modifier.height(8.dp))
        CompletionFact(
            iconRes = R.drawable.ic_ac_unit,
            title = "Cadena de frío documentada",
            detail = "Rango verificado en cada transferencia"
        )
        Spacer(modifier = Modifier.height(8.dp))
        CompletionFact(
            iconRes = R.drawable.ic_lock,
            title = "Actas almacenadas localmente",
            detail = "Evidencia cifrada en el dispositivo"
        )
        Spacer(modifier = Modifier.height(20.dp))
        OutlinedButton(onClick = onOpenReports) {
            Icon(
                painter = painterResource(id = R.drawable.ic_assignment_turned_in),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "Ver reporte de auditoría")
        }
    }
}

@Composable
private fun CompletionFact(
    @DrawableRes iconRes: Int,
    title: String,
    detail: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
