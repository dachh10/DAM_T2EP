package com.example.dam_t2ep.util

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * Almacenamiento privado de evidencia de entrega (fotos, videos y firmas).
 *
 * Los archivos viven en el directorio interno de la app, por lo que no aparecen
 * en la galería del usuario ni son accesibles desde otras aplicaciones.
 */
object EvidenceStorage {

    private const val AUTHORITY_SUFFIX = ".fileprovider"
    private const val DIR_NAME = "evidence"

    fun evidenceDir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    fun newPhotoFile(context: Context): File =
        File(evidenceDir(context), "photo_${System.currentTimeMillis()}.jpg")

    fun newVideoFile(context: Context): File =
        File(evidenceDir(context), "video_${System.currentTimeMillis()}.mp4")

    fun newSignatureFile(context: Context): File =
        File(evidenceDir(context), "signature_${System.currentTimeMillis()}.png")

    fun uriFor(context: Context, file: File): Uri =
        FileProvider.getUriForFile(
            context,
            context.packageName + AUTHORITY_SUFFIX,
            file
        )

    /** Guarda la firma capturada como PNG y devuelve su ruta absoluta. */
    fun saveSignature(context: Context, bitmap: Bitmap): String {
        val file = newSignatureFile(context)
        file.outputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
        return file.absolutePath
    }
}
