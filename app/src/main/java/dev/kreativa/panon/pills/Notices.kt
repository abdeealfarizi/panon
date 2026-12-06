package dev.kreativa.panon.pills

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.graphics.drawable.toBitmap
import dev.kreativa.panon.reply.Replies
import dev.kreativa.panon.settings.Prefs

/**
 * Memilih notifikasi yang layak jadi pill: yang memang berbunyi/muncul (importance >= DEFAULT),
 * bukan notifikasi berjalan (musik, unduhan, layanan), bukan ringkasan grup, bukan pembaruan diam.
 * Isi notifikasi hanya ditampilkan di layar, tidak disimpan dan tidak dikirim ke mana pun.
 */
class Notices(private val context: Context) {
    private val icons = HashMap<String, Bitmap?>()
    private val labels = HashMap<String, String>()
    private val accents = HashMap<String, Int?>()
    private val seen = HashMap<String, Long>()

    private val skipCategories = setOf(
        Notification.CATEGORY_TRANSPORT, Notification.CATEGORY_SERVICE, Notification.CATEGORY_PROGRESS,
        Notification.CATEGORY_SYSTEM, Notification.CATEGORY_STATUS,
    )

    fun onPosted(sbn: StatusBarNotification, ranking: NotificationListenerService.RankingMap?) {
        val n = sbn.notification ?: return
        // Panggilan masuk/berlangsung punya tampilannya sendiri.
        if (Calls.isCall(n)) {
            if (Prefs.pillCall.value) Calls.onPosted(context, sbn, labelOf(sbn.packageName))
            return
        }
        if (!Prefs.pillNotice.value) return
        if (sbn.packageName == context.packageName) return
        if (sbn.isOngoing || n.flags and Notification.FLAG_FOREGROUND_SERVICE != 0) return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (n.category in skipCategories) return
        // Percakapan yang sedang dibalas: isi layar balas ikut diperbarui (pesan baru langsung terbaca).
        if (Replies.active.value?.key == sbn.key) {
            notice(sbn, n)?.let { Replies.update(it) }
            return
        }
        // Pembaruan notifikasi karena baru saja dibalas dari Panon.
        if (Replies.justReplied(sbn.key)) return

        // Pembaruan notifikasi yang sama dengan "alert once" tidak memunculkan pill lagi.
        val again = seen.put(sbn.key, sbn.postTime) != null
        if (again && n.flags and Notification.FLAG_ONLY_ALERT_ONCE != 0) return
        if (seen.size > 200) seen.clear()

        val r = NotificationListenerService.Ranking()
        if (ranking?.getRanking(sbn.key, r) == true) {
            if (r.importance < NotificationManager.IMPORTANCE_DEFAULT) return
            if (r.isSuspended) return
        }

        notice(sbn, n)?.let { PillHub.post(it) }
    }

    private fun notice(sbn: StatusBarNotification, n: Notification): Pill.Notice? {
        val x = n.extras
        val title = x.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (x.getCharSequence(Notification.EXTRA_TEXT) ?: x.getCharSequence(Notification.EXTRA_BIG_TEXT))
            ?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return null

        val pkg = sbn.packageName
        val label = labels.getOrPut(pkg) {
            runCatching {
                context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(pkg, 0)).toString()
            }.getOrDefault(pkg)
        }
        val icon = icons.getOrPut(pkg) {
            runCatching { context.packageManager.getApplicationIcon(pkg).toBitmap(72, 72) }.getOrNull()
        }

        val accent = accents.getOrPut(pkg) {
            icon?.let { bmp ->
                runCatching {
                    val p = androidx.palette.graphics.Palette.from(bmp).maximumColorCount(12).generate()
                    (p.vibrantSwatch ?: p.dominantSwatch)?.rgb
                }.getOrNull()
            }
        }

        // Layar terkunci: jangan tampilkan isi pesan di atas lock screen.
        val locked = context.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked == true
        val reply = if (locked || !Prefs.quickReply.value) null else Replies.from(n)
        val avatar = if (locked) null else runCatching {
            n.getLargeIcon()?.loadDrawable(context)?.toBitmap(96, 96)
        }.getOrNull()
        return Pill.Notice(
                key = sbn.key,
                appLabel = label,
                icon = icon,
                title = if (locked) label else title.ifEmpty { label },
                text = if (locked) "Notifikasi baru" else text,
                intent = n.contentIntent,
                avatar = avatar,
                accent = accent,
                time = sbn.postTime,
                lines = if (locked) emptyList() else Replies.lines(n),
                reply = reply,
            )
    }

    fun onRemoved(sbn: StatusBarNotification) {
        PillHub.removed(sbn.key)
        Calls.onRemoved(sbn.key)
    }

    private fun labelOf(pkg: String) = labels.getOrPut(pkg) {
        runCatching {
            context.packageManager.getApplicationLabel(context.packageManager.getApplicationInfo(pkg, 0)).toString()
        }.getOrDefault(pkg)
    }
}
