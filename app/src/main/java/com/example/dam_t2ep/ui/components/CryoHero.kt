package com.example.dam_t2ep.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * CryoCustody auth hero canopy.
 *
 * Verbatim from the LOGINOPENCODE artboard:
 *
 *   <div class="w-full h-64 bg-gradient-to-b from-primary-container via-primary
 *               to-secondary flex ... items-center justify-center relative overflow-hidden">
 *     <div class="absolute w-72 h-72 rounded-full bg-white/5 blur-2xl"></div>
 *     <div class="absolute w-44 h-44 rounded-full border border-white/10"></div>
 *     <div class="relative z-10 w-24 h-24 rounded-full bg-white/10 backdrop-blur-sm">
 *       <svg class="w-16 h-16">…</svg>
 *     </div>
 *   </div>
 *
 * Mapping: h-64 = 256dp · w-72 = 288dp · w-44 = 176dp · w-24 = 96dp · w-16 = 64dp.
 *
 * The artboard's ambient glow is a `blur-2xl` (40px) disc of 5% white. Compose's
 * `Modifier.blur` requires API 31 and the project's minSdk is 26, so the glow is
 * expressed as an equivalent soft radial gradient — the same falloff, on every
 * supported API level, with no dependency added.
 *
 * Motion (device-review addition, not in the source board): the emblem pops in on
 * a soft spring when the canopy first composes, and the concentric hairline ring
 * breathes slowly. Both are transform-only, so they cost no layout pass.
 */

/** Login canopy height (`h-64`). */
val CryoHeroHeight: Dp = 256.dp

/** How far the white sheet rides up over the canopy (`-mt-8`). */
val CryoHeroOverlap: Dp = 32.dp

/** Top corner radius of the sheet (`rounded-t-[32px]`). */
val CryoSheetCorner: Dp = 32.dp

/**
 * The gradient brand canopy shared by the auth screens.
 *
 * @param emblemRes      VectorDrawable for the centred shield emblem.
 * @param height         `256dp` for login (`h-64`), `176dp` for register.
 * @param emblemDiscSize Disc behind the emblem (`w-24` = 96dp on login).
 * @param emblemSize     The emblem itself (`w-16` = 64dp on login).
 * @param showAmbient    Toggle the ambient decoration.
 */
@Composable
fun CryoAuthHero(
    emblemRes: Int,
    modifier: Modifier = Modifier,
    height: Dp = CryoHeroHeight,
    emblemDiscSize: Dp = 96.dp,
    emblemSize: Dp = 64.dp,
    showAmbient: Boolean = true
) {
    // One-shot emblem entrance.
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val emblemScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.82f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "emblemScale"
    )
    val emblemAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
        label = "emblemAlpha"
    )

    // Slow breath on the concentric ring.
    val breath by rememberInfiniteTransition(label = "hero").animateFloat(
        initialValue = 1f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Reverse),
        label = "breath"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clipToBounds()
            .background(
                Brush.verticalGradient(
                    0f to MaterialTheme.colorScheme.primaryContainer,
                    0.5f to MaterialTheme.colorScheme.primary,
                    1f to MaterialTheme.colorScheme.secondary
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (showAmbient) {
            // `bg-white/5 blur-2xl` — soft radial falloff, API-independent.
            Box(
                modifier = Modifier
                    .size(288.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                Color.White.copy(alpha = 0.05f),
                                Color.Transparent
                            )
                        ),
                        CircleShape
                    )
            )
            // `border border-white/10` — the crisp concentric hairline ring.
            Box(
                modifier = Modifier
                    .size(176.dp)
                    .graphicsLayer {
                        scaleX = breath
                        scaleY = breath
                    }
                    .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
            )
        }

        // `bg-white/10 backdrop-blur-sm` disc holding the emblem.
        Box(
            modifier = Modifier
                .size(emblemDiscSize)
                .graphicsLayer {
                    scaleX = emblemScale
                    scaleY = emblemScale
                    alpha = emblemAlpha
                }
                .background(Color.White.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            // `Image`, not `Icon`: Icon would tint the multicolour emblem flat.
            Image(
                painter = painterResource(id = emblemRes),
                contentDescription = null,
                modifier = Modifier.size(emblemSize)
            )
        }
    }
}
