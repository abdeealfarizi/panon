package dev.kreativa.panon.pills

import android.app.PendingIntent
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import dev.kreativa.panon.reply.Line
import dev.kreativa.panon.reply.Reply
import dev.kreativa.panon.sessions.Phase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Pemberitahuan singkat di Panon, seperti Pills di ABRA desktop. */
sealed class Pill(val showMs: Long) {
    /** Notifikasi masuk. title/text sudah disensor kalau layar terkunci. */
    data class Notice(
        val key: String,
        val appLabel: String,
        val icon: Bitmap?,
        val title: String,
        val text: String,
        val intent: PendingIntent?,
        /** Foto pengirim (large icon notifikasi), kalau ada. */
        val avatar: Bitmap? = null,
        /** Warna khas app (dari ikonnya), untuk cahaya lembut di dalam pill. */
        val accent: Int? = null,
        val time: Long = System.currentTimeMillis(),
        /** Sampai 3 pesan terakhir, untuk tampilan terbuka. Kosong saat terkunci. */
        val lines: List<Line> = emptyList(),
        /** Aksi balas cepat dari app pesan. null saat terkunci atau app tidak mendukung. */
        val reply: Reply? = null,
    ) : Pill(6_000)

    data class Charging(val level: Int) : Pill(3_000)

    data class Device(val name: String) : Pill(3_000)

    /** Baterai turun ke 20% atau 10% dan tidak sedang mengisi daya. */
    data class Battery(val level: Int) : Pill(4_000)

    /** Mode dering berubah: AudioManager.RINGER_MODE_SILENT / VIBRATE / NORMAL. */
    data class Ringer(val mode: Int) : Pill(2_000)

    /** Timer habis, atau pergantian fokus/istirahat. */
    data class Done(val title: String, val text: String, val phase: Phase) : Pill(6_000)
}

object PillHub {
    private val _current = MutableStateFlow<Pill?>(null)
    val current: StateFlow<Pill?> = _current

    private val main = Handler(Looper.getMainLooper())
    private val clear = Runnable { _current.value = null }

    /** Pill baru menggantikan yang sedang tampil. Boleh dipanggil dari thread mana pun. */
    fun post(pill: Pill) = main.post {
        main.removeCallbacks(clear)
        _current.value = pill
        main.postDelayed(clear, pill.showMs)
    }

    /** Jari sedang menyentuh pill: jangan hilang di tengah gestur. */
    fun hold() = main.post { main.removeCallbacks(clear) }

    /** Gestur selesai tanpa aksi: pill tetap tampil sebentar lagi. */
    fun resume() = main.post {
        main.removeCallbacks(clear)
        if (_current.value != null) main.postDelayed(clear, 3_000)
    }

    fun dismiss() = main.post {
        main.removeCallbacks(clear)
        _current.value = null
    }

    /** Notifikasi yang dihapus pengirimnya ikut hilang dari Panon. */
    fun removed(key: String) = main.post {
        if ((_current.value as? Pill.Notice)?.key == key) {
            main.removeCallbacks(clear)
            _current.value = null
        }
    }
}
