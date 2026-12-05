package dev.kreativa.panon.sessions

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Vibrator
import android.os.Looper
import android.os.VibrationEffect
import android.os.VibratorManager
import dev.kreativa.panon.overlay.Screen
import dev.kreativa.panon.pills.Pill
import dev.kreativa.panon.pills.PillHub
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class Phase { Timer, Focus, Break }

/**
 * Timer atau sesi fokus yang sedang berjalan. Waktu berakhir disimpan sebagai jam dinding,
 * jadi tetap benar meski layar mati atau proses Panon dimulai ulang.
 */
data class Session(
    val phase: Phase,
    val totalMs: Long,
    val endAt: Long,
    /** Sisa waktu saat dijeda; null = sedang berjalan. */
    val pausedLeft: Long? = null,
    val round: Int = 1,
    val rounds: Int = 1,
    val focusMs: Long = 0,
    val breakMs: Long = 0,
) {
    val paused: Boolean get() = pausedLeft != null
    fun left(now: Long = System.currentTimeMillis()): Long = pausedLeft ?: (endAt - now).coerceAtLeast(0)
    fun progress(now: Long = System.currentTimeMillis()): Float =
        if (totalMs <= 0) 0f else (1f - left(now).toFloat() / totalMs).coerceIn(0f, 1f)
}

object Sessions {
    private const val MIN = 60_000L

    private val _current = MutableStateFlow<Session?>(null)
    val current: StateFlow<Session?> = _current

    private val main = Handler(Looper.getMainLooper())
    private lateinit var app: Context
    private lateinit var sp: SharedPreferences
    private var started = false

    private val tick = object : Runnable {
        override fun run() {
            check()
            // Layar mati: cukup periksa tiap detik (alarm tetap tepat waktu, CPU lebih jarang bangun).
            main.postDelayed(this, if (Screen.on.value) 500 else 1000)
        }
    }

    /** Dipanggil oleh layanan Panon. Memulihkan sesi yang tersimpan dan mulai memeriksa waktu habis. */
    fun start(context: Context) {
        if (started) return
        started = true
        app = context.applicationContext
        sp = app.getSharedPreferences("panon_session", Context.MODE_PRIVATE)
        _current.value = load()
        main.post(tick)
    }

    fun stop() = set(null)

    fun startTimer(minutes: Int) {
        val ms = minutes * MIN
        set(Session(Phase.Timer, ms, System.currentTimeMillis() + ms))
    }

    fun startFocus(focusMin: Int = 25, breakMin: Int = 5, rounds: Int = 4) {
        val f = focusMin * MIN
        set(Session(Phase.Focus, f, System.currentTimeMillis() + f, round = 1, rounds = rounds, focusMs = f, breakMs = breakMin * MIN))
    }

    fun togglePause() {
        val s = _current.value ?: return
        val now = System.currentTimeMillis()
        set(
            if (s.paused) s.copy(endAt = now + (s.pausedLeft ?: 0), pausedLeft = null)
            else s.copy(pausedLeft = s.left(now)),
        )
    }

    fun addMinute() {
        val s = _current.value ?: return
        set(
            if (s.paused) s.copy(pausedLeft = (s.pausedLeft ?: 0) + MIN, totalMs = s.totalMs + MIN)
            else s.copy(endAt = s.endAt + MIN, totalMs = s.totalMs + MIN),
        )
    }

    /** Fokus: langsung ke bagian berikutnya. Timer: selesai sekarang. */
    fun skip() {
        val s = _current.value ?: return
        finish(s, alert = false)
    }

    private fun check() {
        val s = _current.value ?: return
        if (!s.paused && s.left() <= 0) finish(s, alert = true)
    }

    private fun finish(s: Session, alert: Boolean) {
        val now = System.currentTimeMillis()
        val next: Session?
        val title: String
        val text: String
        when (s.phase) {
            Phase.Timer -> {
                next = null
                title = "Waktu habis"
                text = "Timer ${s.totalMs / MIN} menit selesai"
            }
            Phase.Focus -> if (s.round >= s.rounds) {
                next = null
                title = "Sesi fokus selesai"
                text = "${s.rounds} putaran, kerja bagus"
            } else {
                next = s.copy(phase = Phase.Break, totalMs = s.breakMs, endAt = now + s.breakMs, pausedLeft = null)
                title = "Waktunya istirahat"
                text = "${s.breakMs / MIN} menit"
            }
            Phase.Break -> {
                next = s.copy(
                    phase = Phase.Focus, totalMs = s.focusMs, endAt = now + s.focusMs, pausedLeft = null, round = s.round + 1,
                )
                title = "Lanjut fokus"
                text = "Putaran ${s.round + 1} dari ${s.rounds}"
            }
        }
        set(next)
        PillHub.post(Pill.Done(title, text, s.phase))
        if (alert) alert()
    }

    @Suppress("DEPRECATION")
    private fun alert() = runCatching {
        val vibrator = if (Build.VERSION.SDK_INT >= 31) {
            app.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            app.getSystemService(Vibrator::class.java)
        }
        vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 180, 120, 180), -1))
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        RingtoneManager.getRingtone(app, uri)?.apply {
            audioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).build()
            play()
        }
    }

    private fun set(s: Session?) {
        _current.value = s
        if (::sp.isInitialized) save(s)
    }

    private fun save(s: Session?) {
        val e = sp.edit().clear()
        if (s != null) {
            e.putString("phase", s.phase.name).putLong("total", s.totalMs).putLong("end", s.endAt)
                .putLong("paused", s.pausedLeft ?: -1).putInt("round", s.round).putInt("rounds", s.rounds)
                .putLong("focus", s.focusMs).putLong("break", s.breakMs)
        }
        e.apply()
    }

    private fun load(): Session? {
        val phase = sp.getString("phase", null)?.let { p -> Phase.entries.firstOrNull { it.name == p } } ?: return null
        return Session(
            phase = phase,
            totalMs = sp.getLong("total", 0),
            endAt = sp.getLong("end", 0),
            pausedLeft = sp.getLong("paused", -1).takeIf { it >= 0 },
            round = sp.getInt("round", 1),
            rounds = sp.getInt("rounds", 1),
            focusMs = sp.getLong("focus", 0),
            breakMs = sp.getLong("break", 0),
        )
    }
}
