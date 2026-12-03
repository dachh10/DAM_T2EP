package com.example.dam_t2ep.ui.screens.delivery

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.ui.components.SignaturePad
import com.example.dam_t2ep.ui.components.renderSignatureBitmap
import com.example.dam_t2ep.ui.theme.M3Error
import com.example.dam_t2ep.ui.theme.M3ErrorContainer
import com.example.dam_t2ep.ui.theme.M3OnErrorContainer
import com.example.dam_t2ep.ui.theme.M3OnPrimary
import com.example.dam_t2ep.ui.theme.M3OnSurfaceVariant
import com.example.dam_t2ep.ui.theme.M3OnTertiaryFixed
import com.example.dam_t2ep.ui.theme.M3OutlineVariant
import com.example.dam_t2ep.ui.theme.M3Primary
import com.example.dam_t2ep.ui.theme.M3Secondary
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerLow
import com.example.dam_t2ep.ui.theme.M3TertiaryFixed
import com.example.dam_t2ep.ui.theme.StatusNormalContent
import com.example.dam_t2ep.ui.theme.StatusNormalSoft
import com.example.dam_t2ep.ui.viewmodel.DeliveryWizardStep
import com.example.dam_t2ep.util.EvidenceStorage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Pad size used only if the pad has not been measured yet, so a save can never crash. */
private const val FALLBACK_PAD_WIDTH = 1000
private const val FALLBACK_PAD_HEIGHT = 600

/**
 * Step 7 — "Firma del Receptor".
 *
 * The signature is the act that transfers custody: once it exists, the receiver has accepted
 * the package, and the exam makes it impossible to complete a delivery without one. So the
 * step does two things — it captures a signature, and it keeps the captured signature inside
 * the app.
 *
 * The screenshot restriction is the second half and it is really enforced, not announced:
 * `FLAG_SECURE` goes on the window for as long as this step is on screen. A signature is
 * personal data written as evidence, and this is what stops it from ending up in the device's
 * gallery or in a screen recording.
 *
 * Three claims from the artboard are deliberately NOT reproduced, because this app cannot
 * back any of them:
 *
 * 1. The capture panel is not "biometric". What is stored is a drawn line, so the panel says
 *    so, and the artboard's stroke counter became a real "firma registrada" with the time the
 *    file was written instead of a count of "puntos biométricos".
 * 2. There is no stylus detection. The artboard advertises a "Stylus (240Hz)"; a finger and a
 *    stylus both arrive as touch, so the panel offers both rather than claiming to tell them
 *    apart.
 * 3. Nothing is cryptographically sealed. The artboard promises a transaction "sellada
 *    criptográficamente con estampilla de tiempo", plus a "Sellado GxP", an "Entorno Cifrado
 *    Knox" and a scan of a "precinto" that this app never performs. What the delivery really
 *    records is the date and time of the device and the GPS coordinates taken in step 4, so
 *    that is what the closing note says.
 *
 * The step's readiness is decided by the ViewModel; the disabled button here is only the
 * visual half of that verdict, never the rule itself.
 *
 * @param signaturePath the saved signature, or `null` while the step is unsigned. It is the
 *   single source of truth for this step: the panel shows the stored file, not the strokes
 *   still held in memory, so what the operator confirms is what the delivery carries.
 * @param onSignatureSaved reports the path of the file that was just written.
 * @param onSignatureCleared reports that the signature was discarded so the step can be
 *   signed again.
 */
@Composable
fun SignatureStep(
    pkg: MedicalPackage,
    destination: Destination?,
    receiverName: String,
    receiverRole: String,
    receiverIdDoc: String,
    signaturePath: String?,
    onSignatureSaved: (String) -> Unit,
    onSignatureCleared: () -> Unit,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var strokes by remember { mutableStateOf(emptyList<List<Offset>>()) }
    var padSize by remember { mutableStateOf(IntSize.Zero) }

    ScreenCaptureGuard()

    DeliveryStepScaffold(
        step = DeliveryWizardStep.SIGNATURE,
        onBack = onBack,
        modifier = modifier,
        chips = signatureChips(pkg, destination, signed = signaturePath != null),
        bar = {
            CryoWizardBottomBar(
                secondaryLabel = "Ayuda",
                secondaryIconRes = R.drawable.ic_help_outline,
                onSecondaryClick = onHelp,
                primaryLabel = "Siguiente",
                onPrimaryClick = onNext,
                // Gate on the positive condition, mirroring the ViewModel's own guard: the
                // step advances only once a signature file exists, so the button can never
                // unblock a delivery the protocol would refuse.
                primaryEnabled = signaturePath != null
            )
        }
    ) {
        CaptureRestrictionBanner()

        ReceiverRecapCard(
            receiverName = receiverName,
            receiverRole = receiverRole,
            receiverIdDoc = receiverIdDoc
        )

        SignaturePanelCard(
            signaturePath = signaturePath,
            strokes = strokes,
            onStrokesChange = { strokes = it },
            onPadSized = { padSize = it },
            onSave = {
                val width = padSize.width.takeIf { it > 0 } ?: FALLBACK_PAD_WIDTH
                val height = padSize.height.takeIf { it > 0 } ?: FALLBACK_PAD_HEIGHT
                val bitmap = renderSignatureBitmap(strokes, width, height)
                onSignatureSaved(EvidenceStorage.saveSignature(context, bitmap))
                // The strokes were only ever the way to reach the file, so they go as soon
                // as the file exists: from here the panel draws what was stored, and there
                // is no second copy of the signature that could disagree with it.
                strokes = emptyList()
            },
            onClearStrokes = { strokes = emptyList() },
            onSignAgain = {
                // Discarding a signature means discarding its file too. Leaving it on disk
                // would leave a signed record of a delivery the operator chose not to sign.
                val discarded = signaturePath
                if (discarded != null) {
                    runCatching { File(discarded).delete() }
                }
                strokes = emptyList()
                onSignatureCleared()
            }
        )

        CustodyNoticeCard()
    }
}

// ---------------------------------------------------------------------------
// Screen capture restriction
// ---------------------------------------------------------------------------

/**
 * Blocks screenshots and screen recording while this step is on screen.
 *
 * The flag is put on the window on the way in and taken off on the way out, so no other
 * screen inherits the restriction and nothing else in the app becomes unscreenshotable by
 * accident.
 */
@Composable
private fun ScreenCaptureGuard() {
    val view = LocalView.current
    DisposableEffect(Unit) {
        val activity = view.context.findActivity()
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}

/** Walks the context chain to the window owner, since the composable only sees a context. */
private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

// ---------------------------------------------------------------------------
// Reference chips
// ---------------------------------------------------------------------------

/**
 * Tracking, destination and the live verdict on the signature.
 *
 * The third pill reports the step's own state instead of the artboard's static "Auditoría
 * GxP" label, the same way steps 5 and 6 report theirs; a label that never changes tells the
 * operator nothing while they are deciding whether the step is done.
 */
@Composable
private fun signatureChips(
    pkg: MedicalPackage,
    destination: Destination?,
    signed: Boolean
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
    chips += if (signed) {
        CryoChipSpec(
            text = "Firma registrada",
            iconRes = R.drawable.ic_verified_user,
            container = StatusNormalSoft,
            content = StatusNormalContent,
            iconTint = StatusNormalContent
        )
    } else {
        CryoChipSpec(
            text = "Firma pendiente",
            iconRes = R.drawable.ic_error,
            container = scheme.errorContainer,
            content = scheme.error,
            iconTint = scheme.error,
            bold = true
        )
    }
    return chips
}

// ---------------------------------------------------------------------------
// Capture restriction banner
// ---------------------------------------------------------------------------

/**
 * The artboard's "Restricción de Captura" notice.
 *
 * Every word of it is true here: the window really is protected while this step is open, and
 * the signature really is only visible inside the app.
 */
@Composable
private fun CaptureRestrictionBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(M3SurfaceContainerLow)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_no_photography),
            contentDescription = null,
            tint = M3Primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Restricción de captura",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = M3Primary
            )
            Text(
                text = "Pantalla protegida: no se permiten capturas de pantalla. La firma " +
                    "solo es visible dentro de la app.",
                style = MaterialTheme.typography.bodyMedium,
                color = M3OnSurfaceVariant
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Receiver recap
// ---------------------------------------------------------------------------

/**
 * Who is about to sign.
 *
 * The signature transfers custody to this person, so the name being signed for is worth
 * showing next to the pad rather than leaving it two steps back: an operator who spots the
 * wrong receiver here can still go back, and one who does not is signing with it in sight.
 */
@Composable
private fun ReceiverRecapCard(
    receiverName: String,
    receiverRole: String,
    receiverIdDoc: String
) {
    CryoWizardCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CryoIconTile(
                iconRes = R.drawable.ic_medical_services,
                tint = M3Primary,
                container = MaterialTheme.colorScheme.surfaceContainer
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = receiverName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = receiverRole,
                    style = MaterialTheme.typography.labelSmall,
                    color = M3OnSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            ReceiverCompletenessPill()
        }
        Text(
            text = receiverIdDoc,
            style = MaterialTheme.typography.labelSmall,
            color = M3OnSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * The artboard's "Validada" pill, worded as what it actually reports.
 *
 * Nothing here checked the person's identity: the pill says the receiver record is complete,
 * which is exactly the guarantee the previous step enforces before it lets the operator
 * through.
 */
@Composable
private fun ReceiverCompletenessPill() {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(StatusNormalSoft)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_check_circle),
            contentDescription = null,
            tint = StatusNormalContent,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = "Datos completos",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = StatusNormalContent
        )
    }
}

// ---------------------------------------------------------------------------
// Signature panel
// ---------------------------------------------------------------------------

/**
 * The capture panel.
 *
 * The pad is interactive until a signature is saved and a read-only rendering of the stored
 * file afterwards. The two halves are deliberately not the same widget showing different
 * states: once signed, the panel displays the PNG the delivery carries, and the strokes that
 * produced it are gone.
 */
@Composable
private fun SignaturePanelCard(
    signaturePath: String?,
    strokes: List<List<Offset>>,
    onStrokesChange: (List<List<Offset>>) -> Unit,
    onPadSized: (IntSize) -> Unit,
    onSave: () -> Unit,
    onClearStrokes: () -> Unit,
    onSignAgain: () -> Unit
) {
    CryoWizardCard {
        CryoWizardCardHeader(
            iconRes = R.drawable.ic_stylus_note,
            title = "Panel de captura de firma",
            subtitle = "Trazos con el dedo o con lápiz óptico"
        )

        if (signaturePath == null) {
            SignaturePad(
                strokes = strokes,
                onStrokesChange = onStrokesChange,
                modifier = Modifier.onSizeChanged(onPadSized),
                placeholder = { SignaturePadPlaceholder() }
            )
            SignatureMandatoryNotice()
        } else {
            StoredSignature(path = signaturePath)
            SignatureRecordedMeta(path = signaturePath)
            SignatureLockedNote()
        }

        SignatureActions(
            signed = signaturePath != null,
            hasStrokes = strokes.isNotEmpty(),
            onClearStrokes = onClearStrokes,
            onSave = onSave,
            onSignAgain = onSignAgain
        )
    }
}

/** What the pad says before anything has been drawn on it. */
@Composable
private fun SignaturePadPlaceholder() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_draw),
            contentDescription = null,
            tint = M3OutlineVariant,
            modifier = Modifier.size(26.dp)
        )
        Text(
            text = "Firme aquí",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = M3OnSurfaceVariant
        )
        Text(
            text = "Dibuje el trazo legible o use el lápiz óptico",
            style = MaterialTheme.typography.labelSmall,
            color = M3OutlineVariant,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * The artboard's error line, shown for as long as the step is unsigned.
 *
 * It is not waiting for a failed attempt: the statement is true the moment the step opens,
 * and it is the reason the primary action is disabled.
 */
@Composable
private fun SignatureMandatoryNotice() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(M3ErrorContainer)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_error),
            contentDescription = null,
            tint = M3Error,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Text(
            text = "La firma es obligatoria para certificar la transferencia.",
            style = MaterialTheme.typography.bodyMedium,
            color = M3OnErrorContainer,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * The signature the delivery will carry, read back from the file that holds it.
 *
 * Rendering the stored PNG rather than the strokes still in memory is the point: the operator
 * confirms the recorded signature, and the panel cannot show a drawing the delivery does not
 * have. If the file cannot be read the panel says so instead of going blank, because a blank
 * panel next to a saved signature would read as "signed" while showing nothing.
 */
@Composable
private fun StoredSignature(path: String) {
    val bitmap = remember(path) {
        runCatching { android.graphics.BitmapFactory.decodeFile(File(path).absolutePath) }
            .getOrNull()
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White)
            .border(1.dp, M3OutlineVariant, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Firma del receptor",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )
        } else {
            Text(
                text = "No se pudo abrir la firma guardada.",
                style = MaterialTheme.typography.bodySmall,
                color = M3OnSurfaceVariant
            )
        }
    }
}

/** When the signature was recorded, taken from the file itself. */
@Composable
private fun SignatureRecordedMeta(path: String) {
    // The file's own timestamp, not the moment this composable ran: a panel reopened later
    // must report when the signature was written, not when it was looked at.
    val recordedAt = remember(path) { File(path).lastModified().takeIf { it > 0L } }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_check_circle),
            contentDescription = null,
            tint = StatusNormalContent,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "Firma registrada",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = StatusNormalContent
        )
        Spacer(modifier = Modifier.weight(1f))
        if (recordedAt != null) {
            Text(
                text = formatClock(recordedAt),
                style = MaterialTheme.typography.labelSmall,
                color = M3OnSurfaceVariant
            )
        }
    }
}

/**
 * The artboard's "Bloqueado para edición", without the claim that follows it.
 *
 * The screen does lock the signature — re-signing is a deliberate action, not an edit — so the
 * first half is reported. The artboard's "Sellado GxP" is not: nothing seals anything here.
 */
@Composable
private fun SignatureLockedNote() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(M3SurfaceContainerLow)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_lock),
            contentDescription = null,
            tint = M3OnSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = "Bloqueado para edición",
            style = MaterialTheme.typography.labelSmall,
            color = M3OnSurfaceVariant
        )
    }
}

/**
 * Save, clear, or start over.
 *
 * Before a signature exists the pair is "Limpiar" and "Guardar firma", both blocked while the
 * pad is empty so neither action can be taken on nothing. Afterwards the pair becomes a
 * deliberate restart: the artboard keeps "Limpiar" there, but clearing a saved signature
 * would read as wiping the pad while the delivery kept the old file — "Volver a firmar" says
 * what it does, and it is what actually discards the record.
 */
@Composable
private fun SignatureActions(
    signed: Boolean,
    hasStrokes: Boolean,
    onClearStrokes: () -> Unit,
    onSave: () -> Unit,
    onSignAgain: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (signed) {
            OutlinedButton(
                onClick = onSignAgain,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                SignatureActionLabel(
                    iconRes = R.drawable.ic_ink_eraser,
                    label = "Volver a firmar"
                )
            }
        } else {
            OutlinedButton(
                onClick = onClearStrokes,
                enabled = hasStrokes,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                SignatureActionLabel(
                    iconRes = R.drawable.ic_ink_eraser,
                    label = "Limpiar"
                )
            }
            Button(
                onClick = onSave,
                enabled = hasStrokes,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = M3Primary,
                    contentColor = M3OnPrimary
                ),
                modifier = Modifier.weight(1f)
            ) {
                SignatureActionLabel(
                    iconRes = R.drawable.ic_check_circle,
                    label = "Guardar firma"
                )
            }
        }
    }
}

/** Glyph + label, so both card actions read the same regardless of which one is live. */
@Composable
private fun SignatureActionLabel(iconRes: Int, label: String) {
    Icon(
        painter = painterResource(id = iconRes),
        contentDescription = null,
        modifier = Modifier.size(18.dp)
    )
    Text(
        text = label,
        modifier = Modifier.padding(start = 8.dp),
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

// ---------------------------------------------------------------------------
// Closing note
// ---------------------------------------------------------------------------

/**
 * What signing actually does, in the artboard's place.
 *
 * The artboard's version cites 21 CFR Part 11 and calls the transaction cryptographically
 * sealed with a timestamp. Nothing here implements a sealed record or a regulatory audit
 * trail, so the note states only what the delivery really keeps: the device's date and time,
 * and the GPS coordinates captured in step 4.
 */
@Composable
private fun CustodyNoticeCard() {
    CryoWizardCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CryoIconTile(
                iconRes = R.drawable.ic_policy,
                tint = M3OnTertiaryFixed,
                container = M3TertiaryFixed
            )
            Text(
                text = "Al firmar, el receptor asume la custodia del paquete. La entrega " +
                    "queda registrada con la fecha y hora del dispositivo y las " +
                    "coordenadas GPS capturadas en el paso 4.",
                style = MaterialTheme.typography.bodySmall,
                color = M3OnSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Wall-clock time of a recorded signature, in the device's own time zone. */
private fun formatClock(epochMillis: Long): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(epochMillis))
