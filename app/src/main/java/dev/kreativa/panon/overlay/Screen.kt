package dev.kreativa.panon.overlay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Layar menyala atau mati. Saat mati, semua detak dan animasi Panon berhenti supaya hemat baterai. */
object Screen {
    private val _on = MutableStateFlow(true)
    val on: StateFlow<Boolean> = _on

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_SCREEN_ON -> _on.value = true
                Intent.ACTION_SCREEN_OFF -> _on.value = false
            }
        }
    }

    fun start(context: Context) {
        _on.value = context.getSystemService(PowerManager::class.java)?.isInteractive ?: true
        ContextCompat.registerReceiver(
            context, receiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    fun stop(context: Context) {
        runCatching { context.unregisterReceiver(receiver) }
    }
}
