package com.tawakkul.core.audio

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.core.content.getSystemService
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged

enum class Connection { Offline, MobileData, Unlimited }

interface NetworkMonitor {
    val connection: Flow<Connection>
}

internal class SystemNetworkMonitor @Inject constructor(@ApplicationContext private val context: Context) :
    NetworkMonitor {
    override val connection: Flow<Connection> = callbackFlow {
        val connectivity = checkNotNull(context.getSystemService<ConnectivityManager>())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                trySend(capabilities.toConnection())
            }

            override fun onLost(network: Network) {
                trySend(Connection.Offline)
            }
        }
        trySend(connectivity.getNetworkCapabilities(connectivity.activeNetwork).toConnection())
        connectivity.registerDefaultNetworkCallback(callback)
        awaitClose { connectivity.unregisterNetworkCallback(callback) }
    }.conflate().distinctUntilChanged()
}

private fun NetworkCapabilities?.toConnection() = when {
    this == null -> Connection.Offline

    hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) -> Connection.Unlimited

    hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) && !hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ->
        Connection.MobileData

    else -> Connection.Unlimited
}
