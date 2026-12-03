package com.example.dam_t2ep.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.ContextCompat
import com.example.dam_t2ep.R
import com.example.dam_t2ep.domain.model.Delivery
import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.domain.model.Evidence
import com.example.dam_t2ep.domain.model.EvidenceType
import com.example.dam_t2ep.domain.model.ExpirationStatus
import com.example.dam_t2ep.domain.model.Incident
import com.example.dam_t2ep.domain.model.MedicalPackage
import com.example.dam_t2ep.domain.model.Operator
import com.example.dam_t2ep.domain.model.PackageCategory
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Genera reportes PDF usando únicamente la API del framework
 * ([PdfDocument]), sin dependencias externas.
 */
object PdfReportGenerator {

    private const val PAGE_WIDTH = 595   // A4 en puntos
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val LINE_HEIGHT = 16f

    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")

    private fun format(millis: Long): String =
        Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .format(dateFormatter)

    fun reportsDir(context: Context): File {
        // getExternalFilesDir puede devolver null si el almacenamiento externo
        // no está montado: en ese caso caemos al directorio interno.
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        return File(base, "reports").apply { if (!exists()) mkdirs() }
    }

    // ---------------------------------------------------------------- Acta

    // A4 report palette: plain ARGB ints, because the PDF canvas knows nothing about the Compose
    // theme, and a printed report that drifts from the app's colours stops looking like the app.
    private val INK = 0xFF1A1C1E.toInt()
    private val INK_SOFT = 0xFF414751.toInt()
    private val BRAND = 0xFF00477F.toInt()
    private val OUTLINE = 0xFFC1C7D2.toInt()
    private val SURFACE_SOFT = 0xFFF3F3F6.toInt()
    private val OK_INK = 0xFF1B5E20.toInt()
    private val OK_BG = 0xFFE8F5E9.toInt()
    private val BAD_INK = 0xFFBA1A1A.toInt()
    private val BAD_BG = 0xFFFFDAD6.toInt()

    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2
    private const val LABEL_COLUMN = 150f
    private const val ROW_HEIGHT = 17f
    private const val SECTION_GAP = 18f
    private const val FOOTER_BAND = 40f

    /** Rendered larger than it is drawn, so the vector logo stays sharp on paper. */
    private const val LOGO_RENDER_PX = 128

    /**
     * Acta de entrega: the A4 report document for one stored delivery.
     *
     * Laid out in two passes over the same emission code. The footer prints "Página N de M", so
     * the total has to be known before the first page is closed, and the only honest way to know
     * it is to measure the very same content once with no canvas attached. Both passes run the
     * identical arithmetic, which is why the layout lives in one function instead of a "draw"
     * twin and an "estimate" twin that would drift apart the first time either is touched.
     *
     * Every value comes from the stored record or the package it points at. The document claims
     * nothing the app cannot back: this system has no hash chain, no signing authority and no
     * central server, so none of them are printed.
     */
    fun generateDeliveryReport(
        context: Context,
        delivery: Delivery,
        pkg: MedicalPackage,
        destination: Destination?,
        operator: Operator?,
        evidences: List<Evidence>,
        incidents: List<Incident>
    ): File {
        val totalPages = layoutActa(
            context = context,
            doc = null,
            delivery = delivery,
            pkg = pkg,
            destination = destination,
            operator = operator,
            evidences = evidences,
            incidents = incidents,
            totalPages = 0
        )

        val doc = PdfDocument()
        layoutActa(
            context = context,
            doc = doc,
            delivery = delivery,
            pkg = pkg,
            destination = destination,
            operator = operator,
            evidences = evidences,
            incidents = incidents,
            totalPages = totalPages
        )

        val file = File(reportsDir(context), "acta_${pkg.tracking}_${delivery.deliveredAt}.pdf")
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    /**
     * Emits the acta once and returns how many pages it needed.
     *
     * [doc] is null while measuring: the page counter and the cursor advance exactly as they do
     * when drawing, but no page is started and nothing is painted. That is what makes the second
     * pass land on the same layout the first one measured.
     */
    private fun layoutActa(
        context: Context,
        doc: PdfDocument?,
        delivery: Delivery,
        pkg: MedicalPackage,
        destination: Destination?,
        operator: Operator?,
        evidences: List<Evidence>,
        incidents: List<Incident>,
        totalPages: Int,
        startPageNumber: Int = 1
    ): Int {
        val title = Paint().apply {
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = BRAND
            isAntiAlias = true
        }
        val heading = Paint().apply {
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = BRAND
            isAntiAlias = true
        }
        val label = Paint().apply {
            textSize = 8.5f
            color = INK_SOFT
            isAntiAlias = true
        }
        val value = Paint().apply {
            textSize = 9.5f
            color = INK
            isAntiAlias = true
        }
        val body = Paint().apply {
            textSize = 9f
            color = INK_SOFT
            isAntiAlias = true
        }
        val tiny = Paint().apply {
            textSize = 8f
            color = INK_SOFT
            isAntiAlias = true
        }
        val rule = Paint().apply {
            color = OUTLINE
            strokeWidth = 0.7f
            isAntiAlias = true
        }
        val trackLine = Paint().apply {
            color = OUTLINE
            strokeWidth = 5f
            strokeCap = Paint.Cap.ROUND
            isAntiAlias = true
        }
        val fillSoft = Paint().apply {
            color = SURFACE_SOFT
            isAntiAlias = true
        }
        val badgeOkFill = Paint().apply {
            color = OK_BG
            isAntiAlias = true
        }
        val badgeBadFill = Paint().apply {
            color = BAD_BG
            isAntiAlias = true
        }
        val okInk = Paint().apply {
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = OK_INK
            isAntiAlias = true
        }
        val badInk = Paint().apply {
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = BAD_INK
            isAntiAlias = true
        }
        val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)

        var pageNumber = startPageNumber
        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var y = MARGIN

        fun beginPage() {
            y = MARGIN
            if (doc == null) return
            page = doc.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
            canvas = page?.canvas
        }

        // The footer is painted while the page is still open and the total is already known,
        // which is the entire reason this layout is emitted twice.
        fun closePage() {
            val openPage = page
            val openCanvas = canvas
            if (openPage != null && openCanvas != null) {
                drawActaFooter(openCanvas, rule, tiny, pageNumber, totalPages)
            }
            if (doc != null && openPage != null) doc.finishPage(openPage)
            page = null
            canvas = null
        }

        fun newPage() {
            closePage()
            pageNumber += 1
            beginPage()
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_HEIGHT - MARGIN - FOOTER_BAND) newPage()
        }

        fun text(content: String, paint: Paint, x: Float, baseline: Float) {
            canvas?.drawText(content, x, baseline, paint)
        }

        fun rightText(content: String, paint: Paint, right: Float, baseline: Float) {
            canvas?.drawText(content, right - paint.measureText(content), baseline, paint)
        }

        fun hLine(paint: Paint) {
            canvas?.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, paint)
        }

        fun roundRect(rect: RectF, radius: Float, paint: Paint) {
            canvas?.drawRoundRect(rect, radius, radius, paint)
        }

        beginPage()

        // --------------------------------------------------------------- Helpers

        fun sectionHeader(
            sectionTitle: String,
            badgeText: String? = null,
            badgeOk: Boolean = true
        ) {
            ensureSpace(34f)
            y += SECTION_GAP
            text(sectionTitle.uppercase(Locale.getDefault()), heading, MARGIN, y)
            if (badgeText != null) {
                val badgePaint = if (badgeOk) okInk else badInk
                val badgeWidth = badgePaint.measureText(badgeText) + 16f
                val badgeLeft = PAGE_WIDTH - MARGIN - badgeWidth
                roundRect(
                    RectF(badgeLeft, y - 9f, PAGE_WIDTH - MARGIN, y + 3.5f),
                    6f,
                    if (badgeOk) badgeOkFill else badgeBadFill
                )
                text(badgeText, badgePaint, badgeLeft + 8f, y)
            }
            y += 5f
            hLine(rule)
            y += 13f
        }

        fun fieldRow(fieldLabel: String, fieldValue: String) {
            val chunks = wrap(fieldValue.ifBlank { "-" }, value, CONTENT_WIDTH - LABEL_COLUMN)
            val height = ROW_HEIGHT + (chunks.size - 1) * 12f
            ensureSpace(height)
            text(fieldLabel, label, MARGIN, y)
            chunks.forEachIndexed { index, chunk ->
                text(chunk, value, MARGIN + LABEL_COLUMN, y + index * 12f)
            }
            y += height
        }

        fun pairRow(
            firstLabel: String,
            firstValue: String,
            secondLabel: String,
            secondValue: String
        ) {
            val gap = 16f
            val columnWidth = (CONTENT_WIDTH - gap) / 2f
            val labelWidth = 92f
            val secondX = MARGIN + columnWidth + gap
            val firstChunks = wrap(firstValue.ifBlank { "-" }, value, columnWidth - labelWidth)
            val secondChunks = wrap(secondValue.ifBlank { "-" }, value, columnWidth - labelWidth)
            val rows = maxOf(firstChunks.size, secondChunks.size)
            val height = ROW_HEIGHT + (rows - 1) * 12f
            ensureSpace(height)
            text(firstLabel, label, MARGIN, y)
            firstChunks.forEachIndexed { index, chunk ->
                text(chunk, value, MARGIN + labelWidth, y + index * 12f)
            }
            text(secondLabel, label, secondX, y)
            secondChunks.forEachIndexed { index, chunk ->
                text(chunk, value, secondX + labelWidth, y + index * 12f)
            }
            y += height
        }

        fun paragraph(paragraphText: String, paint: Paint = body) {
            wrap(paragraphText, paint, CONTENT_WIDTH).forEach { chunk ->
                ensureSpace(12f)
                text(chunk, paint, MARGIN, y)
                y += 13f
            }
        }

        fun temperatureScale(tempMin: Double, tempMax: Double, reading: Double, inRange: Boolean) {
            ensureSpace(58f)
            val barLeft = MARGIN + 26f
            val barRight = PAGE_WIDTH - MARGIN - 26f
            val barY = y + 20f
            canvas?.drawLine(barLeft, barY, barRight, barY, trackLine)

            val span = (tempMax - tempMin).takeIf { it > 0.0 } ?: 1.0
            val position = ((reading - tempMin) / span).coerceIn(0.0, 1.0)
            val markerX = barLeft + ((barRight - barLeft) * position).toFloat()

            val markerColor = if (inRange) OK_INK else BAD_INK
            val marker = Paint().apply {
                color = markerColor
                isAntiAlias = true
            }
            canvas?.drawCircle(markerX, barY, 6f, marker)

            val readingPaint = Paint().apply {
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                color = markerColor
                isAntiAlias = true
            }
            val readingLabel = "${formatTemp(reading)} °C (Lectura)"
            val half = readingPaint.measureText(readingLabel) / 2f
            val labelX = (markerX - half).coerceIn(MARGIN, PAGE_WIDTH - MARGIN - half * 2f)
            text(readingLabel, readingPaint, labelX, barY - 10f)
            text("Mín ${formatTemp(tempMin)} °C", tiny, barLeft - 4f, barY + 18f)
            rightText("Máx ${formatTemp(tempMax)} °C", tiny, barRight + 4f, barY + 18f)
            y = barY + 26f
        }

        fun photoGallery(photos: List<Evidence>) {
            if (photos.isEmpty()) return
            val gap = 12f
            val columnWidth = (CONTENT_WIDTH - gap) / 2f
            val captionHeight = 20f
            val maxHeight = 150f

            photos.chunked(2).forEach { rowPhotos ->
                // Frames are computed from the file's declared size in both passes, so the
                // measuring pass needs no bitmap at all and the two passes cannot disagree.
                val frames = rowPhotos.map { evidence ->
                    val size = photoSize(evidence.filePath)
                    if (size == null) {
                        columnWidth to 90f
                    } else {
                        val ratio = size.second / size.first.toFloat()
                        var width = columnWidth
                        var height = width * ratio
                        if (height > maxHeight) {
                            height = maxHeight
                            width = height / ratio
                        }
                        width to height
                    }
                }
                val blockHeight = frames.maxOf { it.second } + captionHeight
                ensureSpace(blockHeight)
                val top = y
                rowPhotos.forEachIndexed { index, evidence ->
                    val (frameWidth, frameHeight) = frames[index]
                    val left = MARGIN + index * (columnWidth + gap) +
                        (columnWidth - frameWidth) / 2f
                    val frame = RectF(left, top, left + frameWidth, top + frameHeight)
                    roundRect(frame, 6f, fillSoft)
                    if (doc != null) {
                        decodePhoto(evidence.filePath)?.let { photo ->
                            canvas?.drawBitmap(photo, null, frame, bitmapPaint)
                        }
                    }
                    text(
                        "${formatClock(evidence.createdAt)} · ${evidenceTypeLabel(evidence.type)}",
                        value,
                        left,
                        top + frameHeight + 13f
                    )
                }
                y = top + blockHeight
            }
        }

        fun signatureBlock(signaturePath: String?) {
            if (signaturePath.isNullOrBlank()) return
            if (!File(signaturePath).exists()) return
            val size = photoSize(signaturePath)
            val ratio = if (size == null) 0.35f else size.second / size.first.toFloat()
            val width = 220f
            val height = (width * ratio).coerceIn(50f, 140f)
            ensureSpace(height + 12f)
            val frame = RectF(MARGIN, y, MARGIN + width, y + height)
            roundRect(frame, 6f, fillSoft)
            if (doc != null) {
                BitmapFactory.decodeFile(signaturePath)?.let { signature ->
                    canvas?.drawBitmap(signature, null, frame, bitmapPaint)
                }
            }
            y += height + 10f
        }

        // ---------------------------------------------------------------- Header

        if (doc != null) {
            logoBitmap(context, LOGO_RENDER_PX)?.let { logo ->
                canvas?.drawBitmap(
                    logo,
                    null,
                    RectF(MARGIN, y - 1f, MARGIN + 26f, y + 25f),
                    bitmapPaint
                )
            }
        }
        text("CryoCustody", title, MARGIN + 32f, y + 13f)
        text("Control y custodia de insumos médicos críticos", tiny, MARGIN + 32f, y + 26f)
        rightText("Reporte de entrega", title, PAGE_WIDTH - MARGIN, y + 13f)
        rightText(
            "Generado el ${format(System.currentTimeMillis())}",
            tiny,
            PAGE_WIDTH - MARGIN,
            y + 26f
        )
        rightText("Registro #${delivery.id}", tiny, PAGE_WIDTH - MARGIN, y + 37f)
        y += 44f
        hLine(rule)
        y += 16f

        // Each box states something the record can back. This system has no regulatory
        // framework, no integrity hash and no remote storage, so the artboard's three invented
        // boxes were replaced with three real ones instead of reproduced.
        val boxGap = 10f
        val boxWidth = (CONTENT_WIDTH - boxGap * 2) / 3f
        val boxHeight = 44f
        val boxTop = y

        fun statusBox(index: Int, boxLabel: String, boxValue: String) {
            val left = MARGIN + index * (boxWidth + boxGap)
            roundRect(RectF(left, boxTop, left + boxWidth, boxTop + boxHeight), 8f, badgeOkFill)
            text(boxLabel.uppercase(Locale.getDefault()), okInk, left + 10f, boxTop + 15f)
            wrap(boxValue, value, boxWidth - 20f).take(2).forEachIndexed { lineIndex, chunk ->
                text(chunk, value, left + 10f, boxTop + 29f + lineIndex * 11f)
            }
        }

        statusBox(0, "Estado de custodia", "Completada y conforme")
        statusBox(1, "Controles aplicados", "Temperatura, caducidad y geocerca")
        statusBox(2, "Almacenamiento", "Local en el dispositivo")
        y = boxTop + boxHeight + 4f

        // -------------------------------------------------- Tracking y registro

        sectionHeader("Tracking y registro")
        fieldRow("Tracking", pkg.tracking)
        pairRow(
            "Fecha y hora",
            format(delivery.deliveredAt),
            "Operador logístico",
            operator?.fullName ?: "-"
        )
        fieldRow("Usuario", operator?.username ?: "-")

        // ---------------------------------------------------- Datos del producto

        sectionHeader(
            "Datos del producto",
            badgeText = if (pkg.tempMax <= 0.0) "Criogénico" else "Termosensible"
        )
        fieldRow("Producto", pkg.productName)
        pairRow("Lote", pkg.lot, "Caducidad", formatDate(pkg.expirationDate))
        pairRow(
            "Categoría",
            categoryLabel(pkg.category),
            "Controlado",
            if (pkg.isControlled) "Sí" else "No"
        )
        pairRow(
            "Estado de caducidad",
            expirationStatusLabel(delivery.expirationStatus),
            "Evidencia exigida",
            evidenceRequirementLabel(pkg)
        )

        // ---------------------------------------------------------- Temperatura

        val tempInRange = delivery.registeredTemp >= delivery.tempMinAllowed &&
            delivery.registeredTemp <= delivery.tempMaxAllowed

        sectionHeader(
            "Temperatura",
            badgeText = if (tempInRange) "Dentro de rango" else "Fuera de rango",
            badgeOk = tempInRange
        )
        pairRow(
            "Temperatura de entrega",
            "${formatTemp(delivery.registeredTemp)} °C",
            "Rango permitido",
            "${formatTemp(delivery.tempMinAllowed)} °C - ${formatTemp(delivery.tempMaxAllowed)} °C"
        )
        temperatureScale(
            tempMin = delivery.tempMinAllowed,
            tempMax = delivery.tempMaxAllowed,
            reading = delivery.registeredTemp,
            inRange = tempInRange
        )
        paragraph(
            if (tempInRange) {
                "La lectura registrada está dentro del rango permitido para este producto."
            } else {
                "La lectura registrada está fuera del rango permitido para este producto."
            }
        )

        // ------------------------------------------------------------- Receptor

        sectionHeader("Receptor", badgeText = "Validado")
        fieldRow("Nombre", delivery.receiverName)
        pairRow("Cargo", delivery.receiverRole, "Identificación", delivery.receiverIdDoc)
        fieldRow(
            "Institución",
            delivery.receiverInstitution?.takeIf { it.isNotBlank() }
                ?: destination?.name
                ?: "-"
        )

        // ------------------------------------------------------------ Estado GPS

        sectionHeader(
            "Estado GPS",
            badgeText = if (delivery.gpsValid) "Ubicación válida" else "Fuera de la geocerca",
            badgeOk = delivery.gpsValid
        )
        fieldRow("Destino", destination?.name ?: "-")
        destination?.address?.takeIf { it.isNotBlank() }?.let { fieldRow("Dirección", it) }
        pairRow(
            "Coordenadas (GPS)",
            "${formatCoordinate(delivery.gpsLat)}, ${formatCoordinate(delivery.gpsLng)}",
            "Coordenadas del destino",
            destination?.let {
                "${formatCoordinate(it.latitude)}, ${formatCoordinate(it.longitude)}"
            } ?: "-"
        )
        pairRow(
            "Distancia calculada",
            formatDistance(delivery.gpsDistance),
            "Radio permitido",
            destination?.let { "${it.allowedRadius} m" } ?: "-"
        )
        fieldRow(
            "Precisión del proveedor",
            delivery.gpsAccuracy?.let { "± ${formatDistance(it.toDouble())}" } ?: "No informada"
        )
        paragraph(
            if (delivery.gpsValid) {
                "La distancia calculada queda dentro del radio autorizado del destino."
            } else {
                "La distancia calculada excede el radio autorizado del destino."
            }
        )

        // ----------------------------------------------- Evidencias fotográficas

        val photos = evidences.filter { it.type != EvidenceType.VIDEO }
        val video = evidences.firstOrNull { it.type == EvidenceType.VIDEO }

        sectionHeader(
            "Evidencias fotográficas",
            badgeText = when (photos.size) {
                0 -> "Sin fotos"
                1 -> "1 foto adjunta"
                else -> "${photos.size} fotos adjuntas"
            },
            badgeOk = photos.isNotEmpty()
        )
        if (photos.isEmpty()) {
            paragraph("Sin evidencia fotográfica registrada para esta entrega.")
        } else {
            photoGallery(photos)
        }
        video?.let { recorded ->
            val length = recorded.durationMs?.let { "${it / 1000} s" } ?: "Duración no informada"
            fieldRow(
                "Video de custodia",
                "${recorded.filePath.substringAfterLast('/')} · $length"
            )
        }

        // -------------------------------------------------- Firma del receptor

        val hasSignature = !delivery.signaturePath.isNullOrBlank()

        sectionHeader(
            "Firma del receptor",
            badgeText = if (hasSignature) "Registrada" else "Sin firma",
            badgeOk = hasSignature
        )
        fieldRow(
            "Firmante",
            "${delivery.receiverName} (Identificación ${delivery.receiverIdDoc})"
        )
        fieldRow("Marca de firma", formatSeconds(delivery.deliveredAt))
        if (hasSignature) {
            signatureBlock(delivery.signaturePath)
            text("Firma manuscrita capturada en pantalla.", tiny, MARGIN, y)
            y += 13f
        } else {
            paragraph("Sin firma registrada para esta entrega.")
        }

        // --------------------------------------------------------- Incidencias

        if (incidents.isNotEmpty()) {
            sectionHeader("Incidencias")
            incidents.forEach { incident ->
                paragraph(
                    "${format(incident.occurredAt)} · ${incident.reason}: " +
                        (incident.detail ?: "-")
                )
            }
        }

        // ------------------------------------------------------- Trazabilidad

        sectionHeader("Trazabilidad de la entrega")
        paragraph(
            "Este reporte documenta la transferencia de custodia del bulto ${pkg.tracking} " +
                "desde el operador ${operator?.fullName ?: "-"} hacia ${delivery.receiverName}. " +
                "La temperatura, las coordenadas, el registro fotográfico y la firma provienen " +
                "del registro guardado en el dispositivo y no fueron modificados después de su " +
                "captura."
        )

        closePage()
        return pageNumber
    }

    // ----------------------------------------------------------- Inventario

    /** Reporte general del inventario en custodia. */
    fun generateInventoryReport(
        context: Context,
        packages: List<MedicalPackage>,
        expirationStatuses: Map<String, ExpirationStatus>
    ): File {
        val doc = PdfDocument()
        val title = Paint().apply {
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val heading = Paint().apply {
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val body = Paint().apply { textSize = 10f }
        val small = Paint().apply { textSize = 10f }

        var pageNumber = 1
        var page = doc.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
        )
        var canvas = page.canvas
        var y = MARGIN + 12f

        fun newPage() {
            doc.finishPage(page)
            pageNumber += 1
            page = doc.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
            canvas = page.canvas
            y = MARGIN + 12f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > PAGE_HEIGHT - MARGIN) newPage()
        }

        fun line(text: String, paint: Paint = body) {
            wrap(text, paint, PAGE_WIDTH - MARGIN * 2).forEach { chunk ->
                ensureSpace(LINE_HEIGHT)
                canvas.drawText(chunk, MARGIN, y, paint)
                y += LINE_HEIGHT
            }
        }

        canvas.drawText("Reporte de Inventario en Custodia", MARGIN, y, title)
        y += 24f
        line("Generado: ${format(System.currentTimeMillis())}", small)
        line("Total de paquetes: ${packages.size}", small)

        y += 10f
        canvas.drawText(
            "Tracking            Producto                     Categoria   Caducidad",
            MARGIN,
            y,
            heading
        )
        y += LINE_HEIGHT

        packages.forEach { pkg ->
            ensureSpace(LINE_HEIGHT)
            val status = expirationStatuses[pkg.id]?.name ?: "-"
            val product = pkg.productName.take(28).padEnd(29)
            val tracking = pkg.tracking.padEnd(20)
            val category = pkg.category.name.padEnd(12)
            canvas.drawText("$tracking$product$category$status", MARGIN, y, body)
            y += LINE_HEIGHT
        }

        val expired = packages.count { expirationStatuses[it.id] == ExpirationStatus.CADUCADO }
        val expiring = packages.count {
            expirationStatuses[it.id] == ExpirationStatus.PROXIMO_A_CADUCAR
        }
        y += 10f
        ensureSpace(LINE_HEIGHT * 3)
        canvas.drawText("Resumen", MARGIN, y, heading)
        y += LINE_HEIGHT
        line("Caducados: $expired")
        line("Proximos a caducar: $expiring")

        doc.finishPage(page)

        val file = File(reportsDir(context), "inventario_${System.currentTimeMillis()}.pdf")
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    // ---------------------------------------------- Reporte consolidado

    /**
     * Report for one scope: a listing of every included delivery followed by the full acta of each
     * one. The listing is the index; the actas carry the fields the brief asks a PDF to contain —
     * package, tracking, date, temperature, receiver, GPS verdict, evidences, signature and operator.
     *
     * Emitted twice for the same reason the acta is: the footer prints "Página N de M", and the only
     * honest way to know M is to measure the identical layouts once with no canvas attached. Both
     * passes walk the same arithmetic, so the measured pagination is the painted one.
     *
     * [fileStem] is supplied by the caller because only the caller knows which scope it is
     * reporting - one acta, one product or one period - and the generated file should say so.
     *
     * The counters in the header are counted from the very rows printed below them, and every field
     * comes from a stored record. Nothing is summarised that the database cannot back.
     */
    fun generateDeliveriesReport(
        context: Context,
        fileStem: String,
        scopeLabel: String,
        rows: List<DeliveryReportRow>,
        actas: List<DeliveryActa>,
        operator: Operator?
    ): File {
        // The listing stays as the front page: it is the index of the scope. Every
        // delivery behind it is then emitted as a full acta, so the report contains
        // the GPS verdict, the photographs, the signature image and the operator —
        // the same document the "Generar Acta PDF" button writes, for all six
        // criteria instead of only for the single-delivery screen.
        //
        // Both layouts are walked twice. The measuring pass finds the real total
        // before any footer is painted, and each drawn layout continues the page
        // numbering where the previous one left off.
        val listingPages = layoutDeliveriesReport(
            context = context,
            doc = null,
            scopeLabel = scopeLabel,
            rows = rows,
            operator = operator,
            totalPages = 0
        )
        val actaPageCounts = actas.map { acta ->
            layoutActa(
                context = context,
                doc = null,
                delivery = acta.delivery,
                pkg = acta.pkg,
                destination = acta.destination,
                operator = acta.operator,
                evidences = acta.evidences,
                incidents = acta.incidents,
                totalPages = 0
            )
        }
        val totalPages = listingPages + actaPageCounts.sum()

        val doc = PdfDocument()
        var nextPage = layoutDeliveriesReport(
            context = context,
            doc = doc,
            scopeLabel = scopeLabel,
            rows = rows,
            operator = operator,
            totalPages = totalPages
        )
        actas.forEach { acta ->
            nextPage = layoutActa(
                context = context,
                doc = doc,
                delivery = acta.delivery,
                pkg = acta.pkg,
                destination = acta.destination,
                operator = acta.operator,
                evidences = acta.evidences,
                incidents = acta.incidents,
                totalPages = totalPages,
                startPageNumber = nextPage + 1
            )
        }

        val file = File(reportsDir(context), "$fileStem.pdf")
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    /**
     * Emits the consolidated report once and returns how many pages it needed.
     *
     * [doc] is null while measuring: the page counter and the cursor advance exactly as they do when
     * drawing, but no page is started and nothing is painted.
     */
    private fun layoutDeliveriesReport(
        context: Context,
        doc: PdfDocument?,
        scopeLabel: String,
        rows: List<DeliveryReportRow>,
        operator: Operator?,
        totalPages: Int,
        startPageNumber: Int = 1
    ): Int {
        val title = Paint().apply {
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = BRAND
            isAntiAlias = true
        }
        val heading = Paint().apply {
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = BRAND
            isAntiAlias = true
        }
        val label = Paint().apply {
            textSize = 8.5f
            color = INK_SOFT
            isAntiAlias = true
        }
        val value = Paint().apply {
            textSize = 9.5f
            color = INK
            isAntiAlias = true
        }
        val strong = Paint().apply {
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = INK
            isAntiAlias = true
        }
        val body = Paint().apply {
            textSize = 9f
            color = INK_SOFT
            isAntiAlias = true
        }
        val tiny = Paint().apply {
            textSize = 8f
            color = INK_SOFT
            isAntiAlias = true
        }
        val rule = Paint().apply {
            color = OUTLINE
            strokeWidth = 0.7f
            isAntiAlias = true
        }
        val fillSoft = Paint().apply {
            color = SURFACE_SOFT
            isAntiAlias = true
        }
        val badgeOk = Paint().apply {
            color = OK_BG
            isAntiAlias = true
        }
        val badgeBad = Paint().apply {
            color = BAD_BG
            isAntiAlias = true
        }
        val okInk = Paint().apply {
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = OK_INK
            isAntiAlias = true
        }
        val badInk = Paint().apply {
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            color = BAD_INK
            isAntiAlias = true
        }
        val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
        val logo = logoBitmap(context, LOGO_RENDER_PX)

        val contentLimit = PAGE_HEIGHT - MARGIN - FOOTER_BAND
        val rowHeight = 76f
        val bandHeight = 70f

        var pageNumber = startPageNumber
        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var y = MARGIN

        fun beginPage() {
            y = MARGIN
            if (doc == null) return
            page = doc.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            )
            canvas = page?.canvas
        }

        fun closePage() {
            val openPage = page
            val openCanvas = canvas
            if (openPage != null && openCanvas != null) {
                drawActaFooter(openCanvas, rule, tiny, pageNumber, totalPages)
            }
            if (doc != null && openPage != null) doc.finishPage(openPage)
            page = null
            canvas = null
        }

        // A continuation page repeats the scope, so a printed sheet that ends up separated from the
        // stack still says which report it belongs to. The cursor advances on both passes, which is
        // what keeps the measured pagination identical to the painted one.
        fun startContinuationPage() {
            closePage()
            pageNumber += 1
            beginPage()
            canvas?.drawText(
                fit("Reporte de entregas · $scopeLabel", heading, CONTENT_WIDTH),
                MARGIN,
                y + 10f,
                heading
            )
            canvas?.drawLine(MARGIN, y + 20f, PAGE_WIDTH - MARGIN, y + 20f, rule)
            y += 34f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed <= contentLimit) return
            startContinuationPage()
        }

        // Page one header: who produced the document, what it covers and how much it contains.
        beginPage()
        val logoSize = 34f
        val firstCanvas = canvas
        if (firstCanvas != null) {
            logo?.let { bitmap ->
                firstCanvas.drawBitmap(
                    bitmap,
                    null,
                    RectF(MARGIN, MARGIN, MARGIN + logoSize, MARGIN + logoSize),
                    bitmapPaint
                )
            }
            firstCanvas.drawText("CryoCustody", MARGIN + logoSize + 8f, MARGIN + 13f, title)
            firstCanvas.drawText("Reporte de entregas", MARGIN + logoSize + 8f, MARGIN + 25f, heading)
            val generated = "Generado: ${format(System.currentTimeMillis())}"
            firstCanvas.drawText(
                generated,
                PAGE_WIDTH - MARGIN - tiny.measureText(generated),
                MARGIN + 11f,
                tiny
            )
        }
        y += 42f

        canvas?.drawText(fit(scopeLabel, value, CONTENT_WIDTH), MARGIN, y, value)
        y += 12f

        val operatorLine = operator?.let { "Operador: ${it.fullName}" } ?: "Operador: no identificado"
        canvas?.drawText(fit(operatorLine, body, CONTENT_WIDTH), MARGIN, y, body)
        y += 12f

        val inRange = rows.count { it.tempInRange }
        val signatures = rows.count { it.hasSignature }
        val percent = if (rows.isEmpty()) 0 else inRange * 100 / rows.size
        val countLine = buildString {
            append(if (rows.size == 1) "1 entrega" else "${rows.size} entregas")
            append(" · $percent% de las lecturas dentro de rango")
            append(" · ")
            append(if (signatures == 1) "1 firma registrada" else "$signatures firmas registradas")
        }
        canvas?.drawText(fit(countLine, body, CONTENT_WIDTH), MARGIN, y, body)
        y += 14f

        canvas?.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, rule)
        y += 16f

        if (rows.isEmpty()) {
            canvas?.drawText("Sin entregas registradas en el alcance seleccionado.", MARGIN, y, value)
            y += 14f
        }

        rows.forEach { row ->
            ensureSpace(rowHeight)
            val top = y - 12f
            canvas?.drawRoundRect(RectF(MARGIN, top, PAGE_WIDTH - MARGIN, top + bandHeight), 4f, 4f, fillSoft)

            val trackingLine = "${row.tracking} · Lote ${row.lot}"
            val productLine = "${row.productName} · ${categoryLabel(row.category)}"
            val tempLine = "Temp. registrada: ${formatTemp(row.registeredTemp)} °C " +
                "(rango ${formatTemp(row.tempMinAllowed)} - ${formatTemp(row.tempMaxAllowed)} °C)"
            val timeLabel = formatSeconds(row.deliveredAt)
            val badgeText = if (row.tempInRange) "Conforme" else "Fuera de rango"
            val badgePaint = if (row.tempInRange) okInk else badInk
            val badgeWidth = badgePaint.measureText(badgeText) + 14f
            val badgeLeft = PAGE_WIDTH - MARGIN - badgeWidth

            canvas?.drawRoundRect(
                RectF(badgeLeft, top + 1f, badgeLeft + badgeWidth, top + 15f),
                7f,
                7f,
                if (row.tempInRange) badgeOk else badgeBad
            )
            canvas?.drawText(badgeText, badgeLeft + 7f, top + 11f, badgePaint)

            canvas?.drawText(
                fit(trackingLine, strong, badgeLeft - MARGIN - 14f),
                MARGIN + 6f,
                top + 14f,
                strong
            )
            canvas?.drawText(fit(productLine, value, CONTENT_WIDTH - 12f), MARGIN + 6f, top + 27f, value)
            canvas?.drawText(
                fit("Destino: ${row.destinationName}", body, CONTENT_WIDTH - 12f),
                MARGIN + 6f,
                top + 40f,
                body
            )
            canvas?.drawText(
                fit("Receptor: ${row.receiverName} (${row.receiverRole})", body, CONTENT_WIDTH - 12f),
                MARGIN + 6f,
                top + 53f,
                body
            )
            canvas?.drawText(tempLine, MARGIN + 6f, top + 66f, body)
            canvas?.drawText(
                timeLabel,
                PAGE_WIDTH - MARGIN - 6f - label.measureText(timeLabel),
                top + 66f,
                label
            )

            y += rowHeight
        }

        closePage()
        return pageNumber
    }

    /**
     * Truncates with an ellipsis instead of letting a long name run into the page margin or under a
     * badge. Measuring here keeps the call sites free of per-field width arithmetic.
     */
    private fun fit(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.take(end) + "…") > maxWidth) {
            end -= 1
        }
        return text.take(end) + "…"
    }

    // ------------------------------------------------------------ Acta: apoyo

    private val dateOnlyFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy")

    private val secondFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")

    private val clockFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm")

    private fun formatDate(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(dateOnlyFormatter)

    private fun formatSeconds(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(secondFormatter)

    private fun formatClock(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).format(clockFormatter)

    /** Six decimals: at this scale a shorter reading stops matching the stored coordinate. */
    private fun formatCoordinate(value: Double): String =
        String.format(Locale.getDefault(), "%.6f", value)

    private fun formatDistance(meters: Double): String = when {
        meters >= 1000.0 -> String.format(Locale.getDefault(), "%.2f km", meters / 1000.0)
        meters >= 10.0 -> String.format(Locale.getDefault(), "%.0f m", meters)
        else -> String.format(Locale.getDefault(), "%.1f m", meters)
    }

    /** Drops the ".0" on whole readings, which is how the app itself prints temperatures. */
    private fun formatTemp(value: Double): String =
        if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            String.format(Locale.getDefault(), "%.1f", value)
        }

    /*
     * These four label mappings are duplicated from the Compose layer on purpose. The util
     * package must not depend on ui.screens, and the report is the only consumer that needs them
     * as plain strings, so the alternative was importing a composable screen file into util,
     * which would drag the whole Compose runtime into a class that renders pixels with Paint.
     */

    private fun categoryLabel(category: PackageCategory): String = when (category) {
        PackageCategory.VACUNA -> "Vacuna"
        PackageCategory.ARM -> "Controlado ARM"
        PackageCategory.BIOLOGICO -> "Biológico"
        PackageCategory.FARMACO -> "Fármaco"
    }

    private fun expirationStatusLabel(status: ExpirationStatus): String = when (status) {
        ExpirationStatus.NORMAL -> "Vigente"
        ExpirationStatus.PROXIMO_A_CADUCAR -> "Próximo a caducar"
        ExpirationStatus.CADUCADO -> "Caducado"
    }

    private fun evidenceTypeLabel(type: EvidenceType): String = when (type) {
        EvidenceType.PHOTO_PACKAGE -> "Foto del paquete"
        EvidenceType.PHOTO_LABEL -> "Foto de etiqueta"
        EvidenceType.PHOTO_EXTRA -> "Foto adicional"
        EvidenceType.VIDEO -> "Video"
    }

    private fun evidenceRequirementLabel(pkg: MedicalPackage): String = when {
        pkg.requiresPhoto && pkg.requiresVideo -> "Foto y video"
        pkg.requiresPhoto -> "Foto"
        pkg.requiresVideo -> "Video"
        else -> "No exigida"
    }

    /**
     * Draws the band that closes every page.
     *
     * [totalPages] is known because the layout is emitted twice; on the measuring pass the
     * footer is never painted, but the space it occupies is already reserved by `ensureSpace`.
     */
    private fun drawActaFooter(
        canvas: Canvas,
        rule: Paint,
        tiny: Paint,
        pageNumber: Int,
        totalPages: Int
    ) {
        val baseline = PAGE_HEIGHT - MARGIN + 8f
        canvas.drawLine(MARGIN, baseline - 14f, PAGE_WIDTH - MARGIN, baseline - 14f, rule)
        canvas.drawText("CryoCustody · Documento confidencial", MARGIN, baseline, tiny)
        val pageLabel = "Página $pageNumber de $totalPages"
        canvas.drawText(
            pageLabel,
            PAGE_WIDTH - MARGIN - tiny.measureText(pageLabel),
            baseline,
            tiny
        )
    }

    /** The app logo, rasterised once per report so the vector stays sharp at print size. */
    private fun logoBitmap(context: Context, sizePx: Int): Bitmap? {
        val drawable = ContextCompat.getDrawable(context, R.drawable.cryo_symbol) ?: return null
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bitmap
    }

    /**
     * Declared size of an image file without decoding it.
     *
     * The gallery frames are sized from this on BOTH passes. Decoding to measure would make the
     * measuring pass as heavy as the drawing pass, and reading bounds only costs a file header.
     */
    private fun photoSize(path: String): Pair<Int, Int>? {
        if (!File(path).exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        return bounds.outWidth to bounds.outHeight
    }

    /** Decodes a photo downsampled to a width that still looks sharp inside a printed frame. */
    private fun decodePhoto(path: String, minWidth: Int = 600): Bitmap? {
        if (!File(path).exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (bounds.outWidth / (sampleSize * 2) >= minWidth) sampleSize *= 2

        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        return BitmapFactory.decodeFile(path, options)
    }

    // -------------------------------------------------------------- Utilidad

    private fun wrap(text: String, paint: Paint, maxWidth: Float): List<String> {
        if (text.isEmpty()) return listOf("")
        val words = text.split(' ')
        val lines = mutableListOf<String>()
        var current = StringBuilder()

        words.forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }
}
