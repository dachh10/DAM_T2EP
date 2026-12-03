package com.example.dam_t2ep.ui.screens.delivery

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ui.theme.M3Error
import com.example.dam_t2ep.util.EvidenceStorage
import java.io.File
import java.util.Locale
import kotlinx.coroutines.delay

private const val TAG = "CustodyRecorder"

/** The protocol's ceiling for a custody recording, in milliseconds. */
const val MAX_VIDEO_DURATION_MS = 15_000L

/**
 * The same ceiling in whole seconds, for the system camera app.
 *
 * `MediaStore.EXTRA_DURATION_LIMIT` only takes seconds, so the in-app recorder and the
 * fallback are bounded by two constants that have to stay in step.
 */
const val MAX_VIDEO_DURATION_SECONDS = 15

/**
 * The instant the in-app recorder stops itself.
 *
 * Deliberately a hair before the ceiling. Closing a recording is asynchronous — the
 * camera needs a moment to finish the muxer after `stop()` — so stopping exactly on
 * 15.0 s regularly yields a 15.2 s file. The duration that reaches the database is
 * measured from the file, so that would be a measurement of a video which broke the
 * rule it is supposed to prove. Stopping a little early keeps every produced file
 * inside the protocol.
 */
private const val AUTO_STOP_MS = MAX_VIDEO_DURATION_MS - 500L

/**
 * Whether a measured file may be kept as custody evidence.
 *
 * Both recording paths measure the finished file instead of trusting a timer, so the
 * ceiling has to be checked again at that point: stopping early keeps ordinary
 * recordings inside the rule, but a delayed stop or a camera app that ignores its
 * limit can still hand back a longer file. A non-positive duration is no proof
 * either — a report must not print a length of 00:00 as a valid recording.
 */
fun isWithinVideoLimit(durationMs: Long): Boolean =
    durationMs > 0L && durationMs <= MAX_VIDEO_DURATION_MS

/**
 * How far the recorder has got.
 *
 * Kept beside the recorder rather than in `DeliveryWizardState.kt`, where the other
 * wizard enums live: nothing here ever reaches the ViewModel. The recording is a device
 * concern that resolves into a path and a duration, and only those two cross over.
 */
private enum class RecorderPhase { READY, RECORDING, FAILED }

/** Holds what the composition must not re-create on every recomposition. */
private class RecorderHandle {
    var videoCapture: VideoCapture<Recorder>? = null
    var activeRecording: Recording? = null

    /** The file the current attempt writes into, so `Finalize` can find it again. */
    var outputFile: File? = null
}

/**
 * `CaptureVideo`, asking the system camera app to stop on its own after the protocol's
 * ceiling.
 *
 * The platform contract cannot carry that extra, so it is added here. It is a request
 * rather than a guarantee — some camera apps ignore it — which is why the returned file
 * is measured anyway and a longer recording is refused instead of trusted.
 */
class CaptureVideoWithinLimit(
    private val limitSeconds: Int
) : ActivityResultContracts.CaptureVideo() {

    override fun createIntent(context: Context, input: Uri): Intent =
        super.createIntent(context, input)
            .putExtra(MediaStore.EXTRA_DURATION_LIMIT, limitSeconds)
}

/**
 * Full-screen in-app custody recorder.
 *
 * The exam bounds the video at fifteen seconds and the system camera app cannot be held
 * to that, so the recording is done here where the bound is enforceable while the frames
 * are still being written.
 *
 * Three things are deliberate:
 *  - **No audio.** `withAudioEnabled()` is never called, so the file carries a video
 *    track only. The protocol asks for a visual record of the seals, not for sound.
 *  - **The length is measured, never asserted.** Whatever the recorder believes, the
 *    duration that comes back is read out of the finished file.
 *  - **Failure is reported, not hidden.** When the camera cannot be bound or the file
 *    cannot be read, the overlay says so and offers the system camera — it never closes
 *    as if something had been recorded.
 *
 * Rendered inside a full-bleed dialog so a step can host it without the wizard's
 * scrollable body clipping the viewfinder.
 *
 * @param onRecorded receives the absolute path and the measured duration of the file.
 * @param onCancel leaves without recording anything.
 * @param onUseSystemCamera hands over to the fallback after an in-app failure.
 */
@Composable
fun VideoRecorderOverlay(
    onRecorded: (path: String, durationMs: Long) -> Unit,
    onCancel: () -> Unit,
    onUseSystemCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        RecorderSurface(
            onRecorded = onRecorded,
            onCancel = onCancel,
            onUseSystemCamera = onUseSystemCamera,
            modifier = modifier
        )
    }
}

@Composable
private fun RecorderSurface(
    onRecorded: (path: String, durationMs: Long) -> Unit,
    onCancel: () -> Unit,
    onUseSystemCamera: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val handle = remember { RecorderHandle() }
    val cameraProvider = remember { mutableStateOf<ProcessCameraProvider?>(null) }

    var phase by remember { mutableStateOf(RecorderPhase.READY) }
    var elapsedMs by remember { mutableStateOf(0L) }

    /** Why the last attempt failed, when the reason is worth telling the operator. */
    var failureDetail by remember { mutableStateOf<String?>(null) }

    val stopRecording: () -> Unit = { handle.activeRecording?.stop() }

    val startRecording: () -> Unit = {
        val capture = handle.videoCapture
        if (capture == null) {
            // The camera never bound, so there is nothing to record with. Saying so is
            // the only honest outcome: silently doing nothing would look like a tap that
            // was not registered.
            failureDetail = null
            phase = RecorderPhase.FAILED
        } else {
            runCatching {
                val file = EvidenceStorage.newVideoFile(context)
                val options = FileOutputOptions.Builder(file).build()
                val pending = capture.output.prepareRecording(context, options)

                // Assigned before `start()`: a `Finalize` can arrive on the very first
                // frames, and it looks the file up through this field.
                handle.outputFile = file

                val recording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
                    if (event is VideoRecordEvent.Finalize) {
                        handle.activeRecording = null
                        val recorded = handle.outputFile
                        when {
                            event.hasError() -> {
                                Log.w(
                                    TAG,
                                    "Custody recording failed with code ${event.error}",
                                    event.cause
                                )
                                recorded?.delete()
                                failureDetail = null
                                phase = RecorderPhase.FAILED
                            }

                            recorded == null || !recorded.exists() || recorded.length() == 0L -> {
                                Log.w(TAG, "Custody recording finished without a usable file")
                                failureDetail = null
                                phase = RecorderPhase.FAILED
                            }

                            else -> {
                                val measured = readVideoDurationMs(recorded)
                                when {
                                    measured == null -> {
                                        // A video whose length nobody can read is worse than no
                                        // video: the report would have to invent the number.
                                        failureDetail = null
                                        recorded.delete()
                                        phase = RecorderPhase.FAILED
                                    }

                                    // The auto-stop keeps normal recordings short of the
                                    // ceiling, but it is not the rule itself. The finished
                                    // file is what gets stored, so it is the file that has
                                    // to be checked against the fifteen seconds.
                                    !isWithinVideoLimit(measured) -> {
                                        failureDetail = "El video dura ${formatRecordingClock(measured)} y el máximo es " +
                                            "$MAX_VIDEO_DURATION_SECONDS s. Vuélvelo a grabar."
                                        recorded.delete()
                                        phase = RecorderPhase.FAILED
                                    }

                                    else -> onRecorded(recorded.absolutePath, measured)
                                }
                            }
                        }
                    }
                }

                handle.activeRecording = recording
                elapsedMs = 0L
                failureDetail = null
                phase = RecorderPhase.RECORDING
            }.onFailure { error ->
                Log.w(TAG, "Unable to start the custody recording", error)
                phase = RecorderPhase.FAILED
            }
        }
    }

    // The live counter, and the stop that enforces the ceiling. Both live here because the
    // counter is what the operator is watching while the bound runs out.
    LaunchedEffect(phase) {
        if (phase != RecorderPhase.RECORDING) return@LaunchedEffect
        val startedAt = System.currentTimeMillis()
        while (phase == RecorderPhase.RECORDING) {
            val elapsed = System.currentTimeMillis() - startedAt
            elapsedMs = elapsed
            if (elapsed >= AUTO_STOP_MS) {
                stopRecording()
                break
            }
            delay(100L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            // Leaving mid-recording must not leave a camera bound or a writer open.
            handle.activeRecording?.stop()
            handle.activeRecording = null
            cameraProvider.value?.unbindAll()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            // A viewfinder is conventionally black, and a themed surface behind the preview
            // would flash during the bind.
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val providerFuture = ProcessCameraProvider.getInstance(ctx)
                providerFuture.addListener({
                    runCatching {
                        val provider = providerFuture.get()
                        cameraProvider.value = provider

                        val preview = Preview.Builder()
                            .build()
                            .also { it.setSurfaceProvider(previewView.surfaceProvider) }

                        val recorder = Recorder.Builder()
                            .setQualitySelector(recordingQuality())
                            .build()
                        val videoCapture = VideoCapture.withOutput(recorder)

                        provider.unbindAll()
                        provider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            videoCapture
                        )

                        handle.videoCapture = videoCapture
                    }.onFailure { error ->
                        Log.w(TAG, "Unable to bind the camera for the custody recording", error)
                        phase = RecorderPhase.FAILED
                    }
                }, ContextCompat.getMainExecutor(ctx))

                previewView
            }
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircleGlyphButton(
                iconRes = R.drawable.ic_close,
                contentDescription = "Cancelar la grabación",
                onClick = onCancel
            )
            Text(
                text = "Grabar video",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        if (phase == RecorderPhase.RECORDING) {
            RecordingBadge(
                elapsedMs = elapsedMs,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp)
            )
        }

        if (phase == RecorderPhase.FAILED) {
            RecorderFailurePanel(
                detail = failureDetail,
                onUseSystemCamera = onUseSystemCamera,
                onCancel = onCancel,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            )
        } else {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (phase == RecorderPhase.RECORDING) {
                        "Toca para terminar"
                    } else {
                        "Máx. $MAX_VIDEO_DURATION_SECONDS s · Audio desactivado"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                ShutterButton(
                    isRecording = phase == RecorderPhase.RECORDING,
                    onClick = { if (phase == RecorderPhase.RECORDING) stopRecording() else startRecording() }
                )
            }
        }
    }
}

/**
 * The requested recording quality.
 *
 * Full HD when the device can produce it, degrading to the next quality down rather than
 * refusing to record. What the screen prints afterwards is the resolution measured from
 * the file, so a device that lands on HD never claims to have shot FHD.
 */
private fun recordingQuality(): QualitySelector =
    QualitySelector.fromOrderedList(
        listOf(Quality.FHD, Quality.HD, Quality.SD),
        FallbackStrategy.lowerQualityOrHigherThan(Quality.SD)
    )

/**
 * Reads the duration of a finished recording out of the file itself.
 *
 * This is the single source of truth for how long a custody video is, shared by the
 * in-app recorder and the system-camera fallback. Returns `null` when the file cannot be
 * read, which the callers treat as a failed recording rather than replacing with an
 * estimate.
 */
fun readVideoDurationMs(file: File): Long? = withRetriever(file) { retriever ->
    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
}

/**
 * `1920×1080` for the recording at [path], or `null` when the file does not report it.
 *
 * Printed instead of the artboard's fixed "MP4 FHD" so the figure on screen is the one
 * the file actually carries.
 */
fun readVideoResolutionLabel(path: String): String? =
    withRetriever(File(path)) { retriever ->
        val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            ?.toIntOrNull()
        val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            ?.toIntOrNull()
        if (width != null && width > 0 && height != null && height > 0) "$width×$height" else null
    }

/**
 * The shape the recording should be shown in, with its container rotation applied.
 *
 * Deliberately NOT the same figure as [readVideoResolutionLabel]. That one reports the
 * resolution the file encodes; this one reports what the frames look like once played. A
 * phone records with the sensor in its own orientation and keeps the turn as metadata, so a
 * portrait clip reports 1920×1080 plus a 90-degree rotation. Sizing the playback surface from
 * the raw numbers and ignoring that turn is what stretches every portrait recording sideways.
 *
 * Returns `null` when the file will not report its dimensions, which the caller replaces with
 * a default shape rather than a zero-height surface.
 */
fun readVideoAspectRatio(file: File): Float? = withRetriever(file) { retriever ->
    val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
        ?.toIntOrNull()
    val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
        ?.toIntOrNull()
    if (width == null || width <= 0 || height == null || height <= 0) {
        null
    } else {
        val rotation = retriever
            .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
            ?.toIntOrNull() ?: 0
        val turned = rotation == 90 || rotation == 270
        val shownWidth = if (turned) height else width
        val shownHeight = if (turned) width else height
        shownWidth.toFloat() / shownHeight.toFloat()
    }
}

/**
 * The first decodable frame of the recording at [file], for the step's thumbnail.
 *
 * Returns `null` when the frame cannot be decoded. The thumbnail area then stays empty
 * instead of showing a stand-in image that never appeared in the video.
 */
fun readVideoFirstFrame(file: File): Bitmap? = withRetriever(file) { retriever ->
    retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
}

private fun <T> withRetriever(file: File, read: (MediaMetadataRetriever) -> T?): T? {
    if (!file.exists()) return null
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(file.absolutePath)
        read(retriever)
    } catch (error: RuntimeException) {
        // A file the platform refuses to open is a file whose metadata nobody can state.
        Log.w(TAG, "Unable to read the metadata of ${file.name}", error)
        null
    } finally {
        runCatching { retriever.release() }
    }
}

/** `00:12` — the clock the recording indicator counts in. */
fun formatRecordingClock(millis: Long): String {
    val seconds = (millis / 1000L).coerceAtLeast(0L)
    return String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60)
}

// ---------------------------------------------------------------------------
// Overlay pieces
// ---------------------------------------------------------------------------

/** Round translucent button laid over the viewfinder. */
@Composable
private fun CircleGlyphButton(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.18f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
    }
}

/** The `● REC 00:07 / 00:15` badge, up while frames are being written. */
@Composable
private fun RecordingBadge(elapsedMs: Long, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_fiber_manual_record),
            contentDescription = "Grabando",
            tint = M3Error,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = "REC ${formatRecordingClock(elapsedMs)} / ${formatRecordingClock(MAX_VIDEO_DURATION_MS)}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

/** Shutter: a filled disc while idle, a stop square while recording. */
@Composable
private fun ShutterButton(isRecording: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.22f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(if (isRecording) 30.dp else 60.dp)
                .clip(if (isRecording) RoundedCornerShape(6.dp) else CircleShape)
                .background(M3Error)
        )
    }
}

/**
 * What the operator sees when the in-app recorder could not do its job.
 *
 * The price of shipping this screen is that the fallback has to be visible, not silent:
 * the system camera still records, and the delivery is still completable from here.
 */
@Composable
private fun RecorderFailurePanel(
    detail: String?,
    onUseSystemCamera: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.82f))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_videocam),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(32.dp)
        )
        Text(
            text = if (detail == null) {
                "No se pudo iniciar la grabación"
            } else {
                "El video no cumple el límite"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            textAlign = TextAlign.Center
        )
        Text(
            text = detail ?: ("La cámara no respondió dentro de la app. Puedes grabar el video " +
                "con la cámara del sistema: el archivo se guarda igual en la evidencia de la entrega."),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.86f),
            textAlign = TextAlign.Center
        )
        TextButton(onClick = onUseSystemCamera) {
            Icon(
                painter = painterResource(id = R.drawable.ic_photo_camera),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Usar la cámara del sistema",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        TextButton(onClick = onCancel) {
            Text(text = "Cancelar", color = Color.White.copy(alpha = 0.86f))
        }
    }
}
