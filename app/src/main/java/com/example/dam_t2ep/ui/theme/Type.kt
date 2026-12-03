package com.example.dam_t2ep.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.dam_t2ep.R

/*
 * CryoCustody typography.
 *
 * The design system specifies **Roboto Flex** for headlines, body and labels.
 * The font is bundled in `res/font/roboto_flex.ttf` (variable font) so the app
 * renders identically on every OEM/Android version instead of relying on the
 * device's system sans (which varies across vendors).
 */

// Roboto Flex is a variable font: each weight is expressed through the `wght`
// variation axis, which is still an experimental text API in Compose.
@OptIn(ExperimentalTextApi::class)
private fun robotoFlex(weight: FontWeight): Font = Font(
    resId = R.font.roboto_flex,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

val CryoFontFamily = FontFamily(
    robotoFlex(FontWeight.Normal),   // 400
    robotoFlex(FontWeight.Medium),   // 500
    robotoFlex(FontWeight.SemiBold), // 600
    robotoFlex(FontWeight.Bold),     // 700
    robotoFlex(FontWeight.ExtraBold) // 800
)

/**
 * Type scale mapped 1:1 from the design system tokens onto Material 3 slots.
 * Reference: design system `typography` block (display-lg … label-sm).
 */
val CryoTypography = Typography(
    // display-lg 44 / 700 / 52 / -0.5
    displayLarge = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 52.sp,
        letterSpacing = (-0.5).sp
    ),
    // display-md 36 / 700 / 44 / -0.25
    displayMedium = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.25).sp
    ),
    // headline-lg 32 / 700 / 40
    displaySmall = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp
    ),

    // headline-lg 32 / 700 / 40
    headlineLarge = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp
    ),
    // headline-md 24 / 700 / 32
    headlineMedium = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp
    ),
    // headline-sm 20 / 700 / 28
    headlineSmall = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),

    // title-lg 18 / 600 / 24
    titleLarge = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    // title-md 16 / 600 / 24 / 0.15
    titleMedium = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    // label-lg 14 / 600 / 20 / 0.1
    titleSmall = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),

    // body-lg 16 / 400 / 24 / 0.15
    bodyLarge = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp
    ),
    // body-md 14 / 400 / 20 / 0.25
    bodyMedium = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.25.sp
    ),
    // 12 / 400 / 16 (not in the design system; sensible default)
    bodySmall = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),

    // label-lg 14 / 600 / 20 / 0.1
    labelLarge = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    // label-md 12 / 600 / 16 / 0.5
    labelMedium = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    ),
    // label-sm 11 / 500 / 14 / 0.5
    labelSmall = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.5.sp
    )
)

/**
 * Extra styles that do not map onto a Material 3 slot.
 * Use as `CryoType.headlineMobile`, `CryoType.wordmark`, etc.
 */
object CryoType {
    /** headline-lg-mobile 26 / 700 / 32 — the mobile-first screen title. */
    val headlineMobile = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp
    )

    /** CryoCustody wordmark (matches the Stitch logo lockup). */
    val wordmark = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        letterSpacing = (-0.5).sp
    )

    /** Tagline under the wordmark: "Control y custodia de insumos médicos críticos". */
    val tagline = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    )

    /** Tabular-figures style for temperatures, lot numbers and timestamps. */
    val telemetry = TextStyle(
        fontFamily = CryoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 24.sp
    )
}
