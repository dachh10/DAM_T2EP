package com.example.dam_t2ep.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Coordenada geográfica simple. */
data class GeoPoint(val latitude: Double, val longitude: Double)

/**
 * Una lectura real del dispositivo.
 *
 * [accuracyMeters] es el radio de confianza que reporta el sistema operativo
 * (`Location.getAccuracy()`), el único dato de precisión que Android entrega de
 * verdad. Es nullable porque no toda lectura lo trae. Los "±3 m" y los "9
 * satélites" de los artboards son relleno de maqueta: Android no expone el número
 * de satélites usados en el fix, así que no se puede mostrar un dato real ahí.
 */
data class GeoFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?
)

/** Acceso a la ubicación actual del dispositivo mediante FusedLocationProvider. */
object LocationProvider {

    /**
     * Margen máximo para conseguir una lectura antes de darla por perdida. Es
     * holgado a propósito: bajo techo el primer fix puede tardar, y a cielo abierto
     * responde en segundos.
     */
    private const val FIX_TIMEOUT_MS = 20_000L

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        )
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        )
        return fine == PackageManager.PERMISSION_GRANTED ||
            coarse == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Whether the device's own location switch is on, independently of the app's
     * permission.
     *
     * A granted permission is useless while the switch is off, and the two states
     * need different escapes on screen — which is why they are asked separately
     * instead of collapsing every failure into a single "no fix".
     */
    fun isDeviceLocationEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return LocationManagerCompat.isLocationEnabled(manager)
    }

    /**
     * Pide una lectura fresca en alta precisión.
     *
     * Se usa `getCurrentLocation` y **no** `lastLocation`. `lastLocation` devuelve la
     * última posición cacheada del sistema y suele venir `null` cuando ningún
     * proceso pidió ubicación hace poco — que es exactamente el caso al abrir el
     * paso 4. Este método fuerza una lectura nueva y espera a que el sistema la
     * entregue, que es lo que hace que la pantalla sea real y no simulada.
     *
     * Devuelve `null` si falta el permiso, si la ubicación del sistema está apagada,
     * o si no hubo lectura dentro de [FIX_TIMEOUT_MS]. Nunca inventa una posición.
     */
    @SuppressLint("MissingPermission")
    suspend fun getCurrentFix(context: Context): GeoFix? {
        if (!hasLocationPermission(context)) return null
        val client = LocationServices.getFusedLocationProviderClient(context)
        return withTimeoutOrNull(FIX_TIMEOUT_MS) {
            suspendCancellableCoroutine<GeoFix?> { continuation ->
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener { location ->
                        if (!continuation.isActive) return@addOnSuccessListener
                        continuation.resume(
                            location?.let {
                                GeoFix(
                                    latitude = it.latitude,
                                    longitude = it.longitude,
                                    accuracyMeters = it.accuracy
                                )
                            }
                        )
                    }
                    .addOnFailureListener {
                        if (continuation.isActive) continuation.resume(null)
                    }
            }
        }
    }

    /**
     * Lectura de conveniencia para el formulario heredado, que solo necesita las
     * coordenadas. Se queda sobre `lastLocation` a propósito: así el comportamiento
     * de esa pantalla no cambia mientras siga existiendo.
     */
    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(context: Context): GeoPoint? {
        if (!hasLocationPermission(context)) return null
        val client = LocationServices.getFusedLocationProviderClient(context)
        return suspendCancellableCoroutine<GeoPoint?> { continuation ->
            client.lastLocation
                .addOnSuccessListener { location ->
                    if (!continuation.isActive) return@addOnSuccessListener
                    if (location != null) {
                        continuation.resume(
                            GeoPoint(location.latitude, location.longitude)
                        )
                    } else {
                        continuation.resume(null)
                    }
                }
                .addOnFailureListener {
                    if (continuation.isActive) continuation.resume(null)
                }
        }
    }
}
