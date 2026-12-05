package dev.kreativa.panon.overlay

import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.os.PowerManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Keadaan layar yang menentukan apakah Panon tampil:
 * menyala/mati (hemat baterai), landscape (kamera pindah ke samping; juga video/game layar penuh),
 * dan terkunci (opsi tampil di layar kunci).
 */
object Screen {
    private val _on = MutableStateFlow(true)
    val on: StateFlow<Boolean> = _on

    private val _landscape = MutableStateFlow(false)
    val landscape: StateFlow<Boolean> = _landscape

    private val _locked = MutableStateFlow(false)
    val locked: StateFlow<Boolean> = _locked

    private var keyguard: KeyguardManager? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_SCREEN_ON -> _on.value = true
                Intent.ACTION_SCREEN_OFF -> _on.value = false
            }
            _locked.value = keyguard?.isKeyguardLocked == true
        }
    }

    fun start(context: Context) {
        keyguard = context.getSystemService(KeyguardManager::class.java)
        _on.value = context.getSystemService(PowerManager::class.java)?.isInteractive ?: true
        _locked.value = keyguard?.isKeyguardLocked == true
        onConfiguration(context.resources.configuration)
        ContextCompat.registerReceiver(
            context, receiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
            },
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }

    fun stop(context: Context) {
        runCatching { context.unregisterReceiver(receiver) }
    }

    fun onConfiguration(c: Configuration) {
        _landscape.value = c.orientation == Configuration.ORIENTATION_LANDSCAPE
    }

}
