package com.example.dam_t2ep.ui.screens.scan

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dam_t2ep.App
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ViewModelFactory
import com.example.dam_t2ep.ui.components.CryoHeaderAction
import com.example.dam_t2ep.ui.components.CryoPermissionDialog
import com.example.dam_t2ep.ui.components.CryoScreenHeader
import com.example.dam_t2ep.ui.screens.dashboard.temperatureRange
import com.example.dam_t2ep.ui.viewmodel.ScanViewModel
import kotlinx.coroutines.delay

private val SheetEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/**
 * Tracking prefixes by package category, used as manual-entry shortcuts. The label is
 * only announced to accessibility services; the chip itself stays compact.
 */
private val QuickPrefixes = listOf(
    "TRK-VAC-" to "Vacunas",
    "TRK-ARM-" to "Medicamentos de alto riesgo",
    "TRK-BIO-" to "Biológicos",
    "TRK-FAR-" to "Fármacos"
)

/**
 * Package scanner.
 *
 * The artboards that document this screen are one route with several states: the live
 * viewfinder, a manual-entry bottom sheet, and the camera permission dialog (which is
 * why `Permiso de Cámara` renders scanner depth behind it rather than being a screen of
 * its own).
 *
 * Decoding is real: [ScannerPreview] streams the back camera through CameraX and
 * [BarcodeAnalyzer] resolves QR and 1D/2D barcodes on device with the bundled ML Kit
 * model, so the scanner works offline. Manual entry stays available as the fallback for
 * damaged or frozen labels the optic code cannot resolve. The `Guía validada` badge only
 * appears after an actual match, never on a timer.
 */
@Composable
fun ScanScreen(
    onClose: () -> Unit,
    onPackageFound: (String) -> Unit,
    onPackageRejected: (String) -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as App

    val factory = ViewModelFactory {
        ScanViewModel(
            packageRepository = app.container.packageRepository,
            validateExpiration = app.container.validateExpiration
        )
    }
    val scanViewModel: ScanViewModel = viewModel(factory = factory)
    val uiState by scanViewModel.uiState.collectAsState()

    var torchOn by remember { mutableStateOf(false) }
    var flashAvailable by remember { mutableStateOf(false) }
    var showManualSheet by remember { mutableStateOf(false) }
    var manualCode by remember { mutableStateOf("") }

    var hasPermission by remember { mutableStateOf(context.hasCameraPermission()) }
    var permissionVisible by remember { mutableStateOf(!hasPermission) }
    var permissionDenied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        permissionDenied = !granted
        permissionVisible = false
    }

    // Reveal the detection badge only for a short window after a real match.
    var detectionVisible by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.lastPackage) {
        if (uiState.lastPackage != null) {
            detectionVisible = true
            delay(2500)
            detectionVisible = false
        }
    }

    LaunchedEffect(uiState.message) {
        if (uiState.message != null) {
            delay(4000)
            scanViewModel.clearMessage()
        }
    }

    BackHandler {
        when {
            showManualSheet -> showManualSheet = false
            permissionVisible -> permissionVisible = false
            else -> onClose()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.fillMaxSize()) {
            CryoScreenHeader(
                title = "Escanear Paquete",
                onLeadingClick = onClose,
                leadingContentDescription = "Volver",
                trailing = {
                    // The torch control only exists when the hardware exposes a flash unit.
                    if (flashAvailable) {
                        CryoHeaderAction(
                            iconRes = R.drawable.ic_flash_on,
                            contentDescription = "Alternar linterna",
                            onClick = { torchOn = !torchOn },
                            highlighted = torchOn
                        )
                    }
                }
            )

            Box(modifier = Modifier.weight(1f)) {
                if (hasPermission) {
                    ViewfinderLayer(
                        flashOn = torchOn,
                        onFlashAvailable = { available ->
                            flashAvailable = available
                            if (!available) torchOn = false
                        },
                        onBarcodeDetected = { raw -> scanViewModel.lookup(raw) },
                        detectionVisible = detectionVisible,
                        lastTracking = uiState.lastTracking,
                        lastRange = uiState.lastPackage?.let { temperatureRange(it) },
                        hasMatch = uiState.lastPackage != null,
                        expired = uiState.lastExpired,
                        // Tap-based on purpose. The viewfinder keeps decoding the same label
                        // while it stays in frame, so navigating on detection would open the
                        // rejection screen, return, and open it again on the next frame.
                        onDetails = {
                            val matched = uiState.lastPackage
                            if (matched != null) {
                                if (uiState.lastExpired) {
                                    onPackageRejected(matched.tracking)
                                } else {
                                    onPackageFound(matched.id)
                                }
                            }
                        },
                        onManualEntry = { showManualSheet = true },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    // Without the permission we never instantiate CameraX; a plain dark
                    // surface keeps the layout (and its rim) behind the dialog.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.inverseSurface)
                    )
                }

                if (permissionVisible) {
                    PermissionOverlay(
                        denied = permissionDenied,
                        onConfirm = {
                            if (permissionDenied) {
                                context.openAppSettings()
                            } else {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        onDismiss = { permissionVisible = false },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // Scrim first so the sheet slides in above the tap-to-dismiss layer.
        if (showManualSheet) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) {
                        scanViewModel.clearMessage()
                        showManualSheet = false
                    }
            )
        }

        AnimatedVisibility(
            visible = showManualSheet,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = tween(durationMillis = 240, easing = SheetEasing)
            ),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(durationMillis = 180, easing = SheetEasing)
            ),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            ManualEntrySheet(
                code = manualCode,
                onCodeChange = { manualCode = it },
                onPreset = { manualCode = it },
                onSubmit = {
                    scanViewModel.lookup(manualCode)
                    manualCode = ""
                    showManualSheet = false
                },
                onDismiss = {
                    scanViewModel.clearMessage()
                    showManualSheet = false
                }
            )
        }

        uiState.message?.let { message ->
            MessageToast(
                message = message,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 96.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}

private fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED

private fun Context.openAppSettings() {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", packageName, null)
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}

// ---------------------------------------------------------------------------
// Viewfinder
// ---------------------------------------------------------------------------

@Composable
private fun ViewfinderLayer(
    flashOn: Boolean,
    onFlashAvailable: (Boolean) -> Unit,
    onBarcodeDetected: (String) -> Unit,
    detectionVisible: Boolean,
    lastTracking: String?,
    lastRange: String?,
    hasMatch: Boolean,
    expired: Boolean,
    onDetails: () -> Unit,
    onManualEntry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inverseSurface = MaterialTheme.colorScheme.inverseSurface
    val accent = MaterialTheme.colorScheme.secondaryFixed

    Box(modifier = modifier.background(inverseSurface)) {
        // Live camera preview; the scrim, reticle and dock layer on top of it.
        ScannerPreview(
            onBarcodeDetected = onBarcodeDetected,
            flashOn = flashOn,
            onFlashAvailable = onFlashAvailable,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    // Light scrim only for reticle contrast; the heavy stop is kept at
                    // the bottom, where the action dock needs to stay legible.
                    Brush.verticalGradient(
                        listOf(
                            inverseSurface.copy(alpha = 0.35f),
                            inverseSurface.copy(alpha = 0.22f),
                            inverseSurface.copy(alpha = 0.95f)
                        )
                    )
                )
        )

        // The header owns the exit and the torch, so the viewfinder stays clean: the
        // aiming frame sits centred and only the action dock anchors to the bottom.
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(1f))

            ScanReticle(
                detectionVisible = detectionVisible,
                accent = accent
            )

            Spacer(modifier = Modifier.weight(1f))

            ScannerDock(
                lastTracking = lastTracking,
                lastRange = lastRange,
                hasMatch = hasMatch,
                expired = expired,
                onDetails = onDetails,
                onManualEntry = onManualEntry,
                accent = accent
            )
        }
    }
}

@Composable
private fun ScanReticle(
    detectionVisible: Boolean,
    accent: Color
) {
    val beam = rememberInfiniteTransition(label = "beam")
    val beamProgress by beam.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beamProgress"
    )

    Box(modifier = Modifier.size(268.dp)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.04f))
        )

        CrosshairCanvas(
            accent = accent.copy(alpha = 0.30f),
            modifier = Modifier.align(Alignment.Center)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val stroke = 4.dp.toPx()
                    val arm = 36.dp.toPx()
                    val corner = 12.dp.toPx()
                    // Glow pass approximates the artboard's 12px cyan bloom.
                    drawBrackets(accent.copy(alpha = 0.18f), stroke * 2.6f, arm, corner)
                    drawBrackets(accent, stroke, arm, corner)
                }
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .offset { IntOffset(0, (6.dp + 224.dp * beamProgress).roundToPx()) }
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(accent)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(accent.copy(alpha = 0.25f), Color.Transparent)
                            )
                        )
                )
            }
        }

        AnimatedVisibility(
            visible = detectionVisible,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_verified_fill),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Guía validada",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondary
                )
            }
        }
    }
}

@Composable
private fun CrosshairCanvas(accent: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(160.dp)) {
        val unit = size.minDimension / 100f
        val dash = PathEffect.dashPathEffect(floatArrayOf(3f * unit, 3f * unit))
        val strokeWidth = 1.2f * unit

        drawLine(accent, Offset(50f * unit, 15f * unit), Offset(50f * unit, 35f * unit), strokeWidth, pathEffect = dash)
        drawLine(accent, Offset(50f * unit, 65f * unit), Offset(50f * unit, 85f * unit), strokeWidth, pathEffect = dash)
        drawLine(accent, Offset(15f * unit, 50f * unit), Offset(35f * unit, 50f * unit), strokeWidth, pathEffect = dash)
        drawLine(accent, Offset(65f * unit, 50f * unit), Offset(85f * unit, 50f * unit), strokeWidth, pathEffect = dash)

        drawCircle(
            color = accent,
            radius = 18f * unit,
            style = Stroke(
                width = unit,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f * unit, 4f * unit))
            )
        )
        drawCircle(color = accent, radius = 4f * unit)
    }
}

private fun DrawScope.drawBrackets(color: Color, strokeWidth: Float, arm: Float, corner: Float) {
    for (isLeft in listOf(true, false)) {
        for (isTop in listOf(true, false)) {
            drawBracket(color, strokeWidth, arm, corner, isLeft, isTop)
        }
    }
}

private fun DrawScope.drawBracket(
    color: Color,
    strokeWidth: Float,
    arm: Float,
    corner: Float,
    isLeft: Boolean,
    isTop: Boolean
) {
    val w = size.width
    val h = size.height
    val x0 = if (isLeft) 0f else w
    val y0 = if (isTop) 0f else h
    val sx = if (isLeft) 1f else -1f
    val sy = if (isTop) 1f else -1f

    drawLine(
        color = color,
        start = Offset(x0, y0 + sy * corner),
        end = Offset(x0, y0 + sy * arm),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(x0 + sx * corner, y0),
        end = Offset(x0 + sx * arm, y0),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )
    drawArc(
        color = color,
        startAngle = when {
            isLeft && isTop -> 180f
            isLeft -> 90f
            isTop -> 270f
            else -> 0f
        },
        sweepAngle = 90f,
        useCenter = false,
        topLeft = Offset(if (isLeft) 0f else w - 2 * corner, if (isTop) 0f else h - 2 * corner),
        size = Size(2 * corner, 2 * corner),
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
    )
}

@Composable
private fun ScannerDock(
    lastTracking: String?,
    lastRange: String?,
    hasMatch: Boolean,
    expired: Boolean,
    onDetails: () -> Unit,
    onManualEntry: () -> Unit,
    accent: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (lastTracking != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.95f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ac_unit),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryFixed,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Último escaneo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary)
                            )
                            if (lastRange != null) {
                                Text(
                                    text = lastRange,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1
                                )
                            }
                        }
                        Text(
                            text = lastTracking,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (hasMatch) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .clickable(onClick = onDetails)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (expired) "Ver rechazo" else "Detalles",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_forward),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Manual entry is the fallback path, so it owns the full dock width.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
                .clickable(onClick = onManualEntry),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_keyboard),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Ingreso manual",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimary,
                maxLines = 1
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Manual entry sheet
// ---------------------------------------------------------------------------

@Composable
private fun ManualEntrySheet(
    code: String,
    onCodeChange: (String) -> Unit,
    onPreset: (String) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        shadowElevation = 16.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(48.dp)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_pin),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Ingreso de Guía",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Cerrar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Text(
                text = "Ingresa la clave GS1 o identificador de termo criogénico si la " +
                    "etiqueta óptica está dañada o congelada.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Código alfanumérico o GS1-128",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_barcode),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(24.dp)
                    )
                    BasicTextField(
                        value = code,
                        onValueChange = { onCodeChange(it.uppercase()) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.weight(1f),
                        decorationBox = { innerTextField ->
                            if (code.isEmpty()) {
                                Text(
                                    text = "Ej: CRYO-992-CL",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            innerTextField()
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickPrefixes.forEach { (prefix, label) ->
                    Text(
                        text = "+ $prefix",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .clickable { onPreset(prefix) }
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .semantics { contentDescription = "$label: $prefix" }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Cancelar",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .clickable(onClick = onSubmit),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_check),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Validar Guía",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Permission states
// ---------------------------------------------------------------------------

@Composable
private fun PermissionOverlay(
    denied: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.70f)),
        contentAlignment = Alignment.Center
    ) {
        CryoPermissionDialog(
            iconRes = if (denied) R.drawable.ic_block else R.drawable.ic_photo_camera_fill,
            title = if (denied) {
                "Permiso de cámara denegado"
            } else {
                "Se necesita acceso a la cámara"
            },
            description = if (denied) {
                "Sin el permiso de cámara no podemos capturar fotografías ni videos de " +
                    "evidencia. Podés habilitarlo desde los ajustes de la aplicación."
            } else {
                "CryoCustody usa la cámara para escanear el código QR o de barras del " +
                    "paquete, y para tomar fotos y videos de evidencia."
            },
            confirmLabel = if (denied) "Abrir ajustes" else "Permitir",
            onConfirm = onConfirm,
            onDismiss = onDismiss,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
    }
}

@Composable
private fun MessageToast(message: String, modifier: Modifier = Modifier) {
    Text(
        text = message,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onErrorContainer,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    )
}
