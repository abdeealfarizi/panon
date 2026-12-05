package dev.kreativa.panon.shortcuts

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import androidx.core.graphics.drawable.toBitmap
import dev.kreativa.panon.settings.Prefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Aksi yang bisa dijalankan dari panel shortcut. */
sealed interface Action {
    data object Flashlight : Action
    data object Screenshot : Action
    data object Lock : Action
    data object Notifications : Action
    data class App(val pkg: String) : Action
}

data class FavoriteApp(val pkg: String, val label: String, val icon: Bitmap?)

/**
 * Menjalankan aksi shortcut. Screenshot, kunci layar, dan buka notifikasi memakai global action
 * dari layanan aksesibilitas Panon, jadi tidak butuh izin tambahan.
 */
object Shortcuts {
    private val main = Handler(Looper.getMainLooper())
    private var service: AccessibilityService? = null
    private var camera: CameraManager? = null
    private var torchId: String? = null

    private val _torchOn = MutableStateFlow(false)
    val torchOn: StateFlow<Boolean> = _torchOn

    private val _favorites = MutableStateFlow<List<FavoriteApp>>(emptyList())
    val favorites: StateFlow<List<FavoriteApp>> = _favorites

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchId) _torchOn.value = enabled
        }
    }

    fun attach(s: AccessibilityService) {
        service = s
        camera = s.getSystemService(CameraManager::class.java)
        torchId = runCatching {
            camera?.cameraIdList?.firstOrNull {
                camera?.getCameraCharacteristics(it)?.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()
        runCatching { camera?.registerTorchCallback(torchCallback, main) }
        reloadFavorites(s)
    }

    fun detach() {
        runCatching { camera?.unregisterTorchCallback(torchCallback) }
        service = null
    }

    val hasTorch: Boolean get() = torchId != null

    /** Dipanggil setelah daftar favorit berubah di Pengaturan. */
    fun reloadFavorites(context: Context) {
        val pm = context.packageManager
        _favorites.value = favoritePackages().mapNotNull { pkg ->
            runCatching {
                val info = pm.getApplicationInfo(pkg, 0)
                FavoriteApp(pkg, pm.getApplicationLabel(info).toString(), pm.getApplicationIcon(pkg).toBitmap(96, 96))
            }.getOrNull()
        }
    }

    fun favoritePackages(): List<String> =
        Prefs.favoriteApps.value.split(',').map { it.trim() }.filter { it.isNotEmpty() }

    fun run(action: Action) {
        val s = service ?: return
        when (action) {
            Action.Flashlight -> runCatching { torchId?.let { camera?.setTorchMode(it, !_torchOn.value) } }
            // Tunggu panel menutup dulu supaya tidak ikut terfoto.
            Action.Screenshot -> main.postDelayed({ s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT) }, 450)
            Action.Lock -> main.postDelayed({ s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN) }, 250)
            Action.Notifications -> s.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            is Action.App -> runCatching {
                s.packageManager.getLaunchIntentForPackage(action.pkg)?.let {
                    it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                    s.startActivity(it)
                }
            }
        }
    }

    /** Semua app yang bisa dibuka dari launcher, untuk pemilih favorit. */
    fun launchableApps(context: Context): List<Pair<String, String>> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .filter { it.first != context.packageName }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
    }
}
