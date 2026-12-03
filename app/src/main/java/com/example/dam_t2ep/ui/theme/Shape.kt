package com.example.dam_t2ep.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/*
 * CryoCustody shape system.
 *
 * Balance derived from modern medical hardware: clean rounded containers paired
 * with fully pill-shaped actionable controls.
 *
 * - Cards / data modules .... 16dp
 * - Buttons / chips ......... 28dp (pill at 48–56dp heights)
 * - Input fields ............ 12dp
 * - Micro badges ............ 8dp
 */

val CryoShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),       // micro badges & status tags
    medium = RoundedCornerShape(12.dp),     // input fields
    large = RoundedCornerShape(16.dp),      // cards & data modules
    extraLarge = RoundedCornerShape(28.dp)  // buttons & chips (pill)
)

/** Dedicated pill radius for actionable controls (buttons, filter chips). */
val CryoPillShape = RoundedCornerShape(28.dp)

/** Fully rounded pill — avatars, icon buttons, circular gauges. */
val CryoCircleShape = RoundedCornerShape(percent = 50)
