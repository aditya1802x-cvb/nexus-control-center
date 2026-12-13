package com.nexus.control.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Emits each matching broadcast (sticky ones immediately); unregisters when collection stops. */
fun Context.broadcasts(vararg actions: String): Flow<Intent> = callbackFlow {
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            trySend(intent)
        }
    }
    val filter = IntentFilter().apply { actions.forEach(::addAction) }
    // All actions used here are protected system broadcasts.
    val sticky = ContextCompat.registerReceiver(
        this@broadcasts, receiver, filter, ContextCompat.RECEIVER_EXPORTED,
    )
    if (sticky != null) trySend(sticky)
    awaitClose { unregisterReceiver(receiver) }
}
