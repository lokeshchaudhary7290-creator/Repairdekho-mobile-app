package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.util.Log
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Observes device network availability via ConnectivityManager.NetworkCallback and triggers
 * automatic synchronization when internet connectivity returns or becomes available.
 */
class NetworkReconnectSyncObserver(
    context: Context,
    private val onReconnect: () -> Unit
) {
    private val appContext = context.applicationContext
    private val connectivityManager =
        appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val isRegistered = AtomicBoolean(false)
    private val hadNetworkLoss = AtomicBoolean(false)
    private val activeNetworks = mutableSetOf<Network>()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val shouldSync = synchronized(activeNetworks) {
                val wasEmpty = activeNetworks.isEmpty()
                activeNetworks.add(network)
                hadNetworkLoss.getAndSet(false) || wasEmpty
            }
            if (shouldSync) {
                onReconnect()
            }
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            if (hasInternet) {
                val recovered = synchronized(activeNetworks) {
                    activeNetworks.add(network)
                    hadNetworkLoss.getAndSet(false)
                }
                if (recovered) {
                    onReconnect()
                }
            }
        }

        override fun onLost(network: Network) {
            synchronized(activeNetworks) {
                activeNetworks.remove(network)
                if (activeNetworks.isEmpty()) {
                    hadNetworkLoss.set(true)
                }
            }
        }
    }

    fun start() {
        val manager = connectivityManager ?: return
        if (!isRegistered.compareAndSet(false, true)) return
        try {
            if (!isCurrentlyOnline(manager)) {
                hadNetworkLoss.set(true)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                manager.registerDefaultNetworkCallback(networkCallback)
            } else {
                val request = NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build()
                manager.registerNetworkCallback(request, networkCallback)
            }
        } catch (e: SecurityException) {
            Log.w(TAG, "Unable to register NetworkCallback without permission: ${e.message}")
            isRegistered.set(false)
        } catch (e: Exception) {
            Log.w(TAG, "Unable to register NetworkCallback: ${e.message}")
            isRegistered.set(false)
        }
    }

    fun stop() {
        val manager = connectivityManager ?: return
        if (!isRegistered.compareAndSet(true, false)) return
        runCatching {
            manager.unregisterNetworkCallback(networkCallback)
        }
        synchronized(activeNetworks) {
            activeNetworks.clear()
        }
    }

    private fun isCurrentlyOnline(manager: ConnectivityManager): Boolean {
        return runCatching {
            val active = manager.activeNetwork ?: return false
            val caps = manager.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(false)
    }

    companion object {
        private const val TAG = "NetworkReconnectSync"
    }
}
