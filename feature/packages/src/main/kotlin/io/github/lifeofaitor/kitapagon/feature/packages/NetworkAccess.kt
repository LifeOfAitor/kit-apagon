package io.github.lifeofaitor.kitapagon.feature.packages

import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import androidx.annotation.RequiresApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf

/**
 * Whether the phone blocks the network for this app, as crDroid or LineageOS can do app by app, so
 * the screens say so instead of asking to check a connection that works. Android tells it from
 * Android 10; before, the screens keep their usual messages.
 */
class NetworkAccess(
    private val connectivityManager: ConnectivityManager,
) {
    val isBlocked: Flow<Boolean> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) blockedStatus() else flowOf(false)

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun blockedStatus(): Flow<Boolean> =
        callbackFlow {
            val callback =
                object : ConnectivityManager.NetworkCallback() {
                    override fun onBlockedStatusChanged(
                        network: Network,
                        blocked: Boolean,
                    ) {
                        trySend(blocked)
                    }

                    // Without a network nothing is blocked: the usual messages about the connection apply.
                    override fun onLost(network: Network) {
                        trySend(false)
                    }
                }
            connectivityManager.registerDefaultNetworkCallback(callback)
            awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
        }.distinctUntilChanged()
}
