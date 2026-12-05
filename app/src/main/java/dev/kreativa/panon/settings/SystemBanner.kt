package dev.kreativa.panon.settings

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings

/**
 * Banner notifikasi bawaan sistem (heads-up). Kalau Panon sudah menampilkan pill notifikasi,
 * banner sistem membuat notifikasi muncul dua kali.
 *
 * Mengubahnya butuh izin WRITE_SECURE_SETTINGS, yang hanya bisa diberikan lewat ADB:
 *   adb shell pm grant dev.kreativa.panon android.permission.WRITE_SECURE_SETTINGS
 * Notifikasi tetap masuk ke panel notifikasi seperti biasa; hanya banner melayangnya yang hilang.
 */
object SystemBanner {
    private const val KEY = "heads_up_notifications_enabled"
    const val GRANT_COMMAND = "adb shell pm grant dev.kreativa.panon android.permission.WRITE_SECURE_SETTINGS"

    fun canChange(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    fun isHidden(context: Context): Boolean =
        Settings.Global.getInt(context.contentResolver, KEY, 1) == 0

    /** true kalau berhasil. */
    fun setHidden(context: Context, hidden: Boolean): Boolean =
        canChange(context) && runCatching {
            Settings.Global.putInt(context.contentResolver, KEY, if (hidden) 0 else 1)
        }.getOrDefault(false)
}
