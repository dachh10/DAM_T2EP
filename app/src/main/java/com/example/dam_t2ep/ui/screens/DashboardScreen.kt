package com.example.dam_t2ep.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dam_t2ep.App
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ViewModelFactory
import com.example.dam_t2ep.domain.model.ExpirationStatus
import com.example.dam_t2ep.domain.model.PackageStatus
import com.example.dam_t2ep.ui.components.CryoErrorDialog
import com.example.dam_t2ep.ui.components.CryoBottomNav
import com.example.dam_t2ep.ui.components.CryoNavTab
import com.example.dam_t2ep.ui.components.CryoTopAppBar
import com.example.dam_t2ep.ui.components.CryoScanFab
import com.example.dam_t2ep.ui.screens.dashboard.CategoryFilterChip
import com.example.dam_t2ep.ui.screens.dashboard.DashboardFilters
import com.example.dam_t2ep.ui.screens.dashboard.EmptyPackagesState
import com.example.dam_t2ep.ui.screens.dashboard.PackageListCard
import com.example.dam_t2ep.ui.screens.dashboard.RouteCompletedState
import com.example.dam_t2ep.ui.screens.dashboard.RouteOfflineBanner
import com.example.dam_t2ep.ui.screens.dashboard.RouteSummaryCounters
import com.example.dam_t2ep.ui.screens.dashboard.StatusFilterChip
import com.example.dam_t2ep.ui.viewmodel.PackageViewModel
import com.example.dam_t2ep.ui.viewmodel.SessionViewModel
import com.example.dam_t2ep.util.rememberIsOnline


/**
 * Route start / assigned inventory.
 *
 * Rebuilt 1:1 from the `CryoCustody - Mis entregas` artboards. The canonical
 * artboard supplies the anatomy; the offline, no-results and route-completed
 * boards supply states of that same anatomy rather than screens of their own.
 *
 * Two deliberate data substitutions, because the domain has no sensor readings:
 * the telemetry cell states the package's permitted range instead of a live
 * temperature, and the red treatment is reserved for genuinely cryogenic chains
 * (`tempMax <= 0`) rather than a fabricated excursion.
 */
@Composable
fun DashboardScreen(
    onPackageClick: (String) -> Unit,
    onOpenRecord: (Long) -> Unit,
    onScanClick: () -> Unit,
    onReportsClick: () -> Unit,
    onAboutClick: () -> Unit,

) {
    val context = LocalContext.current
    val app = context.applicationContext as App

    val packageFactory = ViewModelFactory {
        PackageViewModel(
            packageRepository = app.container.packageRepository,
            deliveryRepository = app.container.deliveryRepository,
            validateTemperature = app.container.validateTemperature,
            validateExpiration = app.container.validateExpiration
        )
    }
    val sessionFactory = ViewModelFactory {
        SessionViewModel(
            operatorRepository = app.container.operatorRepository,
            operatorId = app.container.currentOperatorId
        )
    }
    val viewModel: PackageViewModel = viewModel(factory = packageFactory)
    val sessionViewModel: SessionViewModel = viewModel(factory = sessionFactory)

    val uiState by viewModel.uiState.collectAsState()
    val session by sessionViewModel.uiState.collectAsState()
    val isOnline = rememberIsOnline()
    val nowMillis = remember { System.currentTimeMillis() }

    // --- Counters, counted from what is actually loaded ---------------------
    val pendingCount = uiState.packages.count { it.status == PackageStatus.PENDIENTE }
    val deliveredCount = uiState.packages.count { it.status == PackageStatus.ENTREGADO }
    val expiringCount = uiState.packages.count {
        uiState.expirationStatuses[it.id] == ExpirationStatus.PROXIMO_A_CADUCAR
    }
    val expiredCount = uiState.packages.count {
        uiState.expirationStatuses[it.id] == ExpirationStatus.CADUCADO
    }

    // The highlight is derived from the filter state, so a row can never show a chip as
    // selected while the list is filtered by something else.
    val selectedStatusChip = when (uiState.filter) {
        PackageFilter.PENDING -> StatusFilterChip.PENDIENTES
        PackageFilter.DELIVERED -> StatusFilterChip.ENTREGADAS
        else -> StatusFilterChip.TODOS
    }
    val selectedCategoryChip = CategoryFilterChip.entries.firstOrNull {
        it.category == uiState.selectedCategory
    } ?: CategoryFilterChip.TODAS

    // Badges count what each chip selects across the whole loaded inventory, not what
    // survived the other dimensions, so "Entregadas 3" always means three delivered
    // packages. The exact size of the current result is stated above the list instead.
    val activeStatusCount = when (selectedStatusChip) {
        StatusFilterChip.TODOS -> uiState.packages.size
        StatusFilterChip.PENDIENTES -> pendingCount
        StatusFilterChip.ENTREGADAS -> deliveredCount
    }
    val activeCategoryCount = selectedCategoryChip.category?.let { selected ->
        uiState.packages.count { it.category == selected }
    } ?: uiState.packages.size
    val controlledCount = uiState.packages.count { it.isControlled }

    val allDelivered = uiState.packages.isNotEmpty() &&
        uiState.packages.all { it.status == PackageStatus.ENTREGADO }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CryoTopAppBar(
                subtitle = "Mis entregas",
                operatorName = session.operator?.fullName ?: "Operador"
            )

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 200.dp)
            ) {
                item {
                    RouteSubheader(
                        operatorName = session.operator?.fullName ?: "Operador",
                        isOnline = isOnline
                    )
                }

                if (!isOnline) {
                    item {
                        RouteOfflineBanner(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                }

                item {
                    RouteSummaryCounters(
                        pendingCount = pendingCount,
                        expiringCount = expiringCount,
                        expiredCount = expiredCount,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                item {
                    DashboardFilters(
                        selectedStatus = selectedStatusChip,
                        selectedCategory = selectedCategoryChip,
                        controlledOnly = uiState.controlledOnly,
                        statusCount = activeStatusCount,
                        categoryCount = activeCategoryCount,
                        controlledCount = controlledCount,
                        onStatusSelect = { chip -> viewModel.setStatusFilter(chip.filter) },
                        onCategorySelect = { chip -> viewModel.setCategoryFilter(chip.category) },
                        onControlledChange = { enabled -> viewModel.setControlledOnly(enabled) },
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Cargas asignadas hoy",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = shipmentsLabel(uiState.filteredPackages.size),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                when {
                    uiState.packages.isEmpty() -> item {
                        EmptyPackagesState(
                            onResetFilters = { viewModel.clearFilters() },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    allDelivered -> item {
                        RouteCompletedState(
                            deliveredCount = uiState.packages.size,
                            onOpenReports = onReportsClick,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    uiState.filteredPackages.isEmpty() -> item {
                        EmptyPackagesState(
                            onResetFilters = { viewModel.clearFilters() },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    else -> items(
                        items = uiState.filteredPackages,
                        key = { it.id }
                    ) { pkg ->
                        val record = uiState.deliveries[pkg.id]
                        PackageListCard(
                            pkg = pkg,
                            expirationStatus = uiState.expirationStatuses[pkg.id],
                            nowMillis = nowMillis,
                            onClick = { onPackageClick(pkg.id) },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            deliveredAt = record?.deliveredAt,
                            onOpenRecord = record?.let { stored ->
                                { onOpenRecord(stored.id) }
                            }
                        )
                    }
                }
            }
        }

        CryoScanFab(
            text = "+ Escanear paquete",
            onClick = onScanClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 96.dp)
        )

        CryoBottomNav(
            selected = CryoNavTab.HOME,
            onSelect = { tab ->
                when (tab) {
                    CryoNavTab.HOME -> Unit
                    CryoNavTab.REPORTS -> onReportsClick()
                    CryoNavTab.ABOUT -> onAboutClick()
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        uiState.error?.let { error ->
            CryoErrorDialog(
                title = "Algo salió mal",
                message = error,
                note = "Registro local seguro",
                confirmLabel = "Reintentar",
                dismissLabel = "Cancelar",
                onConfirm = {
                    viewModel.clearError()
                    viewModel.refreshPackages()
                },
                onDismiss = { viewModel.clearError() }
            )
        }
    }
}

private fun shipmentsLabel(count: Int): String =
    if (count == 1) "1 envío en lista" else "$count envíos en lista"

@Composable
private fun RouteSubheader(
    operatorName: String,
    isOnline: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_local_shipping),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Mis entregas",
                style = MaterialTheme.typography.headlineSmall
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                )
                Text(
                    text = if (isOnline) {
                        "Ruta activa • Zona Metropolitana Norte"
                    } else {
                        "Ruta activa • Modo local"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

