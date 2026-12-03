package com.example.dam_t2ep.ui.screens.auth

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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dam_t2ep.App
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ViewModelFactory
import com.example.dam_t2ep.ui.components.rememberReveal
import com.example.dam_t2ep.ui.components.reveal
import com.example.dam_t2ep.ui.viewmodel.AuthViewModel
import com.example.dam_t2ep.ui.viewmodel.RegisterState
import com.example.dam_t2ep.util.AppInfo

/*
 * Operator registration — copied from the REGISTROOPENCODE artboard, with the
 * REGISTROOPENCODE1 board supplying the validation-error state.
 *
 * Unlike the login family, these two boards are internally consistent: the error
 * variant differs only by the field surface (`bg-error-container/20` +
 * `border-2 border-error`), the per-field helper row, and a 14dp instead of 12dp
 * form gap. So both are reproduced literally.
 */

private val RegisterCanopyTop = Color(0xFF0B5FA5)   // artboard: from-[#0B5FA5]
private val RegisterCanopyBottom = Color(0xFF00897B) // artboard: to-[#00897B]

/** Beat between consecutive blocks of the entrance cascade (`step * beat`). */
private const val REGISTER_REVEAL_BEAT_MS = 45

@Composable
fun RegisterScreen(
    onRegistered: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as App
    val factory = remember { ViewModelFactory { AuthViewModel(app.container.operatorRepository) } }
    val viewModel: AuthViewModel = viewModel(factory = factory)
    val state by viewModel.registerState.collectAsState()

    var fullName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmVisible by remember { mutableStateOf(false) }
    var submitAttempted by remember { mutableStateOf(false) }

    val isLoading = state is RegisterState.Loading
    val serverError = (state as? RegisterState.Error)?.message

    // Field rules mirror the helper copy printed on the REGISTROOPENCODE1 board.
    val fullNameError = if (submitAttempted && fullName.isBlank()) {
        "El nombre es obligatorio"
    } else null

    val usernameError = when {
        submitAttempted && username.isBlank() -> "El usuario es obligatorio"
        // The board surfaces the duplicate-account case on the field itself.
        serverError != null && serverError.contains("usuario", ignoreCase = true) -> serverError
        else -> null
    }

    val passwordError = when {
        submitAttempted && password.isEmpty() -> "La contraseña es obligatoria"
        submitAttempted && password.length < 8 -> "Mínimo 8 caracteres"
        else -> null
    }

    val confirmError = when {
        submitAttempted && confirmPassword.isEmpty() -> "Confirme la contraseña"
        submitAttempted && confirmPassword != password -> "Las contraseñas no coinciden"
        else -> null
    }

    val hasFieldError = listOf(fullNameError, usernameError, passwordError, confirmError)
        .any { it != null }

    // Same entrance choreography as the sign-in sheet, so moving between the two
    // screens reads as one flow. Register has more blocks, so the beat is tighter
    // (45ms) and the whole cascade still lands in under a second.
    val sheetReveal = rememberReveal(step = 0, delayPerStepMs = REGISTER_REVEAL_BEAT_MS)
    val headerReveal = rememberReveal(step = 1, delayPerStepMs = REGISTER_REVEAL_BEAT_MS)
    val fullNameReveal = rememberReveal(step = 2, delayPerStepMs = REGISTER_REVEAL_BEAT_MS)
    val usernameReveal = rememberReveal(step = 3, delayPerStepMs = REGISTER_REVEAL_BEAT_MS)
    val passwordReveal = rememberReveal(step = 4, delayPerStepMs = REGISTER_REVEAL_BEAT_MS)
    val confirmReveal = rememberReveal(step = 5, delayPerStepMs = REGISTER_REVEAL_BEAT_MS)
    val complianceReveal = rememberReveal(step = 6, delayPerStepMs = REGISTER_REVEAL_BEAT_MS)
    val ctaReveal = rememberReveal(step = 7, delayPerStepMs = REGISTER_REVEAL_BEAT_MS)
    val footerReveal = rememberReveal(step = 8, delayPerStepMs = REGISTER_REVEAL_BEAT_MS)
    val footnoteReveal = rememberReveal(step = 9, delayPerStepMs = REGISTER_REVEAL_BEAT_MS)

    // artboard: `active:scale-[0.98]`
    val ctaInteraction = remember { MutableInteractionSource() }
    val ctaPressed by ctaInteraction.collectIsPressedAsState()
    val ctaScale by animateFloatAsState(
        targetValue = if (ctaPressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "ctaScale"
    )

    LaunchedEffect(state) {
        val success = state as? RegisterState.Success ?: return@LaunchedEffect
        onRegistered(success.operator.username)
    }

    fun attemptRegister() {
        submitAttempted = true
        viewModel.clearRegisterError()
        if (fullName.isBlank() || username.isBlank()) return
        if (password.length < 8 || password != confirmPassword) return
        viewModel.register(
            fullName = fullName,
            username = username,
            password = password,
            confirmPassword = confirmPassword
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .verticalScroll(rememberScrollState())
            .imePadding()
    ) {
        RegisterCanopy(onBack = onBack, enabled = !isLoading)

        // Rising sheet. The board pulls it up with `-mt-6` (24dp) rather than
        // offsetting it, which is what keeps the emblem peeking over the seam.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .reveal(sheetReveal, offsetY = 40.dp, fade = false)
                .negativeTopMargin(24.dp)
                .shadow(elevation = 8.dp, shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp), clip = false)
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                )
                .padding(horizontal = 16.dp)
                .padding(top = 28.dp, bottom = 32.dp)
        ) {
            // ---- Sheet header ---------------------------------------------
            Column(
                modifier = Modifier
                    .reveal(headerReveal)
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Crear cuenta",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 26.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    VersionChip(text = AppInfo.VERSION_LABEL)
                }
                Text(
                    text = "Registro de operador en red de custodia biológica",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // ---- Form -----------------------------------------------------
            Column(verticalArrangement = Arrangement.spacedBy(if (hasFieldError) 14.dp else 12.dp)) {
                RegisterField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = "Nombre completo",
                    placeholder = "Como aparecerá en las actas",
                    iconRes = R.drawable.ic_person,
                    modifier = Modifier.reveal(fullNameReveal),
                    enabled = !isLoading,
                    errorMessage = fullNameError,
                    imeAction = ImeAction.Next
                )

                RegisterField(
                    value = username,
                    onValueChange = { username = it },
                    label = "Usuario institucional",
                    placeholder = "Usuario o correo institucional",
                    iconRes = R.drawable.ic_alternate_email,
                    modifier = Modifier.reveal(usernameReveal),
                    enabled = !isLoading,
                    errorMessage = usernameError,
                    imeAction = ImeAction.Next
                )

                RegisterField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Contraseña",
                    placeholder = "••••••••••••",
                    iconRes = R.drawable.ic_lock,
                    modifier = Modifier.reveal(passwordReveal),
                    enabled = !isLoading,
                    errorMessage = passwordError,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trackingWide = !passwordVisible,
                    trailing = {
                        RegisterPasswordToggle(
                            visible = passwordVisible,
                            enabled = !isLoading,
                            onClick = { passwordVisible = !passwordVisible }
                        )
                    }
                )

                RegisterField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = "Confirmar contraseña",
                    placeholder = "••••••••••••",
                    iconRes = R.drawable.ic_lock_reset,
                    modifier = Modifier.reveal(confirmReveal),
                    enabled = !isLoading,
                    errorMessage = confirmError,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    keyboardActions = KeyboardActions(onDone = { attemptRegister() }),
                    visualTransformation = if (confirmVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trackingWide = !confirmVisible,
                    trailing = {
                        RegisterPasswordToggle(
                            visible = confirmVisible,
                            enabled = !isLoading,
                            onClick = { confirmVisible = !confirmVisible }
                        )
                    }
                )

                // ---- Compliance micro-notice ------------------------------
                Row(
                    modifier = Modifier
                        .reveal(complianceReveal)
                        .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_done),
                            contentDescription = null,
                            tint = Color(0xFF00201C), // on-secondary-fixed
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "La cuenta se guarda en este dispositivo; la contraseña, con hash y sal.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // ---- Primary action ---------------------------------------
                Button(
                    onClick = { attemptRegister() },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        disabledContentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    interactionSource = ctaInteraction,
                    modifier = Modifier
                        .reveal(ctaReveal, scale = ctaScale)
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .height(56.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Registrando...",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Text(text = "Registrarme", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_forward),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // ---- Alternate navigation -------------------------------------
            Row(
                modifier = Modifier
                    .reveal(footerReveal)
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "¿Ya tienes cuenta?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(6.dp))
                TextButton(onClick = onBack, enabled = !isLoading) {
                    Text(
                        text = "Inicia sesión",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // ---- Protocol footnote ----------------------------------------
            Row(
                modifier = Modifier
                    .reveal(footnoteReveal)
                    .padding(top = 24.dp)
                    .fillMaxWidth()
                    .background(
                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_verified_user),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "CONTRASEÑA GUARDADA CON HASH Y SAL",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.55.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

/**
 * The 176dp registration canopy.
 *
 * `bg-gradient-to-b from-[#0B5FA5] to-[#00897B]` — a 2-stop raw-hex gradient, so
 * it deliberately does NOT reuse the 3-stop login canopy. Two ambient glows bleed
 * off the top-right and left edges and the emblem carries the concentric halo
 * rings of the artboard.
 *
 * Deviations requested on device review: the "Nodo Bio-04" telemetry tag is gone
 * (the bar now carries only the back affordance) and the emblem sits higher, with
 * the canopy's bottom padding widened from 24dp to 44dp.
 */
@Composable
private fun RegisterCanopy(onBack: () -> Unit, enabled: Boolean) {
    val transition = rememberInfiniteTransition(label = "canopy")
    val ping by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "ping"
    )

    // The bar fades in on the same beat as the sheet, and the emblem pops in with
    // the identical spring as the login hero so the two screens read as one flow.
    val navReveal = rememberReveal(step = 0, delayPerStepMs = REGISTER_REVEAL_BEAT_MS)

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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .background(Brush.verticalGradient(listOf(RegisterCanopyTop, RegisterCanopyBottom)))
    ) {
        // `-top-12 -right-12 w-48 h-48 bg-[#8df5e4]/20 blur-2xl`
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 48.dp, y = (-48).dp)
                .size(192.dp)
                .background(
                    Brush.radialGradient(
                        listOf(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.20f), Color.Transparent)
                    ),
                    CircleShape
                )
        )
        // `top-8 -left-8 w-36 h-36 bg-[#d3e4ff]/15 blur-xl`
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = (-32).dp, y = 32.dp)
                .size(144.dp)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFFD3E4FF).copy(alpha = 0.15f), Color.Transparent)
                    ),
                    CircleShape
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 44.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ---- Navigation bar -------------------------------------------
            Row(
                modifier = Modifier
                    .reveal(navReveal)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(enabled = enabled, onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_arrow_back),
                        contentDescription = "Volver al inicio de sesión",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // ---- Emblem with halo rings ----------------------------------
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        // Emblem entrance: same spring as the login hero.
                        scaleX = emblemScale
                        scaleY = emblemScale
                        alpha = emblemAlpha
                    },
                contentAlignment = Alignment.Center
            ) {
                // `w-24 h-24 border border-white/20 animate-ping opacity-25`
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .graphicsLayer {
                            val scale = 1f + ping * 0.25f
                            scaleX = scale
                            scaleY = scale
                            alpha = (1f - ping) * 0.25f
                        }
                        .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                )
                // `w-20 h-20 border border-white/30`
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                )
                // `w-14 h-14 bg-white/10 backdrop-blur-sm`
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(Color.White.copy(alpha = 0.10f), CircleShape)
                )
                // `w-12 h-12 rounded-2xl bg-white/20 backdrop-blur-md shadow-md`
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(4.dp, RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.20f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_cryo_shield_compact),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                    // `-top-1 -right-1 w-3 h-3 bg-secondary-fixed` custody marker
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-4).dp)
                            .size(12.dp)
                            .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(Color(0xFF00201C), CircleShape)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Registration field.
 *
 * Different anatomy from the login field on purpose: the label sits ABOVE a fixed
 * 56dp box, and the leading glyph lives in its own 48dp cell. Error state swaps
 * the surface to `bg-error-container/20` with an inset `border-2 border-error`.
 */
@Composable
private fun RegisterField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    iconRes: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    errorMessage: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trackingWide: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val isError = errorMessage != null
    val shape = RoundedCornerShape(12.dp)

    val surface = when {
        isError -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.20f)
        focused -> MaterialTheme.colorScheme.surfaceContainerLowest
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (focused && !isError) Modifier.shadow(6.dp, shape) else Modifier)
                .background(surface, shape)
                .then(if (isError) Modifier.border(2.dp, MaterialTheme.colorScheme.error, shape) else Modifier)
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(20.dp)
                )
            }

            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    letterSpacing = if (trackingWide) 2.sp else 0.25.sp
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primaryContainer),
                visualTransformation = visualTransformation,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
                keyboardActions = keyboardActions,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(end = if (trailing != null) 8.dp else 16.dp)
                    .onFocusChanged { focused = it.hasFocus },
                decorationBox = { innerTextField ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        innerTextField()
                    }
                }
            )

            if (trailing != null) {
                trailing()
            }
        }

        // `gap-1.5 mt-1.5 ml-1 text-error`
        if (isError) {
            Row(
                modifier = Modifier.padding(start = 4.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_error),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/** `w-12 h-12` eye toggle for the registration password fields. */
@Composable
private fun RegisterPasswordToggle(
    visible: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(
                id = if (visible) R.drawable.ic_visibility else R.drawable.ic_visibility_off
            ),
            contentDescription = if (visible) "Ocultar contraseña" else "Mostrar contraseña",
            tint = MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(20.dp)
        )
    }
}

/** `px-2.5 py-0.5 rounded-full bg-primary-fixed` build tag. */
@Composable
private fun VersionChip(text: String) {
    Box(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.primaryFixed, CircleShape)
            .padding(horizontal = 10.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryFixed
        )
    }
}

/**
 * `-mt-6` in a scrolling container: floats the sheet up over the canopy while
 * shrinking the layout by the same amount, so no gap is left underneath.
 */
private fun Modifier.negativeTopMargin(amount: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val shift = amount.roundToPx()
    layout(placeable.width, (placeable.height - shift).coerceAtLeast(0)) {
        placeable.place(0, -shift)
    }
}
