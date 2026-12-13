package com.nexus.control.system

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.provider.Settings
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

enum class RadioState { ON, OFF, UNAVAILABLE }

data class NetworkState(
    val wifi: RadioState = RadioState.UNAVAILABLE,
    val wifiConnected: Boolean = false,
    val cellularActive: Boolean = false,
    val bluetooth: RadioState = RadioState.UNAVAILABLE,
    val airplaneMode: Boolean = false,
)

/** Read-only connectivity state. Radios are never toggled by this app. */
class NetworkManager(private val context: Context) {
    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private val wifi = context.getSystemService(WifiManager::class.java)
    private val bluetooth = context.getSystemService(BluetoothManager::class.java)

    fun observe(): Flow<NetworkState> = combine(
        activeNetwork(),
        context.broadcasts(WifiManager.WIFI_STATE_CHANGED_ACTION, Intent.ACTION_AIRPLANE_MODE_CHANGED)
            .map { }
            .onStart { emit(Unit) },
        bluetoothChanges().onStart { emit(Unit) },
    ) { caps, _, _ ->
        NetworkState(
            wifi = wifiState(),
            wifiConnected = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
            cellularActive = caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true,
            bluetooth = bluetoothState(),
            airplaneMode = Settings.Global.getInt(
                context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0,
            ) == 1,
        )
    }

    private fun wifiState(): RadioState = when {
        wifi == null -> RadioState.UNAVAILABLE
        wifi.isWifiEnabled -> RadioState.ON
        else -> RadioState.OFF
    }

    private fun bluetoothState(): RadioState {
        val adapter = bluetooth?.adapter ?: return RadioState.UNAVAILABLE
        return try {
            if (adapter.isEnabled) RadioState.ON else RadioState.OFF
        } catch (e: SecurityException) {
            RadioState.UNAVAILABLE
        }
    }

    /** Live updates need BLUETOOTH_CONNECT on Android 12+; otherwise state refreshes on resume. */
    private fun bluetoothChanges(): Flow<Unit> {
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED
        return if (allowed) {
            context.broadcasts(BluetoothAdapter.ACTION_STATE_CHANGED).map { }
        } else {
            emptyFlow()
        }
    }

    private fun activeNetwork(): Flow<NetworkCapabilities?> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                trySend(caps)
            }

            override fun onLost(network: Network) {
                trySend(null)
            }
        }
        trySend(connectivity.getNetworkCapabilities(connectivity.activeNetwork))
        connectivity.registerDefaultNetworkCallback(callback)
        awaitClose { connectivity.unregisterNetworkCallback(callback) }
    }.conflate()
}
