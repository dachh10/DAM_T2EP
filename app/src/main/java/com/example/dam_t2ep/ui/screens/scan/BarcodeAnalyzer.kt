package com.example.dam_t2ep.ui.screens.scan

import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage

/**
 * CameraX [ImageAnalysis.Analyzer] that decodes QR and 1D/2D barcodes entirely on
 * device using the BUNDLED ML Kit barcode model (`com.google.mlkit:barcode-scanning`).
 *
 * The bundled model ships inside the APK, so decoding never needs a network round trip
 * and keeps working in the offline-first custody flow. Only the formats this logistics
 * app actually prints are enabled, which keeps per-frame latency low.
 *
 * A short cooldown drops repeats of the same value so a code parked in the viewfinder
 * does not fire `.lookup()` thirty times a second.
 *
 * @param onBarcodeDetected invoked on the main thread with the first decoded raw value.
 */
class BarcodeAnalyzer(
    private val onBarcodeDetected: (String) -> Unit
) : ImageAnalysis.Analyzer {

    private val scanner: BarcodeScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_DATA_MATRIX,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_CODE_39,
                Barcode.FORMAT_CODE_93,
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_ITF,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_PDF417,
                Barcode.FORMAT_AZTEC
            )
            .build()
    )

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var lastValue: String? = null

    @Volatile
    private var lastValueAt: Long = 0L

    @OptIn(ExperimentalGetImage::class)
    override fun analyze(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val input = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)

        scanner.process(input)
            .addOnSuccessListener { barcodes ->
                val raw = barcodes.firstOrNull { !it.rawValue.isNullOrEmpty() }?.rawValue
                if (raw != null) {
                    deliver(raw)
                }
            }
            .addOnCompleteListener {
                // The image buffer must be released whether processing succeeded or not.
                imageProxy.close()
            }
    }

    /** Releases the underlying ML Kit scanner. Call when the camera is unbound. */
    fun release() {
        scanner.close()
    }

    private fun deliver(raw: String) {
        val now = System.currentTimeMillis()
        if (raw == lastValue && now - lastValueAt < COOLDOWN_MS) {
            return
        }
        lastValue = raw
        lastValueAt = now
        if (Looper.myLooper() == Looper.getMainLooper()) {
            onBarcodeDetected(raw)
        } else {
            mainHandler.post { onBarcodeDetected(raw) }
        }
    }

    private companion object {
        /** Ignore a repeat of the exact same value inside this window. */
        const val COOLDOWN_MS = 4_000L
    }
}
