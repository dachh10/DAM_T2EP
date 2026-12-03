package com.example.dam_t2ep.ui.screens.delivery

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dam_t2ep.App
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ViewModelFactory
import com.example.dam_t2ep.domain.model.IncidentReason
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.ui.components.CryoScreenHeader
import com.example.dam_t2ep.ui.screens.dashboard.formatTemperature
import com.example.dam_t2ep.ui.theme.M3Error
import com.example.dam_t2ep.ui.theme.M3Surface
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerLowest
import com.example.dam_t2ep.ui.viewmodel.DeliveryViewModel
import com.example.dam_t2ep.ui.viewmodel.DeliveryWizardStep

/**
 * Host of the eight-step custody wizard.
 *
 * The whole flow is a single destination: the current step lives in
 * [DeliveryViewModel], so the package loads once and the Android back gesture walks
 * the steps backwards instead of dropping the operator out of a delivery they are
 * halfway through. Eight nested routes would reload the package at every step.
 *
 * Step 8 now registers the delivery itself, so the wizard owns the whole protocol from the
 * scanned package to the stored record.
 *
 * @param onDeliveryRecorded leaves the wizard once the delivery is stored, carrying the id of
 *   the row that was written so the confirmation can read that record back. It is the only way
 *   out that is not an abandonment, so it is not offered as an escape hatch: the operator gets
 *   there by confirming, never by backing out.
 * @param onExitToDashboard abandons the delivery and returns to the route start.
 *   Offered from the header of every step, so an operator facing a failed rule does
 *   not have to walk the protocol backwards one step at a time to leave it.
 */
@Composable
fun DeliveryWizardScreen(
    packageId: String,
    onBack: () -> Unit,
    onDeliveryRecorded: (Long) -> Unit,
    onExitToDashboard: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as App
    val factory = ViewModelFactory {
        DeliveryViewModel(
            deliveryRepository = app.container.deliveryRepository,
            incidentRepository = app.container.incidentRepository,
            packageRepository = app.container.packageRepository,
            destinationRepository = app.container.destinationRepository,
            evidenceRepository = app.container.evidenceRepository,
            operatorRepository = app.container.operatorRepository,
            validateTemperature = app.container.validateTemperature,
            validateExpiration = app.container.validateExpiration,
            validateGps = app.container.validateGps
        )
    }
    val viewModel: DeliveryViewModel = viewModel(factory = factory)
    val uiState by viewModel.uiState.collectAsState()

    val operatorId = app.container.currentOperatorId ?: 0L
    val step = uiState.step

    LaunchedEffect(packageId) {
        viewModel.loadPackage(packageId, operatorId)
    }

    var showInstructions by remember { mutableStateOf(false) }
    var showExitDialog by remember { mutableStateOf(false) }

    val pkg = uiState.packageData

    // One back action for both the header and the system gesture: walk the protocol
    // backwards, and only leave the delivery from the first step.
    val onStepBack = {
        if (step.isFirst) onBack() else viewModel.previousStep()
    }
    BackHandler(onBack = onStepBack)

    if (showInstructions && pkg != null) {
        InstructionsDialog(pkg = pkg, onDismiss = { showInstructions = false })
    }

    // Leaving mid-protocol discards everything the operator has entered, so the escape
    // hatch confirms before it navigates instead of dropping the delivery on a stray tap.
    if (showExitDialog) {
        ExitWizardDialog(
            onDismiss = { showExitDialog = false },
            onConfirm = {
                showExitDialog = false
                onExitToDashboard()
            }
        )
    }

    if (pkg == null) {
        WizardLoadingFrame(message = uiState.error, onBack = onBack)
        return
    }

    val onHelp = { showInstructions = true }

    // The write is the one moment the operator must not walk away from: the record is going
    // in, and there is no UI that could recover a half-written delivery.
    if (uiState.isSubmitting) {
        SavingDeliveryOverlay()
    }

    // The delivery is stored, so the wizard has nothing left to say. Navigated by hand rather
    // than with a popBackStack, because the wizard can be entered from the scanner.
    //
    // Keyed on the id as well as the flag: `submitted` without an id would open the
    // confirmation on a record that cannot be read, and the confirmation's whole job is to
    // show what was written.
    LaunchedEffect(uiState.submitted, uiState.lastDeliveryId) {
        val deliveryId = uiState.lastDeliveryId
        if (uiState.submitted && deliveryId != null) onDeliveryRecorded(deliveryId)
    }

    CompositionLocalProvider(LocalWizardExit provides { showExitDialog = true }) {
        when (step) {
            DeliveryWizardStep.PACKAGE_DATA -> StepPackageData(
                pkg = pkg,
                destination = uiState.destination,
                expirationStatus = uiState.expirationStatus,
                onBack = onStepBack,
                onHelp = onHelp,
                onNext = viewModel::nextStep,
                onCopyTracking = { copyToClipboard(context, pkg.tracking) }
            )

            DeliveryWizardStep.TEMPERATURE -> TemperatureStep(
                pkg = pkg,
                input = uiState.temperatureInput,
                reading = uiState.registeredTemp,
                onInputChange = viewModel::setTemperatureInput,
                onAdjust = viewModel::adjustTemperature,
                onBack = onStepBack,
                onHelp = onHelp,
                onReportIncident = {
                    viewModel.registerIncident(
                        packageId = pkg.id,
                        operatorId = operatorId,
                        reason = IncidentReason.TEMP_FUERA_RANGO,
                        detail = excursionDetail(pkg = pkg, reading = uiState.registeredTemp)
                    )
                },
                onNext = viewModel::nextStep
            )

            DeliveryWizardStep.LABEL_VALIDATION -> LabelValidationStep(
                pkg = pkg,
                expirationStatus = uiState.expirationStatus,
                checks = uiState.labelChecks,
                onToggle = viewModel::toggleLabelCheck,
                onReset = viewModel::clearLabelChecks,
                onBack = onStepBack,
                onHelp = onHelp,
                onNext = viewModel::nextStep
            )

            DeliveryWizardStep.LOCATION -> LocationStep(
                pkg = pkg,
                destination = uiState.destination,
                locationState = uiState.locationState,
                fix = uiState.gpsFix,
                distanceMeters = uiState.gpsDistance,
                insideGeofence = uiState.locationInsideGeofence,
                onBack = onStepBack,
                onSearchStarted = viewModel::beginLocationSearch,
                onFix = viewModel::reportLocationFix,
                onUnavailable = viewModel::reportLocationUnavailable,
                onNext = viewModel::nextStep
            )

            DeliveryWizardStep.EVIDENCE -> EvidenceStep(
                pkg = pkg,
                destination = uiState.destination,
                photoPaths = uiState.photoPaths,
                videoPath = uiState.videoPath,
                videoDurationMs = uiState.videoDurationMs,
                requirementsMet = uiState.evidenceRequirementsMet,
                onPhotoCaptured = viewModel::setPhoto,
                onPhotoRemoved = viewModel::removePhoto,
                onVideoRecorded = viewModel::setVideo,
                onClearVideo = viewModel::clearVideo,
                onBack = onStepBack,
                onHelp = onHelp,
                onNext = viewModel::nextStep
            )

            DeliveryWizardStep.RECEIVER -> ReceiverStep(
                pkg = pkg,
                destination = uiState.destination,
                receiverName = uiState.receiverName,
                receiverRole = uiState.receiverRole,
                receiverInstitution = uiState.receiverInstitution,
                receiverIdDoc = uiState.receiverIdDoc,
                dataComplete = uiState.receiverDataComplete,
                onNameChange = viewModel::setReceiverName,
                onRoleChange = viewModel::setReceiverRole,
                onIdDocChange = viewModel::setReceiverIdDoc,
                onBack = onStepBack,
                onHelp = onHelp,
                onNext = viewModel::nextStep
            )

            DeliveryWizardStep.SIGNATURE -> SignatureStep(
                pkg = pkg,
                destination = uiState.destination,
                receiverName = uiState.receiverName,
                receiverRole = uiState.receiverRole,
                receiverIdDoc = uiState.receiverIdDoc,
                signaturePath = uiState.signaturePath,
                onSignatureSaved = viewModel::setSignature,
                onSignatureCleared = viewModel::clearSignature,
                onBack = onStepBack,
                onHelp = onHelp,
                onNext = viewModel::nextStep
            )

            DeliveryWizardStep.SUMMARY -> SummaryStep(
                pkg = pkg,
                destination = uiState.destination,
                // The verdicts come from the ViewModel and not from this screen, so the summary
                // cannot claim something the steps would still refuse.
                checks = viewModel.summaryChecks(),
                registeredTemp = uiState.registeredTemp,
                expirationStatus = uiState.expirationStatus,
                labelChecksDone = uiState.labelChecks.size,
                gpsFix = uiState.gpsFix,
                gpsDistance = uiState.gpsDistance,
                filledSlots = uiState.photoPaths.keys,
                hasVideo = !uiState.videoPath.isNullOrBlank(),
                receiverName = uiState.receiverName,
                receiverRole = uiState.receiverRole,
                receiverIdDoc = uiState.receiverIdDoc,
                signaturePath = uiState.signaturePath,
                errorMessage = uiState.error,
                onResolve = viewModel::goToStep,
                onBack = onStepBack,
                onHelp = onHelp,
                onSubmit = viewModel::submitConfirmedDelivery
            )
        }
    }
}

/** Describes an excursion using the package's own permitted window. */
private fun excursionDetail(pkg: MedicalPackage, reading: Double?): String? {
    if (reading == null) return null
    return "Lectura ${formatTemperature(reading)} °C. Rango permitido: " +
        "${formatTemperature(pkg.tempMin)} °C – ${formatTemperature(pkg.tempMax)} °C."
}

/**
 * The package's special handling instructions.
 *
 * Reached from the "Ayuda" action on steps 1 to 3, which is what satisfies the
 * exam's `[? Instrucciones]` requirement before step 4 onwards is built.
 */
@Composable
private fun InstructionsDialog(pkg: MedicalPackage, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Entendido")
            }
        },
        title = { Text(text = "Instrucciones especiales") },
        text = {
            Text(
                text = pkg.specialInstructions
                    ?: "Este paquete no tiene instrucciones especiales registradas.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    )
}

/**
 * Confirmation before abandoning the delivery.
 *
 * Leaving drops every reading, confirmation and fix the wizard is holding, so the
 * operator gets to cancel a stray tap. It sits beside [InstructionsDialog] because both
 * are wizard-level notices rather than step bodies.
 */
@Composable
private fun ExitWizardDialog(onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "¿Salir de la entrega?") },
        text = {
            Text(
                text = "Se perderá el avance de esta entrega y volverás al panel " +
                    "principal. ¿Deseas continuar?",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(text = "Salir")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Cancelar")
            }
        }
    )
}

/**
 * The one modal in the wizard the operator cannot dismiss.
 *
 * It covers a write that is already in flight, so a cancel would only hide a record that is
 * going to land either way; tap-outside and back are disabled for the same reason. The
 * artboard behind this frame also advertises a local hash seal and a chain-of-custody sync -
 * neither exists, so the footnote states the only thing that is true: the record and its
 * evidence are being written to this device.
 */
@Composable
private fun SavingDeliveryOverlay() {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = M3SurfaceContainerLowest
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_security),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = "Guardando entrega…",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "No cierres la aplicación.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                    Text(
                        text = "Registrando la entrega y su evidencia en el dispositivo",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Frame shown while the package loads, or when the load failed. */
@Composable
private fun WizardLoadingFrame(message: String?, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(M3Surface)
    ) {
        CryoScreenHeader(
            title = "Entrega",
            onLeadingClick = onBack,
            leadingIconRes = R.drawable.ic_arrow_back
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            if (message == null) {
                CircularProgressIndicator()
            } else {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = M3Error,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
            }
        }
    }
}

/**
 * Copies the tracking number using the platform clipboard.
 *
 * Deliberately not Compose's `LocalClipboardManager`: it is deprecated in the
 * Compose version this project builds against.
 */
private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("Número de seguimiento", text))
}
