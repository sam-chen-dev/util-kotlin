package com.example.utlikotlin.manager

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class NetworkManager(context: Context) {
    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)

    val isConnected = defaultNetworkCapabilities().map { capabilities ->
        capabilities?.isConnectedToInternet() ?: false
    }.distinctUntilChanged()

    val isWifiConnected = defaultNetworkCapabilities().map { capabilities ->
        capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ?: false
    }.distinctUntilChanged()

    private fun defaultNetworkCapabilities(): Flow<NetworkCapabilities?> = callbackFlow {
        var currentActiveNetwork: Network? = connectivityManager.activeNetwork

        val networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                currentActiveNetwork = network

                trySend(capabilities)
            }

            override fun onLost(network: Network) {
                if (network == currentActiveNetwork) {
                    currentActiveNetwork = null

                    trySend(null)
                }
            }
        }

        val networkCapabilities = currentActiveNetwork?.let { currentActiveNetwork ->
            connectivityManager.getNetworkCapabilities(currentActiveNetwork)
        }

        trySend(networkCapabilities)

        connectivityManager.registerDefaultNetworkCallback(networkCallback)

        awaitClose { connectivityManager.unregisterNetworkCallback(networkCallback) }
    }

    private fun NetworkCapabilities.isConnectedToInternet(): Boolean {
        val hasInternetCapability = hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val isInternetValidated = hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

        return hasInternetCapability && isInternetValidated
    }
}