package com.example.dam_t2ep.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ui.theme.CryoClinicalTeal
import com.example.dam_t2ep.ui.theme.CryoMedicalBlue
import com.example.dam_t2ep.ui.theme.CryoSpacing
import com.example.dam_t2ep.ui.theme.CryoTaglineGrey
import com.example.dam_t2ep.ui.theme.CryoType
import com.example.dam_t2ep.ui.theme.CryoWordmarkAccent

/*
 * CryoCustody brand components.
 *
 * The Stitch logo lockup is a vector symbol + wordmark + tagline + teal accent.
 * The symbol is shipped as a VectorDrawable (scales infinitely); the wordmark is
 * rendered as real text so it stays crisp, selectable and accessible at any size.
 *
 * Brand copy is intentionally kept in Spanish — it is the product's UI copy
 * ("Control y custodia de insumos médicos críticos"), not agent narration.
 */

/** Tagline shown under the wordmark in the official lockup. */
const val CRYO_TAGLINE = "Control y custodia de insumos médicos críticos"

/**
 * The CryoCustody symbol (shield + cross + snowflake + pin) on its own.
 * Use for app bars, launcher-style marks, compact headers and the splash.
 */
@Composable
fun CryoSymbol(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    contentDescription: String? = "CryoCustody"
) {
    Image(
        painter = painterResource(id = R.drawable.cryo_symbol),
        contentDescription = contentDescription,
        modifier = modifier.size(size)
    )
}

/**
 * The "CryoCustody" wordmark: "Cryo" in the lighter blue, "Custody" in the deep
 * medical blue, exactly as in the official lockup.
 */
@Composable
fun CryoWordmark(
    modifier: Modifier = Modifier,
    style: TextStyle = CryoType.wordmark
) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = CryoWordmarkAccent)) { append("Cryo") }
            withStyle(SpanStyle(color = CryoMedicalBlue)) { append("Custody") }
        },
        style = style,
        modifier = modifier
    )
}

/**
 * Full horizontal lockup: symbol on the left, wordmark + tagline + accent on the
 * right. This mirrors the Stitch "Logotipo Horizontal" screen.
 */
@Composable
fun CryoLogoLockup(
    modifier: Modifier = Modifier,
    symbolSize: Dp = 72.dp,
    showTagline: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CryoSymbol(size = symbolSize)
        Spacer(Modifier.width(CryoSpacing.sm + CryoSpacing.xs))

        Column {
            CryoWordmark()
            if (showTagline) {
                Spacer(Modifier.height(CryoSpacing.xs))
                Text(
                    text = CRYO_TAGLINE,
                    style = CryoType.tagline,
                    color = CryoTaglineGrey
                )
                Spacer(Modifier.height(CryoSpacing.sm))
                Box(
                    Modifier
                        .width(56.dp)
                        .height(3.dp)
                        .background(CryoClinicalTeal, RoundedCornerShape(percent = 50))
                )
            }
        }
    }
}

/**
 * Centered, stacked lockup: symbol above the wordmark and tagline.
 * Intended for the Splash and Login screens.
 */
@Composable
fun CryoLogoStacked(
    modifier: Modifier = Modifier,
    symbolSize: Dp = 120.dp,
    showTagline: Boolean = true
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CryoSymbol(size = symbolSize)
        Spacer(Modifier.height(CryoSpacing.md))
        CryoWordmark()
        if (showTagline) {
            Spacer(Modifier.height(CryoSpacing.sm))
            Text(
                text = CRYO_TAGLINE,
                style = CryoType.tagline,
                color = CryoTaglineGrey,
                textAlign = TextAlign.Center
            )
        }
    }
}
