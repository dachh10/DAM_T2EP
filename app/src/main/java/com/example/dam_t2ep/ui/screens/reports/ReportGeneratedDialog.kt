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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ui.theme.CryoElevation
import com.example.dam_t2ep.ui.theme.CryoPillShape
import com.example.dam_t2ep.ui.theme.CryoShapes
import com.example.dam_t2ep.ui.theme.CryoSize
import com.example.dam_t2ep.ui.theme.CryoSpacing
import com.example.dam_t2ep.ui.theme.StatusNormalContainer
import com.example.dam_t2ep.ui.theme.StatusNormalContent

/**
 * Confirmation of the document that was just written, and the way out of it.
 *
 * The write itself is synchronous, so by the time this appears the file already exists: the modal
 * reports a fact and never a progress. That is also why it has no progress bar and no cancel action
 * - there is nothing left to cancel, and a button that pretends otherwise would be the only
 * dishonest control on the screen.
 *
 * It stays a modal instead of a plain confirmation strip because the document is the product of the
 * three previous steps, and the operator should have to acknowledge it before moving on: what to do
 * with it (share it, open it, or leave it) is a decision, not a notice.
 *
 * @param fileName the file as it was actually written. Read from the file and never rebuilt from
 *   the scope, so the name on screen is the name on disk.
 * @param onShare hands the document to another app.
 * @param onOpen opens the document with the device's PDF viewer.
 * @param onClose drops the document from the screen's state. It is also the handler for the back
 *   gesture and for a tap outside the card.
 */
@Composable
fun ReportGeneratedDialog(
    fileName: String,
    onShare: () -> Unit,
    onOpen: () -> Unit,
    onClose: () -> Unit
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = CryoShapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shadowElevation = CryoElevation.modal,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CryoSpacing.lg)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(CryoSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(StatusNormalContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_check_circle_fill),
                        contentDescription = null,
                        tint = StatusNormalContent,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(CryoSpacing.md))
                Text(
                    text = "Reporte generado",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(CryoSpacing.xs))
                Text(
                    text = "El documento quedó escrito con las actas de este alcance.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(CryoSpacing.md))
                Surface(
                    shape = CryoShapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        CryoSize.hairline,
                        MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CryoSpacing.sm, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CryoSpacing.sm)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_description),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = fileName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(CryoSpacing.md))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CryoSpacing.xs)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_lock),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Documento con las firmas de recepción registradas",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(CryoSpacing.xs))
                Text(
                    text = "Confidencial. Contiene las identidades de los receptores y las " +
                        "lecturas de temperatura de cada entrega.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(CryoSpacing.lg))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CryoSize.hairline)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
                Spacer(modifier = Modifier.height(CryoSpacing.lg))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CryoSpacing.sm)
                ) {
                    ReportDialogAction(
                        label = "Compartir",
                        iconRes = R.drawable.ic_share,
                        filled = false,
                        onClick = onShare,
                        modifier = Modifier.weight(1f)
                    )
                    ReportDialogAction(
                        label = "Abrir",
                        iconRes = R.drawable.ic_visibility,
                        filled = true,
                        onClick = onOpen,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(CryoSpacing.xs))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(CryoSize.touchTarget)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Cerrar",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

/** One action of the modal: filled for the primary one, outlined for the secondary. */
@Composable
private fun ReportDialogAction(
    label: String,
    iconRes: Int,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CryoPillShape,
        color = if (filled) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = if (filled) {
            null
        } else {
            BorderStroke(CryoSize.hairline, MaterialTheme.colorScheme.outlineVariant)
        },
        modifier = modifier
            .height(CryoSize.secondaryButton)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = if (filled) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.primary
                },
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(CryoSpacing.sm))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (filled) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.primary
                },
                maxLines = 1
            )
        }
    }
}
