package com.example.dam_t2ep.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ui.theme.CryoSize
import com.example.dam_t2ep.ui.theme.CryoSpacing
import com.example.dam_t2ep.ui.theme.StatusAlertBorder
import com.example.dam_t2ep.ui.theme.StatusAlertContainer
import com.example.dam_t2ep.ui.theme.StatusAlertContent
import com.example.dam_t2ep.ui.theme.StatusInfoBorder
import com.example.dam_t2ep.ui.theme.StatusInfoContainer
import com.example.dam_t2ep.ui.theme.StatusInfoContent

/*
 * Full-width inline notice.
 *
 * Same design-system rule as StatusCapsule: an icon and explicit text always
 * accompany the colour, so the meaning survives without colour perception.
 */

/** Generic inline notice. Prefer [ErrorBanner] / [InfoBanner] over calling this directly. */
@Composable
fun CryoBanner(
    message: String,
    container: Color,
    border: Color,
    content: Color,
    iconRes: Int,
    modifier: Modifier = Modifier
) {
    val shape = MaterialTheme.shapes.medium

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(container, shape)
            .border(CryoSize.hairline, border, shape)
            .padding(CryoSpacing.md),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(CryoSpacing.sm)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = content,
            modifier = Modifier.padding(top = 1.dp)
        )
    }
}

/** Blocking problem feedback — rejected credentials, failed registration. */
@Composable
fun ErrorBanner(message: String, modifier: Modifier = Modifier) {
    CryoBanner(
        message = message,
        container = StatusAlertContainer,
        border = StatusAlertBorder,
        content = StatusAlertContent,
        iconRes = R.drawable.ic_status_alert,
        modifier = modifier
    )
}

/** Non-blocking guidance — offline notice, calibration reminder, handoff info. */
@Composable
fun InfoBanner(message: String, modifier: Modifier = Modifier) {
    CryoBanner(
        message = message,
        container = StatusInfoContainer,
        border = StatusInfoBorder,
        content = StatusInfoContent,
        iconRes = R.drawable.ic_status_info,
        modifier = modifier
    )
}
