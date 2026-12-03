package com.example.dam_t2ep.ui.screens.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dam_t2ep.App
import com.example.dam_t2ep.ViewModelFactory
import com.example.dam_t2ep.ui.components.CryoBottomNav
import com.example.dam_t2ep.ui.components.CryoErrorDialog
import com.example.dam_t2ep.ui.components.CryoNavTab
import com.example.dam_t2ep.ui.components.CryoTopAppBar
import com.example.dam_t2ep.ui.theme.CryoSpacing
import com.example.dam_t2ep.ui.theme.M3Surface
import com.example.dam_t2ep.ui.viewmodel.ReportsViewModel
import com.example.dam_t2ep.ui.viewmodel.SessionViewModel
import com.example.dam_t2ep.util.FileOpener

/**
 * "Reportes de entrega": the six consolidation criteria over the stored deliveries, and the
 * document written for the chosen scope.
 *
 * The screen owns only wiring. Which deliveries a criterion covers, whether the document may be
 * produced, and where it is written all belong to [ReportsViewModel]; this file decides how they
 * look and when the written file is opened.
 *
 * The operator shown in the top app bar comes from [SessionViewModel] rather than from the reports
 * state: the identity of the signed-in operator is a session concern, and reading it twice would be
 * reading two different things.
 *
 * @param onSelectTab switches to another top-level destination through the bottom navigation bar.
 * @param onOpenActa opens the stored acta of one included delivery in the record screen. The
 *   generated PDF for a scope is a different document: it carries the listing plus the full acta
 *   of every included delivery, so all six criteria print GPS, evidences and the signature.
 */
@Composable
fun ReportsScreen(
    onSelectTab: (CryoNavTab) -> Unit,
    onOpenActa: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as App

    val reportsFactory = ViewModelFactory {
        ReportsViewModel(
            deliveryRepository = app.container.deliveryRepository,
            packageRepository = app.container.packageRepository,
            destinationRepository = app.container.destinationRepository,
            operatorRepository = app.container.operatorRepository,
            evidenceRepository = app.container.evidenceRepository,
            incidentRepository = app.container.incidentRepository,
            operatorId = app.container.currentOperatorId
        )
    }
    val sessionFactory = ViewModelFactory {
        SessionViewModel(
            operatorRepository = app.container.operatorRepository,
            operatorId = app.container.currentOperatorId
        )
    }

    val viewModel: ReportsViewModel = viewModel(factory = reportsFactory)
    val sessionViewModel: SessionViewModel = viewModel(factory = sessionFactory)

    val uiState by viewModel.uiState.collectAsState()
    val session by sessionViewModel.uiState.collectAsState()

    val operatorName = session.operator?.fullName ?: "Operador"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(M3Surface)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CryoTopAppBar(
                subtitle = "Reportes de entrega",
                operatorName = operatorName
            )

            if (uiState.isLoading) {
                ReportsLoading(modifier = Modifier.weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = CryoSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CryoSpacing.md)
                ) {
                    item(key = "scope") {
                        ScopeSection(
                            selected = uiState.type,
                            onSelect = viewModel::selectType
                        )
                    }

                    item(key = "parameters") {
                        ScopeParameters(
                            type = uiState.type,
                            scopeLabel = uiState.scopeLabel,
                            traceables = uiState.traceables,
                            selectedPackageId = uiState.selectedPackageId,
                            onSelectTraceable = viewModel::selectTraceable
                        )
                    }

                    item(key = "included") {
                        IncludedSectionHeader(
                            rowCount = uiState.rows.size,
                            inRangeCount = uiState.rows.count { row -> row.tempInRange },
                            signatureCount = uiState.rows.count { row -> row.hasSignature },
                            onRefresh = viewModel::refresh
                        )
                    }

                    if (uiState.rows.isEmpty()) {
                        item(key = "empty") {
                            ReportsEmptyState(onReset = viewModel::resetScope)
                        }
                    } else {
                        items(
                            items = uiState.rows,
                            key = { row -> row.deliveryId }
                        ) { row ->
                            ReportRowCard(
                                row = row,
                                onOpenActa = { onOpenActa(row.deliveryId) },
                                modifier = Modifier.padding(horizontal = CryoSpacing.md)
                            )
                        }
                    }
                }
            }

            ReportsFooter(
                canGenerate = uiState.canGenerate,
                message = uiState.message,
                onGenerate = { viewModel.generate(context) }
            )

            CryoBottomNav(
                selected = CryoNavTab.REPORTS,
                onSelect = onSelectTab
            )
        }

        if (uiState.isGenerating) {
            GeneratingOverlay(rowCount = uiState.rows.size)
        }
    }

    // The written document is the modal's visibility: was a file produced for this scope, is the
    // modal up. Every exit - sharing it, opening it, closing it - consumes the reference, so the
    // file is actioned at most once and a rotation cannot bring the modal back with nothing behind
    // it.
    uiState.generatedFile?.let { document ->
        ReportGeneratedDialog(
            fileName = document.name,
            onShare = {
                FileOpener.sharePdf(context, document)
                viewModel.consumeGeneratedFile()
            },
            onOpen = {
                FileOpener.openPdf(context, document)
                viewModel.consumeGeneratedFile()
            },
            onClose = viewModel::consumeGeneratedFile
        )
    }

    uiState.error?.let { failure ->
        CryoErrorDialog(
            title = "No se pudo generar el reporte",
            message = failure,
            note = "Ninguna acta quedó alterada: el documento no llegó a escribirse.",
            confirmLabel = "Reintentar",
            dismissLabel = "Cerrar",
            onConfirm = { viewModel.generate(context) },
            onDismiss = viewModel::dismissError
        )
    }
}
