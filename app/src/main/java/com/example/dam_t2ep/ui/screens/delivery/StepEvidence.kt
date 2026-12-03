package com.example.dam_t2ep.ui.screens.delivery

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.dam_t2ep.R
import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.ui.components.CryoPermissionDialog
import com.example.dam_t2ep.ui.theme.M3Error
import com.example.dam_t2ep.ui.theme.M3ErrorContainer
import com.example.dam_t2ep.ui.theme.M3OnErrorContainer
import com.example.dam_t2ep.ui.theme.M3OnSurfaceVariant
import com.example.dam_t2ep.ui.theme.M3OutlineVariant
import com.example.dam_t2ep.ui.theme.M3OnPrimary
import com.example.dam_t2ep.ui.theme.M3Primary
import com.example.dam_t2ep.ui.theme.M3PrimaryContainer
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
import com.example.dam_t2ep.ui.viewmodel.EvidenceSlot
import com.example.dam_t2ep.util.EvidenceStorage
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Step 5 — "Evidencia".
 *
 * Custody is transferred against a record of what was handed over: photographs of the
 * container and its label, plus a bounded video of the seals. What this step offers is
 * driven by the package itself, never by the screen — `requiresPhoto` and `requiresVideo`
 * decide whether a record is demanded or merely accepted, which is why the same layout
 * covers all four shapes the artboards draw.
 *
 * Both halves of the record live here: the numbered photographic slots the protocol names,
 * and the bounded video of the seals. The optional third slot is offered for anything the
 * operator wants to document beyond what is owed.
 *
 * Every figure printed here comes from the captured file — the duration, the resolution, the
 * size and every thumbnail are read back rather than asserted, so a device that records at a
 * lower quality never claims otherwise.
 *
 * The step never decides for itself whether it is finished: `requirementsMet` is the
 * ViewModel's verdict, passed in so the button and the gate can never disagree.
 *
 * @param photoPaths the photographs already captured, keyed by the slot holding them.
 * @param videoPath the recording already attached to this delivery, if any.
 * @param videoDurationMs the length measured for [videoPath] when it was recorded.
 * @param requirementsMet whether this package's evidence obligations are all satisfied.
 * @param onPhotoCaptured receives the slot and the path of a freshly captured photograph.
 * @param onPhotoRemoved receives the slot to empty behind a delete action.
 * @param onVideoRecorded receives the path and the measured length of a fresh recording.
 */
@Composable
fun EvidenceStep(
    pkg: MedicalPackage,
    destination: Destination?,
    photoPaths: Map<EvidenceSlot, String>,
    videoPath: String?,
    videoDurationMs: Long?,
    requirementsMet: Boolean,
    onPhotoCaptured: (slot: EvidenceSlot, path: String) -> Unit,
    onPhotoRemoved: (slot: EvidenceSlot) -> Unit,
    onVideoRecorded: (path: String, durationMs: Long) -> Unit,
    onClearVideo: () -> Unit,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var showRecorder by remember { mutableStateOf(false) }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<EvidenceNotice?>(null) }

    // The file the system camera or the system recorder writes into while we wait for its
    // result. Held across the hand-off because the launcher only tells us whether it worked,
    // not where it wrote, and for a photograph also which slot asked for it.
    var pendingVideoFile by remember { mutableStateOf<File?>(null) }
    var pendingPhotoFile by remember { mutableStateOf<File?>(null) }
    var pendingPhotoSlot by remember { mutableStateOf<EvidenceSlot?>(null) }

    // What the operator asked for before the camera permission was checked, so the request
    // can be resumed once it is granted instead of being asked for twice.
    var pendingCapture by remember { mutableStateOf<PendingCapture?>(null) }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { captured ->
        val file = pendingPhotoFile
        val slot = pendingPhotoSlot
        pendingPhotoFile = null
        pendingPhotoSlot = null
        if (captured && file != null && slot != null && file.exists() && file.length() > 0L) {
            onPhotoCaptured(slot, file.absolutePath)
        } else {
            // Either the operator backed out or the camera reported success and left nothing
            // readable behind. The pre-created file holds no evidence either way, and keeping
            // it would only leave an empty record on disk.
            file?.delete()
            if (captured) {
                notice = EvidenceNotice(
                    title = "No se pudo adjuntar la fotografía",
                    body = "La cámara no dejó una imagen utilizable. Intenta capturarla de nuevo.",
                    iconRes = R.drawable.ic_photo_camera
                )
            }
        }
    }

    val systemRecorder = rememberLauncherForActivityResult(
        contract = CaptureVideoWithinLimit(MAX_VIDEO_DURATION_SECONDS)
    ) { captured ->
        val file = pendingVideoFile
        pendingVideoFile = null
        if (captured && file != null && file.exists() && file.length() > 0L) {
            val measured = readVideoDurationMs(file)
            when {
                measured == null -> {
                    file.delete()
                    notice = EvidenceNotice(
                        title = "No se pudo adjuntar el video",
                        body = "No se pudo leer el video grabado. Intenta de nuevo.",
                        iconRes = R.drawable.ic_videocam
                    )
                }

                // The system camera is asked to stop at the ceiling but is not obliged to
                // obey, so the file is measured instead of trusted. The same check is used
                // by the in-app recorder, and both reject a file with no usable duration.
                !isWithinVideoLimit(measured) -> {
                    file.delete()
                    notice = EvidenceNotice(
                        title = "No se pudo adjuntar el video",
                        body = "El video dura ${formatRecordingClock(measured)} y el máximo " +
                            "es $MAX_VIDEO_DURATION_SECONDS s. Grábalo de nuevo.",
                        iconRes = R.drawable.ic_videocam
                    )
                }

                else -> onVideoRecorded(file.absolutePath, measured)
            }
        }
    }

    val captureWithSystemCamera: () -> Unit = {
        val file = EvidenceStorage.newVideoFile(context)
        pendingVideoFile = file
        systemRecorder.launch(EvidenceStorage.uriFor(context, file))
    }

    val startPhotoCapture: (EvidenceSlot) -> Unit = { slot ->
        val file = EvidenceStorage.newPhotoFile(context)
        pendingPhotoFile = file
        pendingPhotoSlot = slot
        photoLauncher.launch(EvidenceStorage.uriFor(context, file))
    }

    val runCapture: (PendingCapture) -> Unit = { intent ->
        when (intent) {
            PendingCapture.Video -> showRecorder = true
            is PendingCapture.Photo -> startPhotoCapture(intent.slot)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val intent = pendingCapture
        pendingCapture = null
        if (granted) {
            // The capture the permission was standing in the way of is resumed, not dropped,
            // so the operator never has to ask for the same thing a second time.
            intent?.let(runCapture)
        } else {
            showSettingsDialog = true
        }
    }

    val requestCapture: (PendingCapture) -> Unit = { intent ->
        if (context.hasCameraPermission()) {
            runCapture(intent)
        } else {
            pendingCapture = intent
            showPermissionDialog = true
        }
    }

    val openRecorder: () -> Unit = { requestCapture(PendingCapture.Video) }

    if (showPermissionDialog) {
        Dialog(onDismissRequest = { showPermissionDialog = false }) {
            CryoPermissionDialog(
                iconRes = R.drawable.ic_photo_camera,
                title = "Se necesita acceso a la cámara",
                description = "La evidencia de custodia de este paso se registra con la " +
                    "cámara del dispositivo.",
                confirmLabel = "Permitir",
                onConfirm = {
                    showPermissionDialog = false
                    permissionLauncher.launch(Manifest.permission.CAMERA)
                },
                onDismiss = { showPermissionDialog = false }
            )
        }
    }

    if (showSettingsDialog) {
        Dialog(onDismissRequest = { showSettingsDialog = false }) {
            CryoPermissionDialog(
                iconRes = R.drawable.ic_photo_camera,
                title = "Permiso de cámara denegado",
                description = "Sin acceso a la cámara no es posible registrar la evidencia. " +
                    "Puedes habilitarlo desde los ajustes del sistema.",
                confirmLabel = "Abrir ajustes",
                onConfirm = {
                    showSettingsDialog = false
                    context.openAppSettings()
                },
                onDismiss = { showSettingsDialog = false }
            )
        }
    }

    if (showRecorder) {
        VideoRecorderOverlay(
            onRecorded = { path, durationMs ->
                showRecorder = false
                onVideoRecorded(path, durationMs)
            },
            onCancel = { showRecorder = false },
            onUseSystemCamera = {
                showRecorder = false
                captureWithSystemCamera()
            }
        )
    }

    val shownNotice = notice
    if (shownNotice != null) {
        EvidenceNoticeDialog(
            title = shownNotice.title,
            body = shownNotice.body,
            iconRes = shownNotice.iconRes,
            onDismiss = { notice = null }
        )
    }

    DeliveryStepScaffold(
        step = DeliveryWizardStep.EVIDENCE,
        onBack = onBack,
        modifier = modifier,
        chips = evidenceChips(pkg = pkg, destination = destination, hasVideo = videoPath != null),
        bar = {
            CryoWizardBottomBar(
                secondaryLabel = "Guía",
                secondaryIconRes = R.drawable.ic_help_outline,
                onSecondaryClick = onHelp,
                primaryLabel = "Siguiente",
                onPrimaryClick = onNext,
                // Pure feedback on the ViewModel's verdict: the gate itself refuses in
                // `canAdvanceFromCurrentStep`, so a disabled button and a refused advance can
                // never disagree about whether this step is finished.
                primaryEnabled = requirementsMet,
                secondaryWeight = 1f,
                primaryWeight = 2f
            )
        }
    ) {
        Text(
            text = "Registra el estado de los precintos y del empaque térmico en el momento " +
                "de la transferencia. La evidencia se guarda en el almacenamiento privado de " +
                "la app, junto al resto de esta entrega.",
            style = MaterialTheme.typography.bodyMedium,
            color = M3OnSurfaceVariant
        )

        // The photographic block only appears for a package that owes photographs: the
        // protocol's own distinction, drawn from `requiresPhoto` rather than offered to
        // everyone as an option nobody asked for.
        if (pkg.requiresPhoto) {
            PhotoSlotsCard(
                slots = EvidenceSlot.entries,
                photoPaths = photoPaths,
                onCapture = { slot -> requestCapture(PendingCapture.Photo(slot)) },
                onRemove = onPhotoRemoved
            )
        }

        when {
            videoPath != null -> RecordedVideoCard(
                path = videoPath,
                durationMs = videoDurationMs,
                onReRecord = openRecorder,
                onDelete = onClearVideo,
                onUseSystemCamera = captureWithSystemCamera
            )

            pkg.requiresVideo -> MandatoryVideoCard(
                onRecord = openRecorder,
                onUseSystemCamera = captureWithSystemCamera
            )

            else -> OptionalVideoCard(
                // The artboard draws a different note for a container that needs no record at
                // all, and it is the only honest thing to say about one.
                noEvidenceRequired = !pkg.requiresPhoto,
                onRecord = openRecorder,
                onUseSystemCamera = captureWithSystemCamera
            )
        }

        EvidencePrivacyNote()
    }
}

// ---------------------------------------------------------------------------
// Reference chips
// ---------------------------------------------------------------------------

/** Tracking, destination and the recording's current standing. */
@Composable
private fun evidenceChips(
    pkg: MedicalPackage,
    destination: Destination?,
    hasVideo: Boolean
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
    chips += when {
        hasVideo -> CryoChipSpec(
            text = "Video registrado",
            iconRes = R.drawable.ic_check_circle,
            container = StatusNormalSoft,
            content = StatusNormalContent,
            iconTint = StatusNormalContent
        )

        pkg.requiresVideo -> CryoChipSpec(
            text = "Video obligatorio",
            iconRes = R.drawable.ic_videocam,
            container = scheme.errorContainer,
            content = scheme.error,
            iconTint = scheme.error,
            bold = true
        )

        else -> CryoChipSpec(
            text = "Video opcional",
            iconRes = R.drawable.ic_videocam,
            container = scheme.surfaceContainerHigh,
            content = scheme.onSurface,
            iconTint = scheme.onSurfaceVariant
        )
    }
    return chips
}

// ---------------------------------------------------------------------------
// Photographic slots
// ---------------------------------------------------------------------------

/** Every numbered slot this step offers, with the detail needed to draw one row. */
private fun slotTitle(slot: EvidenceSlot): String = when (slot) {
    EvidenceSlot.PACKAGE -> "Foto del paquete"
    EvidenceSlot.LABEL -> "Foto de etiqueta"
    EvidenceSlot.EXTRA -> "Foto adicional"
}

/**
 * The one line an empty optional slot needs.
 *
 * Only the optional slot has a reason to explain itself; the two mandatory ones are owed and
 * their absence is the answer on its own.
 */
private fun slotHint(slot: EvidenceSlot): String? = when (slot) {
    EvidenceSlot.EXTRA ->
        "Toque para documentar sellos extra, condición física o novedades de entrega."

    EvidenceSlot.PACKAGE, EvidenceSlot.LABEL -> null
}

/** The numbered photographic block, with its own count of what is still owed. */
@Composable
private fun PhotoSlotsCard(
    slots: List<EvidenceSlot>,
    photoPaths: Map<EvidenceSlot, String>,
    onCapture: (EvidenceSlot) -> Unit,
    onRemove: (EvidenceSlot) -> Unit
) {
    val required = slots.filter { it.mandatory }
    val requiredDone = required.count { !photoPaths[it].isNullOrBlank() }
    val complete = requiredDone == required.size

    VideoCardFrame(
        borderColor = if (complete) StatusNormalBorder else M3OutlineVariant,
        container = if (complete) StatusNormalContainer else M3SurfaceContainerLowest
    ) {
        VideoCardHeader(
            title = "Evidencia fotográfica",
            // Counted from the map rather than tracked alongside it, so the figure cannot
            // outlive the photograph it describes.
            subtitle = "$requiredDone de ${required.size} obligatorias",
            statusLabel = if (complete) "Criterios cumplidos" else "Pendiente",
            statusContainer = if (complete) StatusNormalSoft else M3SurfaceContainer,
            statusContent = if (complete) StatusNormalContent else M3OnSurfaceVariant,
            iconRes = R.drawable.ic_add_a_photo,
            iconTint = if (complete) StatusNormalContent else M3Primary,
            iconContainer = if (complete) StatusNormalSoft else M3PrimaryFixed
        )

        slots.forEachIndexed { index, slot ->
            PhotoSlotRow(
                number = index + 1,
                slot = slot,
                path = photoPaths[slot],
                onCapture = { onCapture(slot) },
                onRemove = { onRemove(slot) }
            )
        }
    }
}

/** One numbered slot: its thumbnail when filled, or the way to fill it when not. */
@Composable
private fun PhotoSlotRow(
    number: Int,
    slot: EvidenceSlot,
    path: String?,
    onCapture: () -> Unit,
    onRemove: () -> Unit
) {
    val captured = !path.isNullOrBlank()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PhotoThumbnail(path = path)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "$number. ${slotTitle(slot)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (slot.mandatory) "Obligatoria" else "Opcional",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (slot.mandatory) M3Primary else M3OnSurfaceVariant
                )
                slotHint(slot)?.let { hint ->
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.labelSmall,
                        color = M3OnSurfaceVariant
                    )
                }
            }
        }

        if (captured) {
            CardAction(
                label = "Reemplazar",
                iconRes = R.drawable.ic_refresh,
                onClick = onCapture
            )
            OutlinedButton(
                onClick = onRemove,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = M3Error)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_delete),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Eliminar",
                    modifier = Modifier.padding(start = 8.dp),
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            CardAction(
                label = "Abrir cámara",
                iconRes = R.drawable.ic_photo_camera,
                onClick = onCapture
            )
        }
    }
}

/**
 * The slot's photograph, downsampled to be drawn at thumbnail size.
 *
 * An empty slot keeps a neutral frame instead of a stock image: a placeholder that looks
 * like a photograph is how an operator concludes a slot is already filled.
 */
@Composable
private fun PhotoThumbnail(path: String?) {
    val shape = RoundedCornerShape(10.dp)
    var thumbnail by remember(path) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(path) {
        val file = path?.let { File(it) }
        thumbnail = if (file == null) {
            null
        } else {
            withContext(Dispatchers.IO) { readPhotoThumbnail(file) }
        }
    }

    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(shape)
            .background(M3SurfaceContainerHigh)
            .border(width = 1.dp, color = M3OutlineVariant, shape = shape),
        contentAlignment = Alignment.Center
    ) {
        val bitmap = thumbnail
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Fotografía capturada en este espacio",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(64.dp)
            )
        } else {
            Icon(
                painter = painterResource(id = R.drawable.ic_photo_camera),
                contentDescription = null,
                tint = M3OnSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Video card
// ---------------------------------------------------------------------------

/** Video demanded by the package and not yet recorded. */
@Composable
private fun MandatoryVideoCard(onRecord: () -> Unit, onUseSystemCamera: () -> Unit) {
    VideoCardFrame(
        borderColor = M3Error,
        container = M3ErrorContainer
    ) {
        VideoCardHeader(
            title = "Video obligatorio — máx. $MAX_VIDEO_DURATION_SECONDS s",
            subtitle = "0 de 1 video",
            statusLabel = "Obligatorio",
            statusContainer = M3Error,
            statusContent = M3ErrorContainer,
            iconRes = R.drawable.ic_videocam,
            iconTint = M3Error,
            iconContainer = M3SurfaceContainerLowest
        )

        Text(
            text = "Graba un paneo continuo de los precintos térmicos, el indicador de " +
                "temperatura y el código del vial antes de la apertura.",
            style = MaterialTheme.typography.bodyMedium,
            color = M3OnErrorContainer
        )

        RecordingFacts(
            items = listOf(
                RecordingFact(label = "Duración", value = "Hasta $MAX_VIDEO_DURATION_SECONDS s"),
                RecordingFact(label = "Formato", value = "MP4"),
                RecordingFact(label = "Audio", value = "Desactivado")
            ),
            labelColor = M3OnErrorContainer,
            valueColor = M3OnErrorContainer
        )

        CardAction(
            label = "Grabar video",
            iconRes = R.drawable.ic_videocam,
            onClick = onRecord,
            container = M3Error,
            content = M3ErrorContainer
        )
        SystemCameraLink(onClick = onUseSystemCamera)
    }
}

/** Video accepted but not demanded, because the package does not require one. */
@Composable
private fun OptionalVideoCard(
    noEvidenceRequired: Boolean,
    onRecord: () -> Unit,
    onUseSystemCamera: () -> Unit
) {
    CryoWizardCard {
        VideoCardHeader(
            title = if (noEvidenceRequired) {
                "Este paquete no requiere evidencia obligatoria"
            } else {
                "Video no requerido para este paquete"
            },
            subtitle = "0 archivos cargados",
            statusLabel = "Opcional",
            statusContainer = M3SurfaceContainer,
            statusContent = M3OnSurfaceVariant,
            iconRes = R.drawable.ic_videocam,
            iconTint = M3Primary,
            iconContainer = M3PrimaryFixed
        )

        Text(
            text = if (noEvidenceRequired) {
                "La clasificación de riesgo de este contenedor no exige registro audiovisual " +
                    "para completar la transferencia. Puedes continuar directamente o anexar " +
                    "evidencia preventiva si lo consideras oportuno."
            } else {
                "Este insumo no exige registro audiovisual para la transferencia de custodia. " +
                    "Puedes continuar directamente o anexar evidencia preventiva si lo " +
                    "consideras oportuno."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = M3OnSurfaceVariant
        )

        CardAction(
            label = "Grabar video (opcional)",
            iconRes = R.drawable.ic_videocam,
            onClick = onRecord,
            emphasized = false
        )
        SystemCameraLink(onClick = onUseSystemCamera)
    }
}

/** Video already recorded, with its measured length and size. */
@Composable
private fun RecordedVideoCard(
    path: String,
    durationMs: Long?,
    onReRecord: () -> Unit,
    onDelete: () -> Unit,
    onUseSystemCamera: () -> Unit
) {
    val file = remember(path) { File(path) }
    val sizeBytes = remember(path) { file.takeIf { it.exists() }?.length() ?: 0L }
    val resolution = remember(path) { readVideoResolutionLabel(path) }

    var showPlayback by remember(path) { mutableStateOf(false) }

    if (showPlayback) {
        VideoPlaybackOverlay(path = path, onDismiss = { showPlayback = false })
    }

    VideoCardFrame(
        borderColor = StatusNormalBorder,
        container = StatusNormalContainer
    ) {
        VideoCardHeader(
            title = "Video registrado",
            subtitle = formatRecordingClock(durationMs ?: 0L),
            statusLabel = "Registrado",
            statusContainer = StatusNormalSoft,
            statusContent = StatusNormalContent,
            iconRes = R.drawable.ic_check_circle,
            iconTint = StatusNormalContent,
            iconContainer = StatusNormalSoft
        )

        VideoThumbnail(path = path, onPlay = { showPlayback = true })
        Text(
            text = "Toca la imagen para reproducir el video.",
            style = MaterialTheme.typography.labelSmall,
            color = StatusNormalContent
        )

        RecordingFacts(
            items = buildList {
                add(
                    RecordingFact(
                        label = "Duración",
                        value = formatRecordingClock(durationMs ?: 0L)
                    )
                )
                if (resolution != null) {
                    add(RecordingFact(label = "Resolución", value = resolution))
                }
                add(RecordingFact(label = "Tamaño", value = formatFileSize(sizeBytes)))
            },
            labelColor = StatusNormalContent,
            valueColor = StatusNormalContent
        )

        CardAction(
            label = "Volver a grabar",
            iconRes = R.drawable.ic_refresh,
            onClick = onReRecord
        )
        OutlinedButton(
            onClick = onDelete,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = M3Error)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_delete),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Eliminar",
                modifier = Modifier.padding(start = 8.dp),
                fontWeight = FontWeight.Bold
            )
        }
        SystemCameraLink(onClick = onUseSystemCamera)
    }
}

/** Rounded container shared by the mandatory and recorded variants. */
@Composable
private fun VideoCardFrame(
    borderColor: Color,
    container: Color,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(container)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        content()
    }
}

/** Icon tile, title, measured subtitle and the standing chip. */
@Composable
private fun VideoCardHeader(
    title: String,
    subtitle: String,
    statusLabel: String,
    statusContainer: Color,
    statusContent: Color,
    @DrawableRes iconRes: Int,
    iconTint: Color,
    iconContainer: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CryoIconTile(iconRes = iconRes, tint = iconTint, container = iconContainer)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = M3OnSurfaceVariant
            )
        }
    }

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(statusContainer)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = statusLabel.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = statusContent
        )
    }
}

/**
 * Thumbnail of the recording's first frame, and the way into playback.
 *
 * The frame is decoded off the main thread and the area stays empty when it cannot be
 * decoded, rather than showing a stock image that was never in the video.
 */
@Composable
private fun VideoThumbnail(path: String, onPlay: () -> Unit) {
    var frame by remember(path) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(path) {
        frame = withContext(Dispatchers.IO) {
            readVideoFirstFrame(File(path))?.asImageBitmap()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black)
            .clickable(onClick = onPlay),
        contentAlignment = Alignment.Center
    ) {
        val bitmap = frame
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = "Primer fotograma del video registrado",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth()
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_play_arrow),
                    contentDescription = "Reproducir el video registrado",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        } else {
            Icon(
                painter = painterResource(id = R.drawable.ic_videocam),
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

private data class RecordingFact(val label: String, val value: String)

/** Evenly spread label/value pairs describing the recording. */
@Composable
private fun RecordingFacts(
    items: List<RecordingFact>,
    labelColor: Color,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
                Text(
                    text = item.value,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = valueColor
                )
            }
        }
    }
}

/**
 * The way out when the in-app recorder cannot be used.
 *
 * Offered next to the recording action, not only after a failure: the system camera is a
 * second, independent path to the same evidence, and keeping it reachable means a device
 * where the in-app recorder misbehaves still has a way through the step.
 */
@Composable
private fun SystemCameraLink(onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(
            painter = painterResource(id = R.drawable.ic_photo_camera),
            contentDescription = null,
            tint = M3Secondary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = "Usar la cámara del sistema",
            color = M3Secondary,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

/** Full-width action inside a card. */
@Composable
private fun CardAction(
    label: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    emphasized: Boolean = true,
    container: Color = M3PrimaryContainer,
    content: Color = M3OnPrimary
) {
    if (emphasized) {
        Button(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = container,
                contentColor = content
            )
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                modifier = Modifier.padding(start = 8.dp),
                fontWeight = FontWeight.Bold
            )
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                modifier = Modifier.padding(start = 8.dp),
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Where the evidence lives once it has been taken. */
@Composable
private fun EvidencePrivacyNote() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(M3SurfaceContainerLow)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_lock),
            contentDescription = null,
            tint = M3Secondary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = "La evidencia se almacena en el directorio privado de la app: no aparece " +
                "en la galería ni es accesible desde otras aplicaciones.",
            style = MaterialTheme.typography.labelSmall,
            color = M3OnSurfaceVariant
        )
    }
}

// ---------------------------------------------------------------------------
// Dialogs
// ---------------------------------------------------------------------------

/** Something the step could not attach, and what to say about it. */
private data class EvidenceNotice(
    val title: String,
    val body: String,
    @param:DrawableRes val iconRes: Int
)

/**
 * What the operator asked for before the camera permission was checked.
 *
 * Held so a granted permission resumes the capture that was interrupted, instead of leaving
 * the operator to find the button again and press it a second time.
 */
private sealed interface PendingCapture {
    /** The custody recording, whether from the in-app recorder or the system camera. */
    data object Video : PendingCapture

    /** One of the numbered photographic slots. */
    data class Photo(val slot: EvidenceSlot) : PendingCapture
}

/** Notice for a capture that could not be attached to the delivery. */
@Composable
private fun EvidenceNoticeDialog(
    title: String,
    body: String,
    @DrawableRes iconRes: Int,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Entendido")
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
            }
        }
    )
}

// ---------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------

private fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.fromParts("package", packageName, null)
        )
    )
}

/** `12.4 MB`, or `820 KB` for a recording short enough to read in kilobytes. */
private fun formatFileSize(bytes: Long): String {
    val megabytes = bytes / (1024.0 * 1024.0)
    return if (megabytes >= 1.0) {
        String.format(Locale.US, "%.1f MB", megabytes)
    } else {
        String.format(Locale.US, "%.0f KB", bytes / 1024.0)
    }
}

/**
 * Reads a captured photograph downsampled to roughly [targetSize] pixels on its long edge.
 *
 * A phone camera writes 12 MP and up, and decoding one of those at full size to draw a 64 dp
 * box is how a screen runs out of memory. The bitmap is sampled while it is still being
 * decoded, so the full-size image is never held at all.
 *
 * Returns `null` when the file cannot be read, which the caller draws as an empty slot rather
 * than as a photograph that is not there.
 */
private fun readPhotoThumbnail(file: File, targetSize: Int = 320): ImageBitmap? {
    if (!file.exists() || file.length() == 0L) return null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        // Doubles the sample factor while the result still clears the target, so the smallest
        // power of two that is big enough wins and nothing larger is ever allocated.
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= targetSize &&
            bounds.outHeight / (sample * 2) >= targetSize
        ) {
            sample *= 2
        }

        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(file.absolutePath, options)?.asImageBitmap()
    } catch (_: RuntimeException) {
        // A truncated or unreadable capture is not a reason to fail the step: the slot simply
        // shows as empty and the operator can capture it again.
        null
    }
}
