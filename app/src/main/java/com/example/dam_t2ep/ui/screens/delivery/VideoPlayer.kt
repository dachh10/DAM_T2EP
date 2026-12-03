package com.example.dam_t2ep.ui.screens.delivery

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.dam_t2ep.R
import com.example.dam_t2ep.util.EvidenceStorage
import java.io.File
import kotlinx.coroutines.delay

/** How often the clock is refreshed while frames are running. */
private const val CLOCK_TICK_MS = 200L

/** Assumed shape when the file will not report its own, so the surface is never zero-height. */
private const val FALLBACK_ASPECT_RATIO = 16f / 9f

/**
 * Plays back a recorded custody video, inside the app that recorded it.
 *
 * The thumbnail carries a play glyph, and a glyph that does nothing when tapped is a promise
 * the step does not keep. Playback is the only honest way to keep it — and the exam asks for
 * the thumbnail and its preview together.
 *
 * The file is played here instead of being handed to whatever viewer the device happens to
 * have, for two reasons: private evidence should not leave the app merely to be looked at,
 * and opening an external player in the middle of a custody step costs the operator the place
 * they were standing in.
 *
 * Deliberately minimal. There is no scrubber and no transport bar: the clip is at most
 * fifteen seconds, so a seek bar would offer precision nobody needs over something that can
 * be watched whole.
 *
 * @param path absolute path of the recording to play.
 * @param onDismiss leaves playback, whether the clip finished or was closed early.
 */
@Composable
fun VideoPlaybackOverlay(
    path: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        PlaybackSurface(path = path, onDismiss = onDismiss, modifier = modifier)
    }
}

/**
 * The surface the frames are drawn onto.
 *
 * A `TextureView` and not a `VideoView`, which is what this started as. `VideoView` extends
 * `SurfaceView`, and its surface is managed outside the view tree: inside a dialog window it
 * prepared the file and reported the right duration while never drawing a frame, leaving a
 * stopped clock over black. A `TextureView` is an ordinary view composited with everything
 * else, so it is drawn where it is laid out, it can sit on a background, and the controls
 * above it stay on top without any z-order arrangement.
 */
@Composable
private fun PlaybackSurface(
    path: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val file = remember(path) { File(path) }
    val aspectRatio = remember(path) { readVideoAspectRatio(file) ?: FALLBACK_ASPECT_RATIO }

    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableStateOf(0L) }
    var durationMs by remember { mutableStateOf(0L) }
    var failed by remember { mutableStateOf(false) }

    // Both the teardown paths share this, and both must be able to run twice without harm:
    // the surface can go away just before the screen does.
    val releasePlayer: () -> Unit = {
        player?.let { released ->
            runCatching { if (released.isPlaying) released.stop() }
            runCatching { released.reset() }
            released.release()
        }
        player = null
        isPlaying = false
    }

    DisposableEffect(Unit) {
        onDispose { releasePlayer() }
    }

    // A couple of ticks a second is enough to read a clock, and the loop stops as soon as
    // playback does rather than spinning for the life of the screen. Reading the position is
    // guarded because it throws while the player is between states.
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            player?.let { running ->
                positionMs = runCatching { running.currentPosition.toLong() }.getOrDefault(0L)
            }
            delay(CLOCK_TICK_MS)
        }
    }

    val togglePlayback: () -> Unit = toggle@{
        val running = player ?: return@toggle
        if (runCatching { running.isPlaying }.getOrDefault(false)) {
            running.pause()
            isPlaying = false
        } else {
            // A finished clip restarts from the top, so replaying needs no second control.
            if (durationMs > 0L && positionMs >= durationMs) {
                running.seekTo(0)
                positionMs = 0L
            }
            running.start()
            isPlaying = true
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clickable(onClick = togglePlayback),
            factory = { ctx ->
                TextureView(ctx).apply {
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(
                            texture: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            // Reached again only if the surface was destroyed and came back;
                            // the player that was released then is built fresh here.
                            if (player != null) return

                            val started = MediaPlayer()
                            player = started
                            try {
                                started.setDataSource(ctx, EvidenceStorage.uriFor(ctx, file))
                                started.setSurface(Surface(texture))
                                started.setOnPreparedListener { prepared ->
                                    durationMs = prepared.duration.toLong()
                                    // Playback begins on open: the operator already said what
                                    // they wanted by tapping the thumbnail that led here.
                                    prepared.start()
                                    isPlaying = true
                                }
                                started.setOnCompletionListener {
                                    isPlaying = false
                                    positionMs = durationMs
                                }
                                started.setOnErrorListener { _, _, _ ->
                                    failed = true
                                    isPlaying = false
                                    true
                                }
                                started.prepareAsync()
                            } catch (_: Exception) {
                                // A file that cannot be opened is reported, never shown as a
                                // player sitting at zero.
                                failed = true
                                releasePlayer()
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(
                            texture: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) = Unit

                        override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
                            // Releasing the player here rather than leaving it pointed at a
                            // surface that is about to die; that is the crash worth avoiding.
                            releasePlayer()
                            return true
                        }

                        override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit
                    }
                }
            }
        )

        if (failed) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "No se pudo reproducir el video",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "El archivo sigue adjunto a la entrega. Vuelve a grabarlo si " +
                        "necesitas revisarlo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopEnd)
                .padding(16.dp),
            horizontalArrangement = Arrangement.End
        ) {
            PlayerGlyphButton(
                iconRes = R.drawable.ic_close,
                contentDescription = "Cerrar la reproducción",
                onClick = onDismiss
            )
        }

        // The glyph is up only while frames are stopped, so it reads as "play" when there is
        // something to start and never sits over a running clip.
        if (!isPlaying && !failed) {
            PlayerGlyphButton(
                iconRes = R.drawable.ic_play_arrow,
                contentDescription = "Reproducir",
                onClick = togglePlayback,
                modifier = Modifier.align(Alignment.Center),
                size = 64.dp,
                iconSize = 32.dp
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 32.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_videocam),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "${formatRecordingClock(positionMs)} / ${formatRecordingClock(durationMs)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

/** Round translucent button laid over the video. */
@Composable
private fun PlayerGlyphButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 22.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.18f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}
