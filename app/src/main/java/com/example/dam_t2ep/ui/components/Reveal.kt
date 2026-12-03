package com.example.dam_t2ep.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * Choreographed screen entrances.
 *
 * Shared by the auth screens so signing in and registering feel like one flow
 * rather than two differently-tuned screens.
 *
 * The whole mechanism is one `animateFloatAsState` per visual block, driven by a
 * per-step delay, rendered only through `graphicsLayer`. That means:
 *   · no layout pass — the measured layout is byte-identical with the animation
 *     on or off, so it cannot cause a reflow or a jump;
 *   · no `AnimatedVisibility` subtrees, so nothing is composed/uncomposed.
 */

/**
 * One-shot entrance progress for a single block of a staggered reveal.
 *
 * `animateFloatAsState` seeds its internal animatable from the first target it
 * observes, so the block starts at 0 and eases to 1 the moment composition flips
 * the flag. The per-step delay is what puts the blocks out of phase.
 *
 * @param step           Position of this block in the cascade (0-based).
 * @param delayPerStepMs Beat between consecutive blocks.
 * @param durationMs     Length of each block's own fade.
 */
@Composable
fun rememberReveal(
    step: Int,
    delayPerStepMs: Int = 70,
    durationMs: Int = 380
): Float {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(
            durationMillis = durationMs,
            delayMillis = step * delayPerStepMs,
            easing = FastOutSlowInEasing
        ),
        label = "reveal$step"
    )
    return progress
}

/**
 * Renders [progress] as a fade-and-rise.
 *
 * @param fade    Set false for a container whose *children* already fade — fading
 *                both would multiply the alphas and double-dim the cascade.
 * @param scale   Optional scale, so a press-feedback scale can ride the same layer
 *                instead of stacking a second `graphicsLayer`.
 */
fun Modifier.reveal(
    progress: Float,
    offsetY: Dp = 18.dp,
    fade: Boolean = true,
    scale: Float = 1f
): Modifier = graphicsLayer {
    if (fade) alpha = progress
    translationY = (1f - progress) * offsetY.toPx()
    scaleX = scale
    scaleY = scale
}
