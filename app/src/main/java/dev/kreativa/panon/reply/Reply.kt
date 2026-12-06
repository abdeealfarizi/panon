package dev.kreativa.panon.reply

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.app.NotificationCompat
import dev.kreativa.panon.pills.Pill
import kotlinx.coroutines.flow.MutableStateFlow

/** Satu pesan di percakapan. [mine] = pesan dari pengguna sendiri (balasan). [time] = waktu kirim (0 = tidak diketahui). */
data class Line(val sender: String?, val text: String, val mine: Boolean = false, val time: Long = 0L)

/**
 * Aksi balas milik notifikasi app pesan (WhatsApp, Telegram, SMS, dll).
 * Panon tidak mengirim pesan sendiri: teks diserahkan ke app pengirim lewat aksi balas di notifikasinya,
 * sama seperti membalas dari panel notifikasi.
 */
class Reply(val action: PendingIntent, val inputs: Array<RemoteInput>)

/** Kotak island dalam piksel layar (jendela Panon dan layar balas sama-sama mulai di 0,0 layar). */
data class Frame(val left: Float, val top: Float, val w: Float, val h: Float, val r: Float)

/**
 * Serah-terima island ke layar balas, supaya terlihat seperti satu benda:
 *  1. island membesar jadi panel balas (digambar Panon), layar balas dibuka di belakangnya tanpa animasi;
 *  2. setelah keduanya siap, layar balas menggambar panel yang sama persis di posisi yang sama, lalu Panon bersembunyi;
 *  3. saat ditutup, layar balas mengecilkan panel ke ukuran island semula, Panon muncul lagi, layar balas selesai.
 */
object Replies {
    /** Notifikasi yang sedang dibalas. */
    val active = MutableStateFlow<Pill.Notice?>(null)

    /** Layar balas sudah menggambar frame pertamanya (masih tak terlihat). */
    val ready = MutableStateFlow(false)

    /** Panon sudah selesai membesar: layar balas boleh menampilkan panelnya. */
    val handoff = MutableStateFlow(false)

    /** Panel di layar balas sudah terlihat: Panon bersembunyi. */
    val showing = MutableStateFlow(false)

    /** Posisi panel balas dan posisi island saat diam, dihitung oleh Panon. */
    val card = MutableStateFlow<Frame?>(null)
    val home = MutableStateFlow<Frame?>(null)

    private val sentAt = HashMap<String, Long>()

    /** Cari aksi balas di notifikasi. null kalau app tidak menyediakan balas cepat. */
    fun from(n: Notification): Reply? {
        val actions = (n.actions?.toList().orEmpty()) + wearActions(n)
        val reply = actions.firstOrNull { a ->
            a.actionIntent != null && a.remoteInputs?.any { it.allowFreeFormInput } == true &&
                (a.semanticAction == Notification.Action.SEMANTIC_ACTION_REPLY || a.semanticAction == Notification.Action.SEMANTIC_ACTION_NONE)
        } ?: return null
        return Reply(reply.actionIntent, reply.remoteInputs)
    }

    /** Beberapa app hanya menaruh aksi balas di WearableExtender (untuk jam tangan). */
    private fun wearActions(n: Notification): List<Notification.Action> =
        runCatching { Notification.WearableExtender(n).actions }.getOrNull().orEmpty()

    /** Sampai 6 pesan terakhir dari MessagingStyle; kalau tidak ada, isi teks notifikasi. */
    fun lines(n: Notification): List<Line> {
        val style = runCatching { NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(n) }.getOrNull()
        val me = style?.user
        val msgs = style?.messages.orEmpty().mapNotNull { m ->
            val t = m.text?.toString()?.trim().orEmpty()
            val p = m.person
            // Pesan tanpa pengirim, atau pengirimnya = pengguna, adalah balasan kita sendiri.
            val mine = p == null || (p.key != null && p.key == me?.key) ||
                (p.name != null && p.name.toString() == me?.name?.toString())
            if (t.isEmpty()) null else Line(if (mine) null else p?.name?.toString(), t, mine, m.timestamp)
        }
        if (msgs.isNotEmpty()) return msgs.takeLast(6)
        val x = n.extras
        val text = (x.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: x.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString()?.trim().orEmpty()
        return if (text.isEmpty()) emptyList() else listOf(Line(null, text))
    }

    /** Kirim teks ke app pengirim. true kalau app menerima. */
    fun send(context: Context, key: String, r: Reply, text: String): Boolean {
        val results = Bundle()
        r.inputs.forEach { results.putCharSequence(it.resultKey, text) }
        val fill = Intent().addFlags(Intent.FLAG_RECEIVER_FOREGROUND)
        RemoteInput.addResultsToIntent(r.inputs, fill, results)
        RemoteInput.setResultsSource(fill, RemoteInput.SOURCE_FREE_FORM_INPUT)
        return runCatching { r.action.send(context, 0, fill) }.isSuccess.also { ok ->
            if (ok) synchronized(sentAt) { sentAt[key] = System.currentTimeMillis() }
        }
    }

    /** App biasanya memperbarui notifikasinya setelah dibalas; jangan munculkan pill untuk itu. */
    fun justReplied(key: String): Boolean = synchronized(sentAt) {
        val t = sentAt[key] ?: return false
        if (System.currentTimeMillis() - t < 8_000) true else { sentAt.remove(key); false }
    }

    /** Mulai membalas: Panon sudah membesar ke panel balas; buka layar balas di belakangnya. */
    fun open(context: Context, n: Pill.Notice) {
        ready.value = false
        handoff.value = false
        showing.value = false
        active.value = n
        runCatching {
            context.startActivity(
                Intent(context, ReplyActivity::class.java).addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION,
                ),
            )
        }.onFailure { done() }
    }

    /**
     * Notifikasi percakapan yang sedang dibalas diperbarui (pesan baru masuk, atau balasan kita tercatat):
     * perbarui isi layar balas, jangan munculkan pill. true kalau ditangani di sini.
     */
    fun update(n: Pill.Notice): Boolean {
        val cur = active.value ?: return false
        if (cur.key != n.key) return false
        // Judul tetap nama percakapan: setelah dibalas, WhatsApp kadang menulis judul "Anda".
        active.value = n.copy(title = cur.title, reply = n.reply ?: cur.reply, avatar = cur.avatar ?: n.avatar)
        return true
    }

    /** Selesai: Panon kembali seperti biasa. */
    fun done() {
        active.value = null
        ready.value = false
        handoff.value = false
        showing.value = false
    }
}
