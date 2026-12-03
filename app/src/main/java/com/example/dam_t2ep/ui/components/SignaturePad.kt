package com.example.dam_t2ep.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/**
 * Pad de firma digital.
 *
 * Las pulsaciones se acumulan como trazos ([Offset]) para poder exportarlos a
 * un [Bitmap] con [renderSignatureBitmap]. El estado de los trazos lo controla
 * quien invoca el composable.
 *
 * @param enabled con `false` el pad deja de aceptar trazos y sólo dibuja lo que
 *   ya tiene. Es lo que permite congelar una firma una vez guardada sin
 *   desmontarla de la pantalla.
 * @param placeholder lo que se muestra centrado mientras no hay ningún trazo.
 *   Se recibe como contenido en vez de como texto para que el pad siga sin
 *   conocer el idioma ni el vocabulario de la pantalla que lo usa.
 */
@Composable
fun SignaturePad(
    strokes: List<List<Offset>>,
    onStrokesChange: (List<List<Offset>>) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    strokeColor: Color = Color.Black,
    strokeWidth: Float = 5f,
    placeholder: (@Composable () -> Unit)? = null
) {
    // El gesto se instala una sola vez y vive tanto como el pad, así que leer `strokes`
    // o `onStrokesChange` directamente dentro de él congelaría los valores del
    // composition que lo instaló: cada arrastre volvería a partir de la lista tal como
    // estaba entonces y los trazos ya dibujados se perderían (o, en el primer uso, el
    // arrastre no encontraría trazo actual y no registraría ningún punto). Estos
    // contenedores mantienen el gesto leyendo siempre el valor vigente.
    val currentStrokes by rememberUpdatedState(strokes)
    val currentOnStrokesChange by rememberUpdatedState(onStrokesChange)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .background(Color.White, RoundedCornerShape(8.dp))
            .border(1.dp, Color(0xFFBDBDBD), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!enabled) {
                        Modifier
                    } else {
                        Modifier.pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    currentOnStrokesChange(currentStrokes + listOf(listOf(start)))
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val current = currentStrokes.lastOrNull()
                                        ?: return@detectDragGestures
                                    currentOnStrokesChange(
                                        currentStrokes.dropLast(1) + listOf(current + change.position)
                                    )
                                }
                            )
                        }
                    }
                )
        ) {
            strokes.forEach { stroke ->
                if (stroke.isEmpty()) return@forEach
                if (stroke.size == 1) {
                    // Un toque suelto es un punto, y un trazo de un solo punto no tiene
                    // segmento que dibujar: sin esto el toque se vería como si no hubiera
                    // pasado nada.
                    drawCircle(
                        color = strokeColor,
                        radius = strokeWidth / 2f,
                        center = stroke.first()
                    )
                    return@forEach
                }
                val path = Path().apply {
                    moveTo(stroke.first().x, stroke.first().y)
                    stroke.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(
                    path = path,
                    color = strokeColor,
                    style = Stroke(width = strokeWidth)
                )
            }
        }

        if (strokes.isEmpty() && placeholder != null) {
            placeholder()
        }
    }
}

/** Convierte los trazos del pad en un PNG en memoria, listo para persistir. */
fun renderSignatureBitmap(
    strokes: List<List<Offset>>,
    width: Int,
    height: Int
): Bitmap {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)

    val paint = Paint().apply {
        color = android.graphics.Color.BLACK
        strokeWidth = 5f
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        isAntiAlias = true
    }

    strokes.forEach { stroke ->
        if (stroke.isEmpty()) return@forEach
        if (stroke.size == 1) {
            canvas.drawPoint(stroke.first().x, stroke.first().y, paint)
            return@forEach
        }
        val path = AndroidPath().apply {
            moveTo(stroke.first().x, stroke.first().y)
            stroke.drop(1).forEach { lineTo(it.x, it.y) }
        }
        canvas.drawPath(path, paint)
    }

    return bitmap
}
