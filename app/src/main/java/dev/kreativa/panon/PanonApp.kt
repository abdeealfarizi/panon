package dev.kreativa.panon

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.kreativa.panon.settings.Prefs
import dev.kreativa.panon.settings.SelfHeal

class PanonApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        // Setiap kali proses Panon hidup lagi (listener notifikasi, buka app, boot), nyalakan overlay kalau tercabut.
        SelfHeal.ensureOverlay(this)
    }
}

/** Setelah HP dinyalakan atau Panon diperbarui. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        SelfHeal.ensureOverlay(context)
    }
}
