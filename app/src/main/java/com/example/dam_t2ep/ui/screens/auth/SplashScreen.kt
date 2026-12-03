package com.example.dam_t2ep.ui.screens.auth

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dam_t2ep.App
import com.example.dam_t2ep.R
import com.example.dam_t2ep.util.AppInfo
import kotlinx.coroutines.delay

/*
 * Boot screen — copied from the SPLASHOPENCODE artboard.
 *
 * The board draws a simulated Android status bar (12:00, offline badge, battery)
 * inside a `.mobile-screen` device frame. That is a device mock, not application
 * content, so it is deliberately not reproduced: the platform renders the real
 * status bar over this screen.
 *
 * `body class="bg-slate-950"` is likewise a presentation backdrop for the centred
 * device frame; on device the gradient fills the window.
 *
 * The board's copy sets no timer (it shows a spinner and holds), so the transition
 * is driven here after a short ceremonial delay.
 */

private val SplashGradient = listOf(
    Color(0xFF0B5FA5), // from-[#0B5FA5]
    Color(0xFF086A87), // via-[#086a87]
    Color(0xFF00897B)  // to-[#00897B]
)

private val SplashMint = Color(0xFF80CBC4)      // wordmark accent
private val SplashTealInk = Color(0xFFCCFBF1)   // teal-100
private val SplashOnline = Color(0xFF34D399)    // emerald-400

private const val SPLASH_HOLD_MS = 1_800L

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "splash")
    val ping by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "ping"
    )

    val app = LocalContext.current.applicationContext as App
    LaunchedEffect(Unit) {
        delay(SPLASH_HOLD_MS)
        // La siembra corre en segundo plano desde App.onCreate. Esperarla aquí
        // evita que el Dashboard o el Login vean la base vacía el primer frame.
        app.container.awaitSeeding()
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(SplashGradient))
    ) {
        // ---- Brand centrepiece (`flex-1 ... -mt-8`) ------------------------
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // `Image`, not `Icon`: Icon applies LocalContentColor as a tint, which
            // repainted this multicolour logo flat black.
            Image(
                painter = painterResource(id = R.drawable.ic_cryo_shield_solid),
                contentDescription = "CryoCustody",
                modifier = Modifier.size(112.dp) // w-28 h-28
            )

            Spacer(modifier = Modifier.height(20.dp)) // mb-5

            Text(
                text = buildAnnotatedString {
                    append("Cryo")
                    withStyle(SpanStyle(color = SplashMint)) { append("Custody") }
                },
                fontSize = 30.sp, // text-3xl
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.75).sp, // tracking-tight
                color = Color.White
            )

            Spacer(modifier = Modifier.height(8.dp)) // mb-2

            Text(
                text = "Control y custodia de insumos médicos críticos",
                fontSize = 14.sp,
                lineHeight = 14.sp * 1.625f, // leading-relaxed
                color = Color(0xFFECFEFF).copy(alpha = 0.90f), // cyan-50/90
                modifier = Modifier.width(240.dp), // max-w-[240px]
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp)) // mb-6

            // `bg-teal-950/40 border border-teal-300/30` compliance pill
            Box(
                modifier = Modifier
                    .background(
                        color = Color(0xFF042F2E).copy(alpha = 0.40f),
                        shape = CircleShape
                    )
                    .border(
                        width = 1.dp,
                        color = Color(0xFF5EEAD4).copy(alpha = 0.30f), // teal-300/30
                        shape = CircleShape
                    )
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Live offline beacon: a pinging halo over a solid dot.
                    Box(modifier = Modifier.size(8.dp), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .graphicsLayer {
                                    val scale = 1f + ping * 1.6f
                                    scaleX = scale
                                    scaleY = scale
                                    alpha = (1f - ping) * 0.75f
                                }
                                .background(SplashOnline, CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(SplashOnline, CircleShape)
                        )
                    }
                    Text(
                        text = "Almacenamiento local",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.275.sp, // tracking-wide
                        color = SplashTealInk
                    )
                }
            }
        }

        // ---- Status footer -------------------------------------------------
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 24.dp, end = 24.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp), // w-7 h-7
                color = Color.White.copy(alpha = 0.90f),
                strokeWidth = 2.5.dp,
                trackColor = Color.White.copy(alpha = 0.20f)
            )

            Spacer(modifier = Modifier.height(20.dp)) // mb-5

            Text(
                text = AppInfo.VERSION_LABEL,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.275.sp,
                color = Color.White.copy(alpha = 0.95f)
            )

            Spacer(modifier = Modifier.height(4.dp)) // mb-1

            Text(
                text = "OPERACIÓN SIN CONEXIÓN",
                fontSize = 10.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 0.5.sp, // tracking-wider
                color = SplashTealInk.copy(alpha = 0.75f)
            )

            Spacer(modifier = Modifier.height(24.dp)) // mt-6

            // `w-32 h-1 bg-white/70 rounded-full mb-1`
            Box(
                modifier = Modifier
                    .width(128.dp)
                    .height(4.dp)
                    .background(Color.White.copy(alpha = 0.70f), RoundedCornerShape(9999.dp))
            )
        }
    }
}
