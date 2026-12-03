package com.example.dam_t2ep.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ui.theme.StatusAlertBorder
import com.example.dam_t2ep.ui.theme.StatusAlertContainer
import com.example.dam_t2ep.ui.theme.StatusAlertContent
import com.example.dam_t2ep.ui.theme.StatusExpiredBorder
import com.example.dam_t2ep.ui.theme.StatusExpiredContainer
import com.example.dam_t2ep.ui.theme.StatusExpiredContent
import com.example.dam_t2ep.ui.theme.StatusInfoBorder
import com.example.dam_t2ep.ui.theme.StatusInfoContainer
import com.example.dam_t2ep.ui.theme.StatusInfoContent
import com.example.dam_t2ep.ui.theme.StatusNormalBorder
import com.example.dam_t2ep.ui.theme.StatusNormalContainer
import com.example.dam_t2ep.ui.theme.StatusNormalContent
import com.example.dam_t2ep.ui.theme.StatusWarningBorder
import com.example.dam_t2ep.ui.theme.StatusWarningContainer
import com.example.dam_t2ep.ui.theme.StatusWarningContent

/*
 * Status capsule / telemetry badge.
 *
 * Design system rule: every indicator pairs a semantic icon, a high-contrast
 * text label and a tinted container fill with a structural border. Colour is
 * never the only signal — an icon and explicit text always accompany it.
 *
 * Display-only component: it is a label, not an interactive control, so it is
 * exempt from the 48dp touch-target rule. If a screen makes a capsule clickable,
 * that screen must enforce the minimum touch envelope around it.
 */

/** The five custody/telemetry states defined by the design system. */
enum class CryoStatusKind {
    /** Temperature and seal integrity within acceptable thresholds. */
    NORMAL,

    /** Predictive deviation warning, approaching custody transfer deadline. */
    WARNING,

    /** Immediate breach, active thermal excursion or unauthorized access. */
    ALERT,

    /** Insumo invalidated, biological integrity compromised. */
    EXPIRED,

    /** Calibration logs, maintenance notices, handoff records. */
    INFO
}

private data class StatusVisuals(
    val container: Color,
    val border: Color,
    val content: Color,
    val iconRes: Int,
    val borderWidth: Dp
)

private fun visualsFor(kind: CryoStatusKind): StatusVisuals = when (kind) {
    CryoStatusKind.NORMAL -> StatusVisuals(
        container = StatusNormalContainer,
        border = StatusNormalBorder,
        content = StatusNormalContent,
        iconRes = R.drawable.ic_status_normal,
        borderWidth = 1.dp
    )

    CryoStatusKind.WARNING -> StatusVisuals(
        container = StatusWarningContainer,
        border = StatusWarningBorder,
        content = StatusWarningContent,
        iconRes = R.drawable.ic_status_warning,
        borderWidth = 1.dp
    )

    CryoStatusKind.ALERT -> StatusVisuals(
        container = StatusAlertContainer,
        border = StatusAlertBorder,
        content = StatusAlertContent,
        iconRes = R.drawable.ic_status_alert,
        borderWidth = 1.5.dp
    )

    CryoStatusKind.EXPIRED -> StatusVisuals(
        container = StatusExpiredContainer,
        border = StatusExpiredBorder,
        content = StatusExpiredContent,
        iconRes = R.drawable.ic_status_expired,
        borderWidth = 2.dp
    )

    CryoStatusKind.INFO -> StatusVisuals(
        container = StatusInfoContainer,
        border = StatusInfoBorder,
        content = StatusInfoContent,
        iconRes = R.drawable.ic_status_info,
        borderWidth = 1.dp
    )
}

/**
 * Renders a status/telemetry capsule.
 *
 * @param label human-readable text, rendered upper-case with label tracking.
 * @param kind semantic state driving icon, fill, border and text colour.
 * @param showIcon whether to render the leading semantic icon.
 */
@Composable
fun StatusCapsule(
    label: String,
    kind: CryoStatusKind,
    modifier: Modifier = Modifier,
    showIcon: Boolean = true
) {
    val visuals = visualsFor(kind)
    val shape = MaterialTheme.shapes.small // micro-badge / status tag: 8dp

    Row(
        modifier = modifier
            .clip(shape)
            .background(visuals.container, shape)
            .border(visuals.borderWidth, visuals.border, shape)
            .defaultMinSize(minHeight = 24.dp)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (showIcon) {
            Icon(
                painter = painterResource(id = visuals.iconRes),
                contentDescription = null, // the text label already conveys the state
                tint = visuals.content,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = visuals.content
        )
    }
}
