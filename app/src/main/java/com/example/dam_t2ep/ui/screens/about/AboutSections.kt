package com.example.dam_t2ep.ui.screens.about

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ui.components.CryoLogoStacked
import com.example.dam_t2ep.ui.theme.CryoElevation
import com.example.dam_t2ep.ui.theme.CryoPillShape
import com.example.dam_t2ep.ui.theme.CryoShapes
import com.example.dam_t2ep.ui.theme.CryoSize
import com.example.dam_t2ep.ui.theme.CryoSpacing

/*
 * Sections of the About screen ("Acerca de").
 *
 * The screen is static identification data, so every block is a plain composable
 * with the values handed in — no view model, no database read, nothing to fail.
 */

/** One labelled entry of an [AboutSection]: the caption and the fact under it. */
data class AboutRow(
    @param:DrawableRes val iconRes: Int,
    val label: String,
    val value: String
)

/**
 * Brand block at the top: the official lockup plus the version.
 *
 * The artboard adds a "GxP · 21 CFR Part 11" badge under the version. The app
 * certifies nothing, so the badge is dropped rather than faked; the version is
 * the only claim the block makes, and it comes from [com.example.dam_t2ep.util.AppInfo].
 */
@Composable
fun AboutHero(
    versionLabel: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CryoShapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = CryoElevation.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CryoSpacing.md, vertical = CryoSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CryoLogoStacked(symbolSize = 72.dp)

            Spacer(modifier = Modifier.height(CryoSpacing.md))

            Box(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, CryoPillShape)
                    .padding(horizontal = CryoSpacing.sm + CryoSpacing.xs, vertical = CryoSpacing.xs)
            ) {
                Text(
                    text = versionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * A captioned block of rows.
 *
 * Rows are separated by a hairline drawn inside the card, so the divider can never
 * dangle under the last entry.
 */
@Composable
fun AboutSection(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    rows: List<AboutRow>,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CryoSpacing.sm)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.height(CryoSpacing.xs))

        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(CryoSpacing.sm + CryoSpacing.xs))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CryoShapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shadowElevation = CryoElevation.card
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                rows.forEachIndexed { index, row ->
                    if (index > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = CryoSpacing.md)
                                .height(CryoSize.hairline)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                    }
                    AboutInfoRow(
                        iconRes = row.iconRes,
                        label = row.label,
                        value = row.value
                    )
                }
            }
        }
    }
}

/** One row of an [AboutSection]: tile icon, small caption, and the value under it. */
@Composable
private fun AboutInfoRow(
    @DrawableRes iconRes: Int,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(CryoSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(CryoSpacing.gutter)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, CryoShapes.medium),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/**
 * Sign-out block.
 *
 * The artboard explains the action with "se sellará el almacén criptográfico local
 * y se generará una firma de auditoría digital". The app does neither: it drops the
 * in-memory session and returns to Login, leaving the stored deliveries untouched.
 * [caption] says that instead.
 */
@Composable
fun AboutLogoutCard(
    caption: String,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CryoShapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = CryoElevation.card
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CryoSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CryoSpacing.md)
        ) {
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CryoSize.primaryButton)
                    .clickable(onClick = onLogout),
                shape = CryoPillShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = CryoSize.hairline,
                    color = MaterialTheme.colorScheme.outline
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CryoSpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_logout),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(CryoSpacing.sm))
                    Text(
                        text = "Cerrar sesión de operador",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
