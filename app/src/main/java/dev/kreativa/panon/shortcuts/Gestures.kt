package dev.kreativa.panon.shortcuts

import android.content.Context
import dev.kreativa.panon.media.MediaHub
import dev.kreativa.panon.settings.Prefs

/**
 * Aksi yang bisa dipasang ke gestur pil (ketuk, ketuk dua kali, tahan).
 * Disimpan sebagai teks: id tetap, atau "app:<paket>" untuk membuka app tertentu.
 */
object Gestures {
    const val NONE = "none"
    const val PANEL = "panel"
    const val SHORTCUTS = "shortcuts"
    const val SCREENSHOT = "screenshot"
    const val LOCK = "lock"
    const val POWER = "power"
    const val TORCH = "torch"
    const val NOTIFICATIONS = "notifications"
    const val PLAY_PAUSE = "playpause"
    const val APP = "app:"

    /** Pilihan di Pengaturan, berurutan. "Buka app" ditangani terpisah (perlu memilih app). */
    val choices = listOf(
        PANEL to "Buka panel (musik / timer)",
        SHORTCUTS to "Panel shortcut",
        SCREENSHOT to "Screenshot",
        LOCK to "Matikan layar",
        POWER to "Menu daya",
        TORCH to "Senter",
        NOTIFICATIONS to "Buka notifikasi",
        PLAY_PAUSE to "Putar / jeda musik",
        NONE to "Tidak ada",
    )

    fun label(context: Context, id: String): String {
        if (id.startsWith(APP)) {
            val pkg = id.removePrefix(APP)
            val name = runCatching {
                val pm = context.packageManager
                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            }.getOrDefault(pkg)
            return "Buka $name"
        }
        return choices.firstOrNull { it.first == id }?.second ?: "Tidak ada"
    }

    /**
     * Jalankan aksi. Aksi yang membuka panel ditangani Panon sendiri lewat [openPanel] / [openShortcuts].
     * true kalau ada yang dijalankan (untuk getar).
     */
    fun run(id: String, openPanel: () -> Unit, openShortcuts: () -> Unit): Boolean {
        when {
            id == PANEL -> openPanel()
            id == SHORTCUTS -> openShortcuts()
            id == SCREENSHOT -> Shortcuts.run(Action.Screenshot)
            id == LOCK -> Shortcuts.run(Action.Lock)
            id == POWER -> Shortcuts.run(Action.Power)
            id == TORCH -> Shortcuts.run(Action.Flashlight)
            id == NOTIFICATIONS -> Shortcuts.run(Action.Notifications)
            id == PLAY_PAUSE -> if (MediaHub.track.value != null) MediaHub.toggle() else return false
            id.startsWith(APP) -> Shortcuts.run(Action.App(id.removePrefix(APP)))
            else -> return false
        }
        return true
    }

    val tap get() = Prefs.gestureTap
    val doubleTap get() = Prefs.gestureDouble
    val hold get() = Prefs.gestureHold
}
