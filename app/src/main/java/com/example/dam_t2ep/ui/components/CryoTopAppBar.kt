package com.example.dam_t2ep.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ui.theme.ChromeDivider
import com.example.dam_t2ep.ui.theme.CryoClinicalTeal
import com.example.dam_t2ep.ui.theme.CryoElevation
import com.example.dam_t2ep.ui.theme.CryoMedicalBlue
import com.example.dam_t2ep.ui.theme.CryoSize
import com.example.dam_t2ep.ui.theme.CryoSpacing
import com.example.dam_t2ep.ui.theme.CryoSterileWhite
import com.example.dam_t2ep.ui.theme.CryoTaglineGrey

/**
 * Brand top app bar of the three top-level destinations (Inicio, Reportes,
 * "Acerca de"). It replaces the ad-hoc header the dashboard used to build inline.
 *
 * Ported from the Stitch artboard "Material 3 Top App Bar - CryoCustody", whose
 * white bar measures 128px of a 720px-wide canvas, i.e. 64dp at the design's 2x
 * scale. The bar carries the app's identity — logo, wordmark and the name of the
 * destination — while the trailing slot carries whatever state that destination
 * needs.
 *
 * Three deliberate deviations from the artboard:
 *
 * 1. The artboard draws a notification button with an unread badge. The app has no
 *    notifications, so a red dot would advertise items that cannot exist. It is not
 *    drawn at all, the same call made for the invented "Cancelar proceso" action.
 * 2. The logo is [R.drawable.cryo_symbol], already vectorised from this same design,
 *    instead of re-tracing the artboard's inline symbol: one logo for the whole app.
 * 3. The avatar's initials are computed from the signed-in operator. The artboard's
 *    "CM" is placeholder copy and never reaches a real screen.
 *
 * Type sizes come from the shared scale rather than being re-declared here, so the
 * bar cannot drift from the rest of the app: [MaterialTheme.typography.headlineSmall]
 * is 20/700 for the wordmark and `bodySmall` is 12/400 for the destination name,
 * both matching the artboard's 40px and 24px font sizes.
 *
 * @param subtitle name of the destination being shown, under the wordmark.
 * @param operatorName full name of the signed-in operator, used for the avatar.
 * @param trailing extra content rendered before the avatar (e.g. the dashboard's
 *   offline chip). Kept as a slot because only the dashboard tracks connectivity.
 */
@Composable
fun CryoTopAppBar(
    subtitle: String,
    operatorName: String,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = CryoElevation.card
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(64.dp)
                    .padding(horizontal = CryoSpacing.margin),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CryoSpacing.sm)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.cryo_symbol),
                    contentDescription = null,
                    modifier = Modifier.size(36.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CryoCustody",
                        style = MaterialTheme.typography.headlineSmall,
                        color = CryoMedicalBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = CryoTaglineGrey,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                trailing?.invoke()

                CryoOperatorAvatar(name = operatorName)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(CryoSize.hairline)
                    .background(ChromeDivider)
            )
        }
    }
}

/**
 * Round operator avatar of the top app bar: 40dp, clinical teal, white initials.
 *
 * The white ring is part of the artboard. On the bar's white surface it is
 * invisible; it is kept because it is what separates the avatar from any other
 * surface the component is later placed on.
 */
@Composable
fun CryoOperatorAvatar(name: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(CryoClinicalTeal)
            .border(1.5.dp, CryoSterileWhite, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = operatorInitials(name),
            style = MaterialTheme.typography.titleSmall,
            color = CryoSterileWhite,
            maxLines = 1
        )
    }
}

/**
 * First and last initial of a person's name ("Carla Mendoza" -> "CM",
 * "Diego Adrian Corral Hernandez" -> "DH").
 *
 * The last word is the second initial on purpose. Taking the first two words
 * instead would turn a four-word Spanish name into the initials of two given
 * names, which reads as a different person on an avatar that carries no full name.
 * A single-word name falls back to its one initial, and a blank name to "?".
 */
fun operatorInitials(name: String): String {
    val words = name.trim().split(' ').filter { part -> part.isNotBlank() }
    val first = words.firstOrNull()?.first()?.uppercaseChar() ?: return "?"

    if (words.size == 1) return first.toString()

    val last = words.last().first().uppercaseChar()
    return "$first$last"
}
