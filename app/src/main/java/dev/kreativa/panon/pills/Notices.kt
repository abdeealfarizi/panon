package dev.kreativa.panon.pills

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.graphics.drawable.toBitmap
import dev.kreativa.panon.settings.Prefs

/**
 * Memilih notifikasi yang layak jadi pill: yang memang berbunyi/muncul (importance >= DEFAULT),
 * bukan notifikasi berjalan (musik, unduhan, layanan), bukan ringkasan grup, bukan pembaruan diam.
 * Isi notifikasi hanya ditampilkan di layar, tidak disimpan dan tidak dikirim ke mana pun.
 */
class Notices(private val context: Context) {
    private val icons = HashMap<String, Bitmap?>()
    private val labels = HashMap<String, String>()
    private val seen = HashMap<String, Long>()

    private val skipCategories = setOf(
        Notification.CATEGORY_TRANSPORT, Notification.CATEGORY_SERVICE, Notification.CATEGORY_PROGRESS,
        Notification.CATEGORY_SYSTEM, Notification.CATEGORY_STATUS,
    )

    fun onPosted(sbn: StatusBarNotification, ranking: NotificationListenerService.RankingMap?) {
        if (!Prefs.pillNotice.value) return
        val n = sbn.notification ?: return
        if (sbn.packageName == context.packageName) return
        if (sbn.isOngoing || n.flags and Notification.FLAG_FOREGROUND_SERVICE != 0) return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (n.category in skipCategories) return

        // Pembaruan notifikasi yang sama dengan "alert once" tidak memunculkan pill lagi.
        val again = seen.put(sbn.key, sbn.postTime) != null
        if (again && n.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0) return
        if (seen.size > 200) seen.clear()

        val r = NotificationListenerService.Ranking()
        if (ranking?.getRanking(sbn.key, r) == true) {
            if (r.importance < NotificationManager.IMPORTANCE_DEFAULT) return
            if (r.isSuspended) return
        }

        val x = n.extras
        val title = x.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (x.getCharSequence(Notification.EXTRA_TEXT) ?: x.getCharSequence(Notification.EXTRA_BIG_TEXT))
            ?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return

        val pkg = sbn.packageName
        val label = labels.getOrPut(pkg) {
            runCatching {
                context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(pkg, 0)).toString()
            }.getOrDefault(pkg)
        }
        val icon = icons.getOrPut(pkg) {
            runCatching { context.packageManager.getApplicationIcon(pkg).toBitmap(72, 72) }.getOrNull()
        }

        // Layar terkunci: jangan tampilkan isi pesan di atas lock screen.
        val locked = context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        PillHub.post(
            Pill.Notice(
                key = sbn.key,
                appLabel = label,
                icon = icon,
                title = if (locked) label else title.ifEmpty { label },
                text = if (locked) "Notifikasi baru" else text,
                intent = n.contentIntent,
            ),
        )
    }

    fun onRemoved(sbn: StatusBarNotification) = PillHub.removed(sbn.key)
}
