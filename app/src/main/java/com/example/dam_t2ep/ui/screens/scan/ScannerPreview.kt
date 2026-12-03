package com.example.dam_t2ep.ui.screens.scan

import android.util.Log
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.util.concurrent.Executors

private const val TAG = "ScannerPreview"

/**
 * Live CameraX viewfinder for [BarcodeAnalyzer].
 *
 * Wires a [PreviewView] to the default back camera plus an [ImageAnalysis] use case that
 * keeps only the latest frame (`STRATEGY_KEEP_ONLY_LATEST`) so decoding never queues up
 * behind a slow device. The bound [Camera] is exposed through local state so the torch can
 * be driven declaratively.
 *
 * Every step that can fail on a camera-less or restricted device is wrapped in
 * [runCatching]: the screen degrades to a blank surface instead of crashing.
 *
 * @param onBarcodeDetected invoked (main thread) for each freshly decoded raw value.
 * @param flashOn desired torch state; replayed onto the camera as it changes.
 * @param onFlashAvailable reports whether the bound camera exposes a flash unit.
 */
@Composable
fun ScannerPreview(
    onBarcodeDetected: (String) -> Unit,
    flashOn: Boolean,
    onFlashAvailable: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnDetected by rememberUpdatedState(onBarcodeDetected)
    val currentOnFlashAvailable by rememberUpdatedState(onFlashAvailable)

    var camera by remember { mutableStateOf<Camera?>(null) }
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val analyzer = remember { BarcodeAnalyzer { raw -> currentOnDetected(raw) } }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx)

            val providerFuture = ProcessCameraProvider.getInstance(ctx)
            providerFuture.addListener({
                runCatching {
                    val provider = providerFuture.get()
                    cameraProvider = provider

                    val preview = Preview.Builder()
                        .build()
                        .also { it.setSurfaceProvider(previewView.surfaceProvider) }

                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { it.setAnalyzer(analysisExecutor, analyzer) }

                    // Rebinding must not leave a previous use case holding the camera.
                    provider.unbindAll()
                    val bound = provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                    camera = bound
                    currentOnFlashAvailable(bound.cameraInfo.hasFlashUnit())
                }.onFailure { error ->
                    Log.w(TAG, "Unable to bind the back camera; scanner disabled", error)
                    camera = null
                    currentOnFlashAvailable(false)
                }
            }, ContextCompat.getMainExecutor(ctx))

            previewView
        }
    )

    // Replay torch changes onto the hardware whenever the camera or the flag changes.
    LaunchedEffect(flashOn, camera) {
        camera?.cameraControl?.enableTorch(flashOn)
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { cameraProvider?.unbindAll() }
                .onFailure { Log.w(TAG, "Failed to unbind camera use cases", it) }
            camera = null
            analyzer.release()
            analysisExecutor.shutdown()
        }
    }
}
