package com.example.dam_t2ep.ui.screens.auth

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dam_t2ep.App
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ViewModelFactory
import com.example.dam_t2ep.util.DemoCredentials
import com.example.dam_t2ep.ui.components.CryoAuthHero
import com.example.dam_t2ep.ui.components.CryoHeroOverlap
import com.example.dam_t2ep.ui.components.CryoSheetCorner
import com.example.dam_t2ep.ui.components.rememberReveal
import com.example.dam_t2ep.ui.components.reveal
import com.example.dam_t2ep.ui.viewmodel.AuthState
import com.example.dam_t2ep.ui.viewmodel.AuthViewModel

/*
 * Sign-in screen — copied from the LOGINOPENCODE artboard.
 *
 * That board is the canonical base agreed with the user. The other four login
 * artboards (Iniciando / Error de validación / Credenciales incorrectas /
 * Contraseña visible) each render a *different* anatomy of the same screen, so
 * they are not copied structurally: their states are re-expressed on top of this
 * anatomy, which is the only way the five can coexist in one screen.
 *
 * Sheet states reproduced here:
 *   · resting          — artboard "Iniciar sesión"
 *   · loading          — artboard "Iniciando…"  (button spinner, fields locked)
 *   · field errors     — artboard "Error de validación"
 *   · rejected login   — artboard "Credenciales incorrectas"
 *   · password visible — artboard "Contraseña visible"
 */

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onRegisterClick: () -> Unit,
    initialUsername: String = ""
) {
    val context = LocalContext.current
    val app = context.applicationContext as App
    val factory = remember { ViewModelFactory { AuthViewModel(app.container.operatorRepository) } }
    val viewModel: AuthViewModel = viewModel(factory = factory)
    val state by viewModel.authState.collectAsState()

    // Re-keyed on the nav argument so registering hands the new account back here
    // already filled in.
    var username by remember(initialUsername) { mutableStateOf(initialUsername) }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var submitAttempted by remember { mutableStateOf(false) }
    var showRecoveryDialog by remember { mutableStateOf(false) }

    val isLoading = state is AuthState.Loading
    val authError = (state as? AuthState.Error)?.message

    val usernameError = if (submitAttempted && username.isBlank()) "El usuario es obligatorio" else null
    val passwordError = if (submitAttempted && password.isBlank()) "La contraseña es obligatoria" else null

    // Entrance choreography: the sheet rises into place and each block fades up
    // behind it, one beat apart. Transform-only (graphicsLayer), so nothing here
    // triggers a re-layout.
    val sheetReveal = rememberReveal(step = 0)
    val headerReveal = rememberReveal(step = 1)
    val usernameReveal = rememberReveal(step = 2)
    val passwordReveal = rememberReveal(step = 3)
    val actionReveal = rememberReveal(step = 4)
    val footerReveal = rememberReveal(step = 5)

    // artboard: `active:scale-[0.98]`
    val ctaInteraction = remember { MutableInteractionSource() }
    val ctaPressed by ctaInteraction.collectIsPressedAsState()
    val ctaScale by animateFloatAsState(
        targetValue = if (ctaPressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
        label = "ctaScale"
    )

    LaunchedEffect(state) {
        val success = state as? AuthState.Success ?: return@LaunchedEffect
        app.container.currentOperatorId = success.operator.id
        onLoginSuccess()
    }

    fun attemptLogin() {
        submitAttempted = true
        viewModel.clearLoginError()
        if (username.isBlank() || password.isBlank()) return
        viewModel.login(username.trim(), password)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .imePadding()
    ) {
        // ---- Gradient brand canopy (`h-64`) --------------------------------
        CryoAuthHero(
            emblemRes = R.drawable.ic_cryo_hero_shield,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // ---- Rising clinical white sheet (`-mt-8 rounded-t-[32px]`) --------
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxSize()
                .reveal(sheetReveal, offsetY = 40.dp, fade = false)
                .padding(top = 256.dp - CryoHeroOverlap)
                .shadow(elevation = 8.dp, shape = RoundedCornerShape(topStart = CryoSheetCorner, topEnd = CryoSheetCorner), clip = false)
                .background(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(topStart = CryoSheetCorner, topEnd = CryoSheetCorner)
                )
                .padding(horizontal = 24.dp)
                .padding(top = 28.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ---- Header + form --------------------------------------------
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                // Sheet header
                Column(
                    modifier = Modifier
                        .reveal(headerReveal)
                        .padding(bottom = 24.dp)
                ) {
                    Text(
                        text = "Bienvenido",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 26.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        letterSpacing = (-0.65).sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Acceso seguro al sistema de custodia biológica",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Rejected-credentials banner (artboard "Credenciales incorrectas")
                if (authError != null) {
                    CredentialErrorBanner(message = authError)
                    Spacer(modifier = Modifier.height(20.dp))
                }

                // Field 1 — Usuario
                AuthField(
                    value = username,
                    onValueChange = { username = it },
                    label = "Usuario",
                    placeholder = "ID o correo institucional",
                    iconRes = R.drawable.ic_person,
                    modifier = Modifier.reveal(usernameReveal),
                    enabled = !isLoading,
                    errorMessage = usernameError,
                    imeAction = ImeAction.Next
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Field 2 — Contraseña
                AuthField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Contraseña",
                    placeholder = "••••••••••••",
                    iconRes = R.drawable.ic_lock,
                    modifier = Modifier.reveal(passwordReveal),
                    enabled = !isLoading,
                    errorMessage = passwordError,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    keyboardActions = KeyboardActions(onDone = { attemptLogin() }),
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    letterSpacingEmphasis = !passwordVisible,
                    trailing = {
                        PasswordToggle(
                            visible = passwordVisible,
                            enabled = !isLoading,
                            onClick = { passwordVisible = !passwordVisible }
                        )
                    }
                )

                // Secondary utility row
                Row(
                    modifier = Modifier
                        .reveal(actionReveal)
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { showRecoveryDialog = true }) {
                        Text(
                            text = "¿Olvidaste tu contraseña?",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Demo account shortcut: fills both fields so the operator can
                // sign in without typing. It does not submit by itself, so the
                // empty-field validation and the wrong-credentials message stay
                // demonstrable on the same screen.
                Column(
                    modifier = Modifier
                        .reveal(actionReveal)
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                ) {
                    Text(
                        text = "Cuenta demo: ${DemoCredentials.USERNAME} / ${DemoCredentials.PASSWORD}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = {
                            username = DemoCredentials.USERNAME
                            password = DemoCredentials.PASSWORD
                            submitAttempted = false
                            viewModel.clearLoginError()
                        },
                        enabled = !isLoading
                    ) {
                        Text(
                            text = "Usar credenciales demo",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Primary action
                Button(
                    onClick = { attemptLogin() },
                    enabled = !isLoading,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        disabledContentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    interactionSource = ctaInteraction,
                    modifier = Modifier
                        .reveal(actionReveal, scale = ctaScale)
                        .fillMaxWidth()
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
                            text = "Verificando...",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        Text(text = "Iniciar sesión", style = MaterialTheme.typography.labelLarge)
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

            // ---- Registration + compliance footer --------------------------
            Column(
                modifier = Modifier
                    .reveal(footerReveal)
                    .fillMaxWidth()
                    .padding(top = 32.dp)
                    .alpha(if (isLoading) 0.75f else 1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "¿No tienes cuenta?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    TextButton(
                        onClick = onRegisterClick,
                        enabled = !isLoading
                    ) {
                        Text(
                            text = "Regístrate",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Protocol indicator badge (`opacity-60 text-outline`)
                Row(
                    modifier = Modifier.alpha(0.6f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_verified_user),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "VERIFICACIÓN LOCAL DE ACCESO",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.55.sp,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }

        if (showRecoveryDialog) {
            AlertDialog(
                onDismissRequest = { showRecoveryDialog = false },
                confirmButton = {
                    TextButton(onClick = { showRecoveryDialog = false }) {
                        Text(text = "Entendido")
                    }
                },
                title = { Text(text = "Recuperación de contraseña") },
                text = {
                    Text(
                        text = "Las cuentas se guardan solo en este dispositivo y no hay un " +
                            "servicio que pueda enviarte una contraseña. Si la olvidaste, " +
                            "crea otra cuenta desde «Regístrate». Para la cuenta de prueba, " +
                            "toca «Usar credenciales demo»."
                    )
                }
            )
        }
    }
}

/**
 * Stacks a 11sp label above a 16sp input inside one container, with the icon on
 * the left — exactly the field anatomy of the LOGINOPENCODE artboard:
 *
 *   `bg-surface-container-low rounded-xl px-4 py-1.5`
 *   focused → `bg-surface-container-lowest` + 2px `#0B5FA5` ring
 *
 * The artboard's ring is a `box-shadow: 0 0 0 2px` (drawn *outside* the box), so
 * it is stroked offset outward rather than as a plain inset border.
 */
@Composable
private fun AuthField(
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
    letterSpacingEmphasis: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }

    val isError = errorMessage != null
    val shape = RoundedCornerShape(12.dp)
    val ringColor = when {
        isError -> MaterialTheme.colorScheme.error
        focused -> MaterialTheme.colorScheme.primaryContainer
        else -> Color.Transparent
    }
    val containerColor = when {
        isError -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.15f)
        focused -> MaterialTheme.colorScheme.surfaceContainerLowest
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val contentColor = when {
        isError -> MaterialTheme.colorScheme.error
        focused -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    if (ringColor != Color.Transparent) {
                        val width = 2.dp.toPx()
                        drawRoundRect(
                            color = ringColor,
                            topLeft = Offset(-width / 2f, -width / 2f),
                            size = Size(size.width + width, size.height + width),
                            cornerRadius = CornerRadius(12.dp.toPx()),
                            style = Stroke(width = width)
                        )
                    }
                }
                .background(containerColor, shape)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .onFocusChanged { focused = it.hasFocus }
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isError -> MaterialTheme.colorScheme.error
                        focused -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    enabled = enabled,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = if (letterSpacingEmphasis) 2.sp else 0.15.sp
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primaryContainer),
                    visualTransformation = visualTransformation,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = keyboardType,
                        imeAction = imeAction
                    ),
                    keyboardActions = keyboardActions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    decorationBox = { innerTextField ->
                        Box {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }

            if (trailing != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailing()
            }
        }

        // Helper error row (artboard "Error de validación")
        if (isError) {
            Row(
                modifier = Modifier.padding(start = 4.dp, top = 2.dp),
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
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/** Eye toggle — `w-12 h-12 -mr-2`, 20px glyph (artboard "Contraseña visible"). */
@Composable
private fun PasswordToggle(
    visible: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .offset(x = 8.dp) // `-mr-2`: the target bleeds 8dp into the px-4 padding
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

/** `bg-error-container/70 rounded-xl p-3.5` banner (artboard "Credenciales incorrectas"). */
@Composable
private fun CredentialErrorBanner(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_error),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = message,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Revise las credenciales e intente de nuevo.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
