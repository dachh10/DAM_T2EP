package com.example.dam_t2ep.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/*
 * CryoCustody theme.
 *
 * IMPORTANT: Dynamic color (Material You) is intentionally NOT used. The
 * previous template enabled it, which let Android 12+ override the brand
 * palette with the user's wallpaper colors. Clinical custody surfaces must keep
 * a fixed, auditable palette, so we always apply the brand scheme.
 *
 * The design system is LIGHT-only, therefore the app forces the light scheme
 * regardless of the system setting.
 */

private val CryoLightColorScheme = lightColorScheme(
    primary = M3Primary,
    onPrimary = M3OnPrimary,
    primaryContainer = M3PrimaryContainer,
    onPrimaryContainer = M3OnPrimaryContainer,
    inversePrimary = M3InversePrimary,

    secondary = M3Secondary,
    onSecondary = M3OnSecondary,
    secondaryContainer = M3SecondaryContainer,
    onSecondaryContainer = M3OnSecondaryContainer,

    tertiary = M3Tertiary,
    onTertiary = M3OnTertiary,
    tertiaryContainer = M3TertiaryContainer,
    onTertiaryContainer = M3OnTertiaryContainer,

    error = M3Error,
    onError = M3OnError,
    errorContainer = M3ErrorContainer,
    onErrorContainer = M3OnErrorContainer,

    background = M3Background,
    onBackground = M3OnBackground,

    surface = M3Surface,
    onSurface = M3OnSurface,
    surfaceVariant = M3SurfaceVariant,
    onSurfaceVariant = M3OnSurfaceVariant,
    surfaceTint = M3SurfaceTint,
    inverseSurface = M3InverseSurface,
    inverseOnSurface = M3InverseOnSurface,

    surfaceDim = M3SurfaceDim,
    surfaceBright = M3SurfaceBright,
    surfaceContainerLowest = M3SurfaceContainerLowest,
    surfaceContainerLow = M3SurfaceContainerLow,
    surfaceContainer = M3SurfaceContainer,
    surfaceContainerHigh = M3SurfaceContainerHigh,
    surfaceContainerHighest = M3SurfaceContainerHighest,

    outline = M3Outline,
    outlineVariant = M3OutlineVariant,

    primaryFixed = M3PrimaryFixed,
    primaryFixedDim = M3PrimaryFixedDim,
    onPrimaryFixed = M3OnPrimaryFixed,
    onPrimaryFixedVariant = M3OnPrimaryFixedVariant,

    secondaryFixed = M3SecondaryFixed,
    secondaryFixedDim = M3SecondaryFixedDim,
    onSecondaryFixed = M3OnSecondaryFixed,
    onSecondaryFixedVariant = M3OnSecondaryFixedVariant,

    tertiaryFixed = M3TertiaryFixed,
    tertiaryFixedDim = M3TertiaryFixedDim,
    onTertiaryFixed = M3OnTertiaryFixed,
    onTertiaryFixedVariant = M3OnTertiaryFixedVariant
)

@Composable
fun CryoCustodyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CryoLightColorScheme,
        typography = CryoTypography,
        shapes = CryoShapes,
        content = content
    )
}
