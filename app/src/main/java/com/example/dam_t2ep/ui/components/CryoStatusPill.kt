package com.example.dam_t2ep.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.ui.theme.AccentNormalDeep
import com.example.dam_t2ep.ui.theme.AccentNormalSurface
import com.example.dam_t2ep.ui.theme.AccentWarningDeepest
import com.example.dam_t2ep.ui.theme.AccentWarningSurface
import com.example.dam_t2ep.ui.theme.StatusExpiredContainer
import com.example.dam_t2ep.ui.theme.StatusExpiredContent

/**
 * Custody state of a package as shown on the route cards.
 *
 * Intentionally separate from [CryoStatusKind] in `StatusCapsule.kt`: that one is a
 * bordered, upper-cased capsule used by the delivery wizard, while the route screen
 * uses a borderless, title-case pill with a filled glyph.
 */
enum class CryoPillTone {
    NORMAL,
    WARNING,
    ALERT,
    BLOCKED
}

/**
 * Borderless status pill of the route inventory (`px-2.5 py-1 rounded-full`).
 *
 * Pass a *filled* (fill-1) glyph, matching the artboards.
 */
@Composable
fun CryoStatusPill(
    text: String,
    @DrawableRes iconRes: Int,
    tone: CryoPillTone,
    modifier: Modifier = Modifier
) {
    val container = pillContainerColor(tone)
    val content = pillContentColor(tone)

    Row(
        modifier = modifier
            .background(container, CircleShape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = content,
            maxLines = 1
        )
    }
}

@Composable
private fun pillContainerColor(tone: CryoPillTone): Color = when (tone) {
    CryoPillTone.NORMAL -> AccentNormalSurface
    CryoPillTone.WARNING -> AccentWarningSurface
    CryoPillTone.ALERT -> MaterialTheme.colorScheme.errorContainer
    CryoPillTone.BLOCKED -> StatusExpiredContainer
}

@Composable
private fun pillContentColor(tone: CryoPillTone): Color = when (tone) {
    CryoPillTone.NORMAL -> AccentNormalDeep
    CryoPillTone.WARNING -> AccentWarningDeepest
    CryoPillTone.ALERT -> MaterialTheme.colorScheme.error
    CryoPillTone.BLOCKED -> StatusExpiredContent
}
