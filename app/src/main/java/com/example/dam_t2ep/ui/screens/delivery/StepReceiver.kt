package com.example.dam_t2ep.ui.screens.delivery

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.ui.theme.M3Error
import com.example.dam_t2ep.ui.theme.M3ErrorContainer
import com.example.dam_t2ep.ui.theme.M3OnErrorContainer
import com.example.dam_t2ep.ui.theme.M3OnSurfaceVariant
import com.example.dam_t2ep.ui.theme.M3OnTertiaryFixed
import com.example.dam_t2ep.ui.theme.M3OutlineVariant
import com.example.dam_t2ep.ui.theme.M3Primary
import com.example.dam_t2ep.ui.theme.M3Secondary
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerLow
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerLowest
import com.example.dam_t2ep.ui.theme.M3TertiaryFixed
import com.example.dam_t2ep.ui.theme.StatusNormalContent
import com.example.dam_t2ep.ui.theme.StatusNormalSoft
import com.example.dam_t2ep.ui.viewmodel.DeliveryWizardStep

/**
 * Step 6 — "Datos del Receptor".
 *
 * Custody of a critical medical shipment is handed to a person who signs for it, so before
 * the signature the protocol records *who* is accepting: full name, role, institution and
 * official identification.
 *
 * The artboard and the exam agree on what this step requires. The name, the role and the
 * identification are mandatory and the step cannot move on without all three. The
 * institution is *not* required and is not editable either: it is displayed already filled
 * with the package's own delivery point, fixed, so the delivery records the destination the
 * shipment actually went to instead of accepting a value typed over it.
 *
 * The field values arrive from the ViewModel, which is also where the institution is seeded
 * — the displayed value belongs to the package's destination, so it has to be in place the
 * moment the step appears. And because the institution cannot be edited, this step exposes
 * no callback for it at all: a fixed value with a public setter would only invite a caller
 * to change what the step promises not to change.
 *
 * One deliberate deviation remains: the artboard's closing note announced a "biometric
 * verification". This app has no biometric backend — the receiver's signature is drawn on
 * screen in step 7 — so the note states that instead of implying a fingerprint reader, and
 * carries a stroke glyph rather than a fingerprint.
 *
 * The step's readiness is decided by the ViewModel; the disabled button here is only the
 * visual half of that verdict, never the rule itself.
 *
 * @param dataComplete the ViewModel's verdict on the three required fields.
 */
@Composable
fun ReceiverStep(
    pkg: MedicalPackage,
    destination: Destination?,
    receiverName: String,
    receiverRole: String,
    receiverInstitution: String,
    receiverIdDoc: String,
    dataComplete: Boolean,
    onNameChange: (String) -> Unit,
    onRoleChange: (String) -> Unit,
    onIdDocChange: (String) -> Unit,
    onBack: () -> Unit,
    onHelp: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    DeliveryStepScaffold(
        step = DeliveryWizardStep.RECEIVER,
        onBack = onBack,
        modifier = modifier,
        chips = receiverChips(
            pkg = pkg,
            destination = destination,
            dataComplete = dataComplete
        ),
        bar = {
            CryoWizardBottomBar(
                secondaryLabel = "Ayuda",
                secondaryIconRes = R.drawable.ic_help_outline,
                onSecondaryClick = onHelp,
                primaryLabel = "Siguiente",
                onPrimaryClick = onNext,
                // Gate on the positive condition, mirroring the ViewModel's own guard: the
                // button may light up only when the three required fields are all filled, so
                // an untouched step cannot read as ready.
                primaryEnabled = dataComplete
            )
        }
    ) {
        ReceiverFormCard(
            receiverName = receiverName,
            receiverRole = receiverRole,
            receiverInstitution = receiverInstitution,
            receiverIdDoc = receiverIdDoc,
            dataComplete = dataComplete,
            onNameChange = onNameChange,
            onRoleChange = onRoleChange,
            onIdDocChange = onIdDocChange
        )

        SignatureNextStepNote()
    }
}

// ---------------------------------------------------------------------------
// Reference chips
// ---------------------------------------------------------------------------

/**
 * Tracking, destination and the live verdict on the receiver's data.
 *
 * The third pill reports the step's own state instead of the artboard's static "Recepción
 * GxP" label, the same way step 5 reports its video state; a label that never changes tells
 * the operator nothing while they are filling the form.
 */
@Composable
private fun receiverChips(
    pkg: MedicalPackage,
    destination: Destination?,
    dataComplete: Boolean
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
    chips += if (dataComplete) {
        CryoChipSpec(
            text = "Receptor registrado",
            iconRes = R.drawable.ic_verified_user,
            container = StatusNormalSoft,
            content = StatusNormalContent,
            iconTint = StatusNormalContent
        )
    } else {
        CryoChipSpec(
            text = "Datos incompletos",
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
// Form
// ---------------------------------------------------------------------------

/**
 * The receiver form, exactly as the artboard lays it out: a title block, the action-required
 * banner while fields are missing, and the four fields in protocol order.
 *
 * The banner is the artboard's own wording and its presence is honest — it states that the
 * step cannot move on yet, which is true for as long as any field is empty. The per-field
 * errors underneath are deliberately *not* all shown on arrival: a field complains only once
 * the operator has actually visited it and left it empty. Yelling at three fields before the
 * operator has touched anything is noise, not validation.
 */
@Composable
private fun ReceiverFormCard(
    receiverName: String,
    receiverRole: String,
    receiverInstitution: String,
    receiverIdDoc: String,
    dataComplete: Boolean,
    onNameChange: (String) -> Unit,
    onRoleChange: (String) -> Unit,
    onIdDocChange: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Información de recepción",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Ingrese los datos del profesional autorizado para recibir la " +
                    "transferencia de custodia.",
                style = MaterialTheme.typography.bodyMedium,
                color = M3OnSurfaceVariant
            )
        }

        if (!dataComplete) {
            ActionRequiredBanner()
        }

        ReceiverField(
            value = receiverName,
            onValueChange = onNameChange,
            label = "Nombre completo *",
            placeholder = "Ej. Dra. Mariana Torres",
            iconRes = R.drawable.ic_person
        )

        ReceiverField(
            value = receiverRole,
            onValueChange = onRoleChange,
            label = "Cargo / Especialidad *",
            placeholder = "Ej. Jefa de Farmacia Oncológica",
            iconRes = R.drawable.ic_medical_services
        )

        // The institution is not an input: no asterisk because the exam does not make it
        // mandatory, and no editing because the value is the package's own delivery point,
        // shown as the delivery will record it. There is no handler behind it on purpose —
        // the field cannot be typed into, so a callback could only ever sit unused.
        ReceiverField(
            value = receiverInstitution,
            onValueChange = {},
            label = "Institución / Departamento",
            placeholder = "Institución que recibe la entrega",
            helper = "Predefinido con la ubicación de entrega",
            iconRes = R.drawable.ic_domain,
            readOnly = true
        )

        ReceiverField(
            value = receiverIdDoc,
            onValueChange = onIdDocChange,
            label = "Identificación oficial (DNI / Cédula) *",
            placeholder = "Ej. MP-8492019 / DNI 40.291.842",
            iconRes = R.drawable.ic_badge
        )
    }
}

/**
 * The artboard's "Acción requerida" pill.
 *
 * It states the one blocking condition of this step — the form is not complete — and names
 * what happens next, so an operator who cannot advance knows why without hunting for it.
 */
@Composable
private fun ActionRequiredBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(M3ErrorContainer)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_error),
            contentDescription = null,
            tint = M3Error,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "Acción requerida",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = M3Error
            )
            Text(
                text = "Por favor complete todos los campos obligatorios para continuar " +
                    "con la firma digital.",
                style = MaterialTheme.typography.bodyMedium,
                color = M3OnErrorContainer
            )
        }
    }
}

/**
 * One receiver field: leading glyph, the field's own label above its input, and a trailing
 * slot that reports the problem or offers to clear the text.
 *
 * `BasicTextField` with a decoration box rather than an `OutlinedTextField`, because the
 * artboard keeps the label *above* the input inside one bordered box; a Material text field
 * floats that label into the border and would change the layout the screen was approved for.
 *
 * The field owns its own "has the operator been here yet" flag. Validation is therefore never
 * the caller's business: it cannot accidentally demand a field the operator has not reached,
 * and it cannot forget to ask once they have left one empty. A helper line, where given, only
 * appears while the field is not complaining — the two never stack.
 *
 * A read-only field (`readOnly = true`) is a value the operator may read but not enter. It is
 * rendered as a disabled input so it keeps the exact box every other field wears, minus the
 * cursor, the keyboard and the focus ring that would otherwise promise an editing affordance
 * this field does not have. Its clear button and its error line are suppressed with it: there
 * is nothing to empty, and nothing the operator could do about a value they cannot type.
 *
 * @param helper optional secondary line under the field, for a field whose provenance the
 *   operator should know about.
 * @param readOnly a value that is displayed rather than entered.
 */
@Composable
private fun ReceiverField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    @DrawableRes iconRes: Int,
    helper: String? = null,
    readOnly: Boolean = false,
    modifier: Modifier = Modifier
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasVisited by remember { mutableStateOf(false) }

    val invalid = !readOnly && wasVisited && !isFocused && value.isBlank()
    val ringWidth = if (invalid || isFocused) 2.dp else 1.dp
    val ringColor = when {
        invalid -> M3Error
        isFocused -> M3Primary
        else -> M3OutlineVariant
    }
    val labelColor = if (invalid) M3Error else M3OnSurfaceVariant
    val glyphTint = if (invalid) M3Error else M3OnSurfaceVariant
    val shape = RoundedCornerShape(12.dp)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            // A read-only value is shown through a disabled input: never editable, never
            // focusable, so no keyboard, cursor or primary focus ring can suggest otherwise.
            enabled = !readOnly,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            cursorBrush = SolidColor(M3Primary),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    isFocused = focusState.isFocused
                    if (focusState.isFocused) wasVisited = true
                },
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(shape)
                        .background(M3SurfaceContainerLowest)
                        .border(width = ringWidth, color = ringColor, shape = shape),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(width = 48.dp, height = 56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = iconRes),
                            contentDescription = null,
                            tint = glyphTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (invalid) FontWeight.Medium else FontWeight.Normal,
                            color = labelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = M3OutlineVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    }

                    // Trailing slot: the filled error glyph while the field is complaining,
                    // otherwise a way to empty a field that already holds something. The whole
                    // 48dp box is the target rather than the glyph itself, so the touch area
                    // stays at the size a fingertip needs. A read-only value gets neither —
                    // it stays only so every field keeps the same text column.
                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 56.dp)
                            .then(
                                if (readOnly || invalid || value.isEmpty()) {
                                    Modifier
                                } else {
                                    Modifier.clickable(
                                        onClickLabel = "Limpiar campo",
                                        onClick = { onValueChange("") }
                                    )
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            invalid -> Icon(
                                painter = painterResource(id = R.drawable.ic_error_fill),
                                contentDescription = null,
                                tint = M3Error,
                                modifier = Modifier.size(20.dp)
                            )

                            !readOnly && value.isNotEmpty() -> Icon(
                                painter = painterResource(id = R.drawable.ic_cancel),
                                contentDescription = null,
                                tint = M3OnSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        )

        if (invalid) {
            RequiredFieldError()
        } else if (helper != null) {
            FieldHelper(text = helper)
        }
    }
}

/** `Campo obligatorio` with the artboard's leading dot. */
@Composable
private fun RequiredFieldError() {
    Row(
        modifier = Modifier.padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(M3Error)
        )
        Text(
            text = "Campo obligatorio",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = M3Error
        )
    }
}

/**
 * Secondary line under a field that is not complaining.
 *
 * Used for the institution, which the operator finds already filled: without a word about
 * where that value came from, a prefilled box reads like a decision someone else made on
 * their behalf rather than the delivery point it actually is.
 */
@Composable
private fun FieldHelper(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = M3OnSurfaceVariant,
        modifier = Modifier.padding(horizontal = 12.dp)
    )
}

/**
 * Closing note that ties this step to the next one.
 *
 * The artboard worded this as a biometric check. The app performs none — step 7 captures a
 * signature drawn on the screen — so the note states that instead of implying a fingerprint
 * reader that does not exist.
 */
@Composable
private fun SignatureNextStepNote() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(M3SurfaceContainerLow)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(M3TertiaryFixed),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_gesture),
                contentDescription = null,
                tint = M3OnTertiaryFixed,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = buildAnnotatedString {
                append("La firma del receptor se captura en pantalla en el siguiente ")
                withStyle(
                    SpanStyle(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    append("paso (7 de 8)")
                }
                append(".")
            },
            style = MaterialTheme.typography.labelSmall,
            color = M3OnSurfaceVariant
        )
    }
}
