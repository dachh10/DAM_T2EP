package com.example.dam_t2ep.ui.screens.delivery

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.ui.theme.M3Error
import com.example.dam_t2ep.ui.theme.M3Primary
import com.example.dam_t2ep.ui.theme.M3Secondary
import com.example.dam_t2ep.ui.theme.M3SecondaryContainer
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerLowest

/**
 * The delivery destination is drawn as a schematic geofence, not as a map tile.
 *
 * The artboard ships its own inline SVG of a city block, so drawing it keeps the
 * screen at pixel parity without a tile fetch or a second map host. The cartography
 * colours below are illustration, not theme semantics: they describe streets and
 * buildings, so they stay local instead of diluting the design tokens.
 *
 * The geofence circle is a fixed illustration and carries no distance scale — a
 * 100 m fence is invisible at city scale, so implying one would be a lie. The real
 * radius, the destination name and its address are printed underneath the preview,
 * and the live position check happens in step 4.
 */
private val MapBase = Color(0xFFE8ECEF)
private val MapPark = Color(0xFFDCE7E1)
private val MapBlock = Color(0xFFDFE3E7)
private val MapBuilding = Color(0xFFD0DBE5)

/** Artboard viewBox: the SVG is authored at 320 x 160 and scaled to fit. */
private const val VIEW_BOX_WIDTH = 320f
private const val VIEW_BOX_HEIGHT = 160f

@Composable
fun DestinationMapPreview(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MapBase),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // The artboard uses `preserveAspectRatio="xMidYMid slice"`: scale to
            // cover and centre, letting the overflow crop.
            val scale = maxOf(size.width / VIEW_BOX_WIDTH, size.height / VIEW_BOX_HEIGHT)
            val offsetX = (size.width - VIEW_BOX_WIDTH * scale) / 2f
            val offsetY = (size.height - VIEW_BOX_HEIGHT * scale) / 2f

            fun x(value: Float) = offsetX + value * scale
            fun y(value: Float) = offsetY + value * scale

            drawRect(color = MapBase)

            // Park wedge in the north-west corner.
            val park = Path().apply {
                moveTo(x(0f), y(0f))
                lineTo(x(110f), y(0f))
                lineTo(x(90f), y(65f))
                lineTo(x(0f), y(50f))
                close()
            }
            drawPath(path = park, color = MapPark)

            // Secondary zones.
            drawRoundRect(
                color = MapBlock,
                topLeft = Offset(x(220f), y(10f)),
                size = Size(85f * scale, 45f * scale),
                cornerRadius = CornerRadius(4f * scale)
            )
            drawRoundRect(
                color = MapBlock,
                topLeft = Offset(x(15f), y(85f)),
                size = Size(70f * scale, 60f * scale),
                cornerRadius = CornerRadius(4f * scale)
            )
            drawRoundRect(
                color = MapBlock,
                topLeft = Offset(x(235f), y(90f)),
                size = Size(75f * scale, 55f * scale),
                cornerRadius = CornerRadius(4f * scale)
            )

            // Street network, drawn over the blocks the way roads cut through them.
            drawLine(
                color = Color.White,
                start = Offset(x(0f), y(70f)),
                end = Offset(x(VIEW_BOX_WIDTH), y(70f)),
                strokeWidth = 12f * scale,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(x(160f), y(0f)),
                end = Offset(x(160f), y(VIEW_BOX_HEIGHT)),
                strokeWidth = 14f * scale,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(x(95f), y(0f)),
                end = Offset(x(95f), y(VIEW_BOX_HEIGHT)),
                strokeWidth = 8f * scale,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(x(225f), y(0f)),
                end = Offset(x(225f), y(VIEW_BOX_HEIGHT)),
                strokeWidth = 8f * scale,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(x(0f), y(135f)),
                end = Offset(x(VIEW_BOX_WIDTH), y(135f)),
                strokeWidth = 9f * scale,
                cap = StrokeCap.Round
            )

            // Hospital complex, the shape the geofence is centred on.
            drawRoundRect(
                color = MapBuilding,
                topLeft = Offset(x(125f), y(42f)),
                size = Size(70f * scale, 56f * scale),
                cornerRadius = CornerRadius(6f * scale)
            )
            drawRoundRect(
                color = MapBuilding,
                topLeft = Offset(x(145f), y(32f)),
                size = Size(30f * scale, 76f * scale),
                cornerRadius = CornerRadius(4f * scale)
            )

            // Geofence: translucent fill plus a dashed boundary.
            val fenceCentre = Offset(x(160f), y(70f))
            val fenceRadius = 52f * scale
            drawCircle(
                color = M3SecondaryContainer.copy(alpha = 0.32f),
                radius = fenceRadius,
                center = fenceCentre
            )
            drawCircle(
                color = M3Secondary,
                radius = fenceRadius,
                center = fenceCentre,
                style = Stroke(
                    width = 1.5f * scale,
                    pathEffect = PathEffect.dashPathEffect(
                        intervals = floatArrayOf(4f * scale, 3f * scale)
                    )
                )
            )

            // Delivery accuracy dot, sitting inside the fence the way the artboard shows it.
            val dotCentre = Offset(x(178f), y(78f))
            drawCircle(
                color = M3Primary.copy(alpha = 0.25f),
                radius = 8f * scale,
                center = dotCentre
            )
            drawCircle(
                color = M3Primary,
                radius = 4.5f * scale,
                center = dotCentre
            )
        }

        Icon(
            painter = painterResource(id = R.drawable.ic_location_on),
            contentDescription = null,
            tint = M3Error,
            modifier = Modifier
                .padding(bottom = 8.dp)
                .size(34.dp)
        )

        GeofenceBadge(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
        )
    }
}

@Composable
private fun GeofenceBadge(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(M3SurfaceContainerLowest.copy(alpha = 0.9f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(M3Secondary)
        )
        Text(
            text = "Geocerca activa",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
