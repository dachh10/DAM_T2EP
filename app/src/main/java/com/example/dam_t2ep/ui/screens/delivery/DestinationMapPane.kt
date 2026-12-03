package com.example.dam_t2ep.ui.screens.delivery

import android.content.pm.PackageManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dam_t2ep.R
import com.example.dam_t2ep.domain.model.Destination
import com.example.dam_t2ep.ui.theme.M3OnSurfaceVariant
import com.example.dam_t2ep.ui.theme.M3OutlineVariant
import com.example.dam_t2ep.ui.theme.M3PrimaryContainer
import com.example.dam_t2ep.ui.theme.M3SurfaceContainerLow
import com.example.dam_t2ep.util.GeoFix
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

/**
 * Zoom of the geofence view.
 *
 * Chosen so a single screen shows both the perimeter and the operator: at this
 * latitude one pixel is under a metre, so a 100 m radius reads as a circle of
 * roughly 250 px with room left over for a marker sitting a couple of hundred
 * metres away. It is a fixed frame and not a fitted one on purpose — the view is a
 * proof of presence, and a frame that keeps rescaling would make the perimeter's
 * size impossible to compare between two attempts.
 */
private const val GEOFENCE_ZOOM = 17.5f

/**
 * The map pane of step 4: a real map when there is a connection, and an honest
 * "no map" panel when there is not.
 *
 * The two are deliberately different components. Online the pane is a live
 * [GoogleMap] with the destination pinned and the allowed radius drawn as a real
 * circle, so the operator can see the fence they have to be inside. Offline there
 * is no cartography to show, and drawing a fake one would be worse than saying so:
 * the panel states that the map is unavailable while the fix itself keeps working,
 * because the geofence is measured on the device and never needed the tiles.
 */
@Composable
fun DestinationMapPane(
    destination: Destination,
    fix: GeoFix?,
    isOnline: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 320.dp
) {
    val context = LocalContext.current
    // Sin clave (por ejemplo en un clone del repo) no se intenta cargar un mapa
    // que sólo mostraría un error de autenticación. La geovalidación no depende
    // de él: sigue midiéndose en el dispositivo.
    val hasMapsKey = remember {
        runCatching {
            context.packageManager
                .getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
                .metaData?.getString("com.google.android.geo.API_KEY")
        }.getOrNull().let { !it.isNullOrBlank() }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(12.dp))
    ) {
        if (isOnline && hasMapsKey) {
            LiveDestinationMap(
                destination = destination,
                fix = fix,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            OfflineMapPlaceholder(modifier = Modifier.fillMaxSize())
        }
    }
}

/**
 * Live map with the destination marker and the geofence circle.
 *
 * There is no "you are here" blue dot from the platform: the operator's position is
 * a marker of our own, so the same pane renders identically whether or not the
 * system location layer is allowed. The circle is the real `allowedRadius` of the
 * destination, so it is the actual rule the delivery is judged against.
 *
 * Note on the circle's edge: it is drawn solid. The SDK's circle has no dash
 * pattern, so the artboard's dashed perimeter cannot be reproduced here.
 */
@Composable
private fun LiveDestinationMap(
    destination: Destination,
    fix: GeoFix?,
    modifier: Modifier = Modifier
) {
    val destinationPosition = remember(destination.latitude, destination.longitude) {
        LatLng(destination.latitude, destination.longitude)
    }
    val destinationMarker = remember(destinationPosition) {
        MarkerState(position = destinationPosition)
    }
    val operatorPosition = fix?.let { LatLng(it.latitude, it.longitude) }
    val operatorMarker = remember(operatorPosition) {
        operatorPosition?.let { MarkerState(position = it) }
    }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(destinationPosition, GEOFENCE_ZOOM)
    }

    GoogleMap(
        modifier = modifier,
        cameraPositionState = cameraPositionState,
        contentDescription = "Mapa del punto de entrega ${destination.name}"
    ) {
        Circle(
            center = destinationPosition,
            radius = destination.allowedRadius.toDouble(),
            fillColor = M3PrimaryContainer.copy(alpha = 0.14f),
            strokeColor = M3PrimaryContainer,
            strokeWidth = 4f
        )
        Marker(
            state = destinationMarker,
            title = destination.name,
            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
        )
        operatorMarker?.let { marker ->
            Marker(
                state = marker,
                title = "Tu ubicación",
                icon = BitmapDescriptorFactory.defaultMarker(
                    BitmapDescriptorFactory.HUE_AZURE
                )
            )
        }
    }
}

/**
 * What stands in for the map when there is no connection.
 *
 * The dashed grid behind the text is the artboard's own device-free texture: it
 * reads as "this is where the map would be" without pretending to be geography.
 */
@Composable
private fun OfflineMapPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(M3SurfaceContainerLow),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 24.dp.toPx()
            val stroke = 0.75.dp.toPx()
            val dash = PathEffect.dashPathEffect(floatArrayOf(2f, 2f), 0f)
            var x = 0f
            while (x <= size.width) {
                drawLine(
                    color = M3OutlineVariant,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = stroke,
                    pathEffect = dash,
                    alpha = 0.4f
                )
                x += step
            }
            var y = 0f
            while (y <= size.height) {
                drawLine(
                    color = M3OutlineVariant,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = stroke,
                    pathEffect = dash,
                    alpha = 0.4f
                )
                y += step
            }
        }

        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_cloud_off),
                contentDescription = null,
                tint = M3PrimaryContainer,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = "Mapa no disponible sin conexión",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Los mosaicos cartográficos requieren internet. " +
                    "La geocerca satelital permanece operativa.",
                style = MaterialTheme.typography.bodyMedium,
                color = M3OnSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
