package com.example.dam_t2ep.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Live network availability, used to drive the "Modo sin conexión" chrome.
 *
 * CryoCustody is offline-first: custody evidence is persisted to Room first, so the
 * operator has to be told when the device is working in local-only mode and their
 * evidence is queued. This uses framework APIs only, no new dependency.
 *
 * Requires `ACCESS_NETWORK_STATE` in the manifest (a normal permission, granted at
 * install time without a runtime prompt).
 */
@Composable
fun rememberIsOnline(): Boolean {
    val context = LocalContext.current
    val isOnline = remember { mutableStateOf(readIsOnline(context)) }

    DisposableEffect(context) {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE)
            as? ConnectivityManager

        if (manager == null) {
            isOnline.value = false
            onDispose { }
        } else {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    isOnline.value = readIsOnline(manager)
                }

                override fun onLost(network: Network) {
                    isOnline.value = readIsOnline(manager)
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    capabilities: NetworkCapabilities
                ) {
                    isOnline.value = capabilities
                        .hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                }
            }

            manager.registerDefaultNetworkCallback(callback)
            isOnline.value = readIsOnline(manager)

            onDispose { manager.unregisterNetworkCallback(callback) }
        }
    }

    return isOnline.value
}

private fun readIsOnline(context: Context): Boolean {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE)
        as? ConnectivityManager
        ?: return false
    return readIsOnline(manager)
}

private fun readIsOnline(manager: ConnectivityManager): Boolean {
    val network = manager.activeNetwork ?: return false
    val capabilities = manager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}
