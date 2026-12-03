package com.example.dam_t2ep.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.ui.components.CryoLogoStacked
import com.example.dam_t2ep.ui.components.CryoStatusKind
import com.example.dam_t2ep.ui.components.StatusCapsule
import com.example.dam_t2ep.ui.theme.CryoSpacing
import com.example.dam_t2ep.ui.theme.CryoType
import kotlinx.coroutines.delay

private const val FAREWELL_DURATION_MS = 2_000L

/**
 * Farewell after signing out.
 *
 * Stitch: "Hasta pronto". The session is already cleared by the time this
 * screen appears, so it holds no logic — it only confirms the sign-out and
 * then hands back to [onFinished] so the caller can close the app.
 */
@Composable
fun GoodbyeScreen(
    operatorName: String?,
    onFinished: () -> Unit
) {
    LaunchedEffect(Unit) {
        delay(FAREWELL_DURATION_MS)
        onFinished()
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.surface) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = CryoSpacing.margin),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CryoLogoStacked(symbolSize = 110.dp)

            Spacer(modifier = Modifier.height(CryoSpacing.xl))

            StatusCapsule(label = "Sesión cerrada", kind = CryoStatusKind.INFO)

            Spacer(modifier = Modifier.height(CryoSpacing.md))

            Text(
                text = "Hasta pronto",
                style = CryoType.headlineMobile,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(CryoSpacing.sm))

            Text(
                text = operatorName
                    ?.takeIf { it.isNotBlank() }
                    ?.let { "Cerraste la sesión de $it. La custodia queda registrada en el dispositivo." }
                    ?: "Cerraste la sesión. La custodia queda registrada en el dispositivo.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(CryoSpacing.xxl))
        }
    }
}
