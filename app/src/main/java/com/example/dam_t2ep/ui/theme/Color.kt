package com.example.dam_t2ep.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * CryoCustody Clinical Custody — color tokens.
 *
 * Source of truth: Stitch design system `CryoCustody Clinical Custody`
 * (asset a52ab1bd0b504d1d88d4a46644b9a1f2).
 *
 * Do NOT hardcode raw hex values in screens. Use `MaterialTheme.colorScheme.*`
 * for standard roles or the `CryoColors` / `CustodyStatusColors` extensions
 * defined below for domain-specific tokens.
 */

// ---------------------------------------------------------------------------
// Brand core
// ---------------------------------------------------------------------------

/** Deep Medical Blue — primary brand color (buttons, app bars, custody seals). */
val CryoMedicalBlue = Color(0xFF0B5FA5)

/** Deep Clinical Teal — secondary brand color (cryogenic telemetry, safe loops). */
val CryoClinicalTeal = Color(0xFF00897B)

/** Diagnostic Blue — tertiary accent (calibration logs, maintenance notices). */
val CryoDiagnosticBlue = Color(0xFF0288D1)

/** Sterile white — canvas base. */
val CryoSterileWhite = Color(0xFFFFFFFF)

/** Clinical tinted surface (level 1 container fill). */
val CryoSurfaceTinted = Color(0xFFF7FAFC)

/** High-emphasis telemetry container. */
val CryoSurfaceHighEmphasis = Color(0xFFEDF3F8)

/** Structural separation outline for containers. */
val CryoStructuralOutline = Color(0xFFE1E7EC)

/** Deep carbon — high-contrast primary text. */
val CryoOnSurface = Color(0xFF1A1C1E)

/** Secondary text / metadata / lot numbers / timestamps. */
val CryoOnSurfaceVariant = Color(0xFF43474E)

/** Standard outline / divider. */
val CryoOutline = Color(0xFFC4C7C5)

// Logo-only tokens (taken verbatim from the Stitch logo lockup SVG).
/** Lighter blue used for the "Cryo" half of the wordmark. */
val CryoWordmarkAccent = Color(0xFF1E77C2)

/** Neutral grey of the logo tagline. */
val CryoTaglineGrey = Color(0xFF5F6368)

// ---------------------------------------------------------------------------
// Material 3 role palette (light) — from the design system `namedColors`
// ---------------------------------------------------------------------------

val M3Primary = Color(0xFF00477F)
val M3OnPrimary = Color(0xFFFFFFFF)
val M3PrimaryContainer = Color(0xFF0B5FA5)
val M3OnPrimaryContainer = Color(0xFFBFD9FF)
val M3InversePrimary = Color(0xFFA2C9FF)

val M3Secondary = Color(0xFF006B5F)
val M3OnSecondary = Color(0xFFFFFFFF)
val M3SecondaryContainer = Color(0xFF8DF5E4)
val M3OnSecondaryContainer = Color(0xFF007165)

val M3Tertiary = Color(0xFF004974)
val M3OnTertiary = Color(0xFFFFFFFF)
val M3TertiaryContainer = Color(0xFF006298)
val M3OnTertiaryContainer = Color(0xFFB7DBFF)

val M3Error = Color(0xFFBA1A1A)
val M3OnError = Color(0xFFFFFFFF)
val M3ErrorContainer = Color(0xFFFFDAD6)
val M3OnErrorContainer = Color(0xFF93000A)

val M3Background = Color(0xFFF9F9FC)
val M3OnBackground = Color(0xFF1A1C1E)

val M3Surface = Color(0xFFF9F9FC)
val M3OnSurface = Color(0xFF1A1C1E)
val M3SurfaceVariant = Color(0xFFE2E2E5)
val M3OnSurfaceVariant = Color(0xFF414751)
val M3SurfaceDim = Color(0xFFDADADC)
val M3SurfaceBright = Color(0xFFF9F9FC)

val M3SurfaceContainerLowest = Color(0xFFFFFFFF)
val M3SurfaceContainerLow = Color(0xFFF3F3F6)
val M3SurfaceContainer = Color(0xFFEEEEF0)
val M3SurfaceContainerHigh = Color(0xFFE8E8EA)
val M3SurfaceContainerHighest = Color(0xFFE2E2E5)

val M3Outline = Color(0xFF727782)
val M3OutlineVariant = Color(0xFFC1C7D2)

val M3InverseSurface = Color(0xFF2F3133)
val M3InverseOnSurface = Color(0xFFF0F0F3)
val M3SurfaceTint = Color(0xFF0E60A6)

val M3PrimaryFixed = Color(0xFFD3E4FF)
val M3PrimaryFixedDim = Color(0xFFA2C9FF)
val M3OnPrimaryFixed = Color(0xFF001C38)
val M3OnPrimaryFixedVariant = Color(0xFF004881)

val M3SecondaryFixed = Color(0xFF8DF5E4)
val M3SecondaryFixedDim = Color(0xFF70D8C8)
val M3OnSecondaryFixed = Color(0xFF00201C)
val M3OnSecondaryFixedVariant = Color(0xFF005048)

val M3TertiaryFixed = Color(0xFFCEE5FF)
val M3TertiaryFixedDim = Color(0xFF96CCFF)
val M3OnTertiaryFixed = Color(0xFF001D32)
val M3OnTertiaryFixedVariant = Color(0xFF004A75)

// ---------------------------------------------------------------------------
// Custody status / telemetry palette (domain semantics)
// Each state = container fill + border + text/icon.
// ---------------------------------------------------------------------------

// Normal — within thresholds
val StatusNormalContainer = Color(0xFFE8F5E9)
val StatusNormalBorder = Color(0xFFA5D6A7)
val StatusNormalContent = Color(0xFF1B5E20)

// Secondary fill of the same family: the icon circle and the status chip of the
// "Ubicación válida" card in the step-4 artboard use this exact value, and it is
// the one tint the group was still missing.
val StatusNormalSoft = Color(0xFFC8E6C9)

// Warning — predictive deviation / approaching deadline
val StatusWarningContainer = Color(0xFFFFF8E1)
val StatusWarningBorder = Color(0xFFFFE082)
val StatusWarningContent = Color(0xFFE65100)

// Alert — immediate breach / active excursion
val StatusAlertContainer = Color(0xFFFFEBEE)
val StatusAlertBorder = Color(0xFFEF9A9A)
val StatusAlertContent = Color(0xFFB71C1C)

// Expired — insumo invalidated, integrity compromised
val StatusExpiredContainer = Color(0xFFFFCDD2)
val StatusExpiredBorder = Color(0xFF7F0000)
val StatusExpiredContent = Color(0xFF7F0000)

// Info — calibration logs, maintenance notices, handoff records
val StatusInfoContainer = Color(0xFFE1F5FE)
val StatusInfoBorder = Color(0xFF81D4FA)
val StatusInfoContent = Color(0xFF01579B)

// Solid semantic accents (icons, gauges, accents)
val SemanticNormal = Color(0xFF2E7D32)
val SemanticWarning = Color(0xFFF9A825)
val SemanticAlert = Color(0xFFC62828)
val SemanticExpired = Color(0xFF7F0000)
val SemanticInfo = Color(0xFF0288D1)

// ---------------------------------------------------------------------------
// Route inventory accents (Tailwind scale, taken verbatim from the Stitch
// "Mis entregas" artboards).
//
// The dashboard package cards use Tailwind's emerald/amber scales rather than the
// M3 status roles above, so they are declared as their own tokens instead of
// being approximated by the nearest theme role. Several of these pairs already
// coincide with the status palette (StatusExpired* above is byte-identical to the
// artboard's blocked card), which confirms both come from the same source.
// ---------------------------------------------------------------------------

// "Normal" — package comfortably inside its custody window.
val AccentNormalSurface = Color(0xFFECFDF5) // emerald-50
val AccentNormalSolid = Color(0xFF059669) // emerald-600
val AccentNormalContent = Color(0xFF047857) // emerald-700
val AccentNormalDeep = Color(0xFF065F46) // emerald-800

// "Caducidad próxima" — closing in on the custody deadline.
val AccentWarningSurface = Color(0xFFFFFBEB) // amber-50
val AccentWarningSoft = Color(0xFFFEF3C7) // amber-100
val AccentWarningDot = Color(0xFFF59E0B) // amber-500
val AccentWarningSolid = Color(0xFFD97706) // amber-600
val AccentWarningContent = Color(0xFFB45309) // amber-700
val AccentWarningDeep = Color(0xFF92400E) // amber-800
val AccentWarningDeepest = Color(0xFF78350F) // amber-900

// ---------------------------------------------------------------------------
// App chrome — top app bar + bottom navigation bar
//
// Both values are taken verbatim from the Stitch artboards "Material 3 Top App
// Bar - CryoCustody" (128px bar = 64dp) and "CryoCustody - Bottom Navigation Bar
// (Material 3)" (160px bar = 80dp, 128x64px active pill = 64x32dp).
//
// Every other colour in either bar already matches an existing token byte for
// byte — 0B5FA5 = CryoMedicalBlue, 5F6368 = CryoTaglineGrey, 00897B =
// CryoClinicalTeal, 1A1C1E = CryoOnSurface, FFFFFF =
// M3SurfaceContainerLowest — so only the two values the palette was missing are
// declared here, instead of approximating them with M3OutlineVariant (0xC1C7D2)
// or M3PrimaryFixed (0xD3E4FF), which are visibly different.
// ---------------------------------------------------------------------------

/** 1dp rule that separates the top app bar and the navigation bar from the content. */
val ChromeDivider = Color(0xFFE0E2E6)

/** Fill of the active destination pill of the bottom navigation bar. */
val ChromeActiveIndicator = Color(0xFFE1F0FA)
