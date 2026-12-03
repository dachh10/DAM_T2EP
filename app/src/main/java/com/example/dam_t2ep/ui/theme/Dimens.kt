package com.example.dam_t2ep.ui.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * CryoCustody spacing & elevation tokens.
 *
 * Everything adheres to an absolute 8dp base grid; 4dp is used exclusively for
 * compact micro-labels, inline badge padding and dense telemetry.
 *
 * Touch ergonomics: every interactive control keeps an unbroken bounding box of
 * at least 48dp x 48dp, regardless of its visual size (gloved/stressed use).
 */

object CryoSpacing {
    /** 4dp — micro labels, badge padding, dense telemetry. */
    val xs: Dp = 4.dp

    /** 8dp — base rhythm unit. */
    val sm: Dp = 8.dp

    /** 16dp — default component/section padding. */
    val md: Dp = 16.dp

    /** 24dp — section separation. */
    val lg: Dp = 24.dp

    /** 32dp — large block separation. */
    val xl: Dp = 32.dp

    /** 48dp — hero separation. */
    val xxl: Dp = 48.dp

    // Layout grid (compact / mobile)
    /** 16dp screen margin. */
    val margin: Dp = 16.dp

    /** 12dp gutter between cards in a stack. */
    val gutter: Dp = 12.dp
}

object CryoSize {
    /** Mandatory minimum interactive target. */
    val touchTarget: Dp = 48.dp

    /** Primary action button height. */
    val primaryButton: Dp = 56.dp

    /** Secondary/outline button height. */
    val secondaryButton: Dp = 48.dp

    /** Input field height. */
    val inputField: Dp = 56.dp

    /** List row minimum height (rapid touch selection). */
    val listRow: Dp = 64.dp

    /** Structural outline width for containers (1px hairline). */
    val hairline: Dp = 1.dp

    /** Emphasis border for warnings (2px). */
    val emphasisBorder: Dp = 2.dp
}

object CryoElevation {
    /** Level 0 — canvas base: no elevation. */
    val canvas: Dp = 0.dp

    /** Level 1 — clinical container cards. */
    val card: Dp = 1.dp

    /** Level 2 — active transfer / floating scanners / toolbars. */
    val floating: Dp = 3.dp

    /** Level 3 — emergency modals / breach interrupters. */
    val modal: Dp = 6.dp
}
