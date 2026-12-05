package dev.kreativa.panon.settings

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import dev.kreativa.panon.overlay.PanonService

/**
 * Beberapa ROM (termasuk XOS) mencabut layanan aksesibilitas saat app di-force-stop atau dibersihkan
 * dari RAM. Kalau Panon punya izin WRITE_SECURE_SETTINGS (diberikan lewat ADB), Panon menyalakan
 * layanannya sendiri lagi. Hanya menambahkan Panon; layanan aksesibilitas lain tidak disentuh.
 */
object SelfHeal {
    fun ensureOverlay(context: Context): Boolean {
        Prefs.init(context)
        // Kalau pengguna mematikan pemulihan, mematikan Panon di Aksesibilitas tetap dihormati.
        if (!Prefs.autoRestore.value || !SystemBanner.canChange(context)) return false
        val me = ComponentName(context, PanonService::class.java).flattenToString()
        val cr = context.contentResolver
        val current = Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        val list = current.split(':').filter { it.isNotBlank() }
        val already = list.any { ComponentName.unflattenFromString(it)?.flattenToString() == me }
        return runCatching {
            if (!already) {
                Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, (list + me).joinToString(":"))
            }
            Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            true
        }.getOrDefault(false)
    }
}
