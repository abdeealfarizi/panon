package dev.kreativa.panon

import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.kreativa.panon.lyrics.Line as LrcLine
import dev.kreativa.panon.lyrics.LyricsHub
import dev.kreativa.panon.lyrics.Lyrics
import dev.kreativa.panon.media.MediaHub
import dev.kreativa.panon.media.Track
import dev.kreativa.panon.pills.Call
import dev.kreativa.panon.pills.Calls
import dev.kreativa.panon.pills.Pill
import dev.kreativa.panon.pills.PillHub
import dev.kreativa.panon.reply.Line
import dev.kreativa.panon.reply.Reply
import dev.kreativa.panon.sessions.Sessions
import dev.kreativa.panon.settings.Prefs
import dev.kreativa.panon.shortcuts.FavoriteApp
import dev.kreativa.panon.shortcuts.Shortcuts
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * HANYA BUILD DEBUG. Layar demo untuk screenshot README: wallpaper buatan, status bar disembunyikan,
 * dan semua isi (lagu, lirik, chat, panggilan, app favorit) adalah data dummy, bukan data dari HP.
 *
 *   adb shell am start -n dev.kreativa.panon/.DemoActivity --es scene music
 *
 * Adegan: idle, music, lyrics, notice, call, ongoing, timer, charging, shortcuts, clear.
 */
class DemoActivity : ComponentActivity() {
    private val dummy by lazy {
        PendingIntent.getActivity(this, 0, Intent(this, DemoActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
    }
    private var savedSeek: String? = null
    private var savedBg: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        setContent { Wallpaper() }
        scene(intent.getStringExtra("scene") ?: "idle")
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        scene(intent.getStringExtra("scene") ?: "idle")
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> flow(owner: Any, name: String): MutableStateFlow<T> =
        owner.javaClass.getDeclaredField(name).apply { isAccessible = true }.get(owner) as MutableStateFlow<T>

    private val track get() = flow<Track?>(MediaHub, "_track")
    private val lyrics get() = flow<Lyrics?>(LyricsHub, "_lyrics")
    private val call get() = flow<Call?>(Calls, "_current")
    private val favorites get() = flow<List<FavoriteApp>>(Shortcuts, "_favorites")

    private fun scene(name: String) {
        // Gaya panel musik untuk demo: seek bar gelombang, latar warna album (dikembalikan saat "clear").
        if (savedSeek == null) {
            savedSeek = Prefs.seekStyle.value
            savedBg = Prefs.musicBg.value
        }
        Prefs.seekStyle.set("wavy")
        Prefs.musicBg.set("gradient")
        call.value = null
        demoLyrics = null
        Sessions.stop()
        PillHub.dismiss()
        when (name) {
            "idle" -> track.value = null
            "music" -> playSong(withLyrics = false)
            "lyrics" -> playSong(withLyrics = true)
            "notice" -> {
                playSong(withLyrics = false)
                PillHub.post(notice())
            }
            "call" -> {
                track.value = null
                call.value = Call(
                    key = "demo:call", name = "Bima", appLabel = "Telepon", avatar = avatar("B", 0xFF30D158.toInt(), 0xFF0A84FF.toInt()),
                    incoming = true, answer = dummy, decline = dummy, hangUp = null, open = dummy, since = 0L,
                )
            }
            "ongoing" -> {
                track.value = null
                call.value = Call(
                    key = "demo:call", name = "Bima", appLabel = "Telepon", avatar = avatar("B", 0xFF30D158.toInt(), 0xFF0A84FF.toInt()),
                    incoming = false, answer = null, decline = null, hangUp = dummy, open = dummy,
                    since = System.currentTimeMillis() - 83_000,
                )
            }
            "timer" -> {
                track.value = null
                Sessions.startTimer(25)
            }
            "charging" -> {
                track.value = null
                PillHub.post(Pill.Charging(82))
            }
            "shortcuts" -> {
                track.value = null
                favorites.value = listOf(
                    FavoriteApp("demo.kamera", "Kamera", appIcon("K", 0xFF636366.toInt(), 0xFF3A3A3C.toInt())),
                    FavoriteApp("demo.catatan", "Catatan", appIcon("C", 0xFFFFD60A.toInt(), 0xFFFF9F0A.toInt())),
                    FavoriteApp("demo.peta", "Peta", appIcon("P", 0xFF30D158.toInt(), 0xFF0A84FF.toInt())),
                )
            }
            "clear" -> {
                track.value = null
                lyrics.value = null
                savedSeek?.let { Prefs.seekStyle.set(it) }
                savedBg?.let { Prefs.musicBg.set(it) }
                Shortcuts.reloadFavorites(this)
                finish()
            }
        }
    }

    private fun playSong(withLyrics: Boolean) {
        val pos = 41_500L
        track.value = Track(
            title = "Langit Sore", artist = "Nara Senja", album = "Jalan Pulang",
            art = cover(), accent = 0xFFFF375F.toInt(),
            palette = listOf(0xFFFF375F.toInt(), 0xFF5E5CE6.toInt(), 0xFFFF9F0A.toInt()),
            durationMs = 214_000, playing = true, positionMs = pos, positionAt = SystemClock.elapsedRealtime(), speed = 1f,
            pkg = "demo.musik",
        )
        // Lirik dummy (ditulis sendiri). Dipasang setelah LyricsHub selesai mencari lagu fiktif ini.
        val l = if (withLyrics) Lyrics(
            listOf(
                "Langit sore memanggil pulang", "Jalan kecil penuh cahaya", "Kita tertawa tanpa alasan",
                "Biar waktu berjalan pelan", "Sampai lampu kota menyala", "Dan lagu ini jadi milik kita",
                "Langit sore memanggil pulang", "Pelan-pelan, jangan dulu hilang",
            ).mapIndexed { i, s -> LrcLine(30_000L + i * 4_500L, s) },
            synced = true,
        ) else null
        demoLyrics = l
        lyrics.value = l
    }

    /** Lirik dummy dipasang ulang tiap detik: pencarian LyricsHub untuk lagu fiktif ini bisa selesai belakangan. */
    private var demoLyrics: Lyrics? = null
    private val keepLyrics = object : Runnable {
        override fun run() {
            demoLyrics?.let { if (lyrics.value !== it) lyrics.value = it }
            window.decorView.postDelayed(this, 1_000)
        }
    }

    override fun onResume() {
        super.onResume()
        window.decorView.post(keepLyrics)
    }

    override fun onDestroy() {
        window.decorView.removeCallbacks(keepLyrics)
        super.onDestroy()
    }

    private fun notice(): Pill.Notice {
        val now = System.currentTimeMillis()
        return Pill.Notice(
            key = "demo:chat", appLabel = "Pesan", icon = appIcon("", 0xFF30D158.toInt(), 0xFF28B44C.toInt(), bubble = true),
            title = "Raka", text = "Nanti malam jadi nonton?", intent = dummy,
            avatar = avatar("R", 0xFFFF9F0A.toInt(), 0xFFFF375F.toInt()), accent = 0xFF30D158.toInt(), time = now,
            lines = listOf(
                Line("Raka", "Udah sampai rumah?", time = now - 120_000),
                Line(null, "Udah, baru aja", mine = true, time = now - 90_000),
                Line("Raka", "Nanti malam jadi nonton?", time = now),
            ),
            reply = Reply(dummy, arrayOf(RemoteInput.Builder("demo").setLabel("Balas").build())),
        )
    }

    /** Cover album buatan: gradien hangat dengan matahari. */
    private fun cover(): Bitmap {
        val n = 300
        val b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawRect(0f, 0f, n.toFloat(), n.toFloat(), Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, n.toFloat(), intArrayOf(0xFF5E5CE6.toInt(), 0xFFFF375F.toInt(), 0xFFFF9F0A.toInt()), null, Shader.TileMode.CLAMP)
        })
        c.drawCircle(n * 0.5f, n * 0.62f, n * 0.2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFE3A3.toInt() })
        c.drawRect(0f, n * 0.72f, n.toFloat(), n.toFloat(), Paint().apply { color = 0xFF2C1E4A.toInt() })
        return b
    }

    /** Foto profil dummy: huruf depan di atas gradien. */
    private fun avatar(letter: String, a: Int, b: Int): Bitmap {
        val n = 120
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawCircle(n / 2f, n / 2f, n / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, n.toFloat(), n.toFloat(), a, b, Shader.TileMode.CLAMP)
        })
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt(); textSize = n * 0.46f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
        }
        c.drawText(letter, n / 2f, n / 2f - (p.descent() + p.ascent()) / 2, p)
        return bmp
    }

    /** Ikon app dummy: kotak bulat bergradien dengan huruf, atau gelembung chat. */
    private fun appIcon(letter: String, a: Int, b: Int, bubble: Boolean = false): Bitmap {
        val n = 96
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawRoundRect(0f, 0f, n.toFloat(), n.toFloat(), n * 0.24f, n * 0.24f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, n.toFloat(), a, b, Shader.TileMode.CLAMP)
        })
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
        if (bubble) {
            c.drawOval(n * 0.2f, n * 0.24f, n * 0.8f, n * 0.7f, white)
            c.drawCircle(n * 0.3f, n * 0.7f, n * 0.07f, white)
        } else {
            white.textSize = n * 0.46f
            white.typeface = Typeface.DEFAULT_BOLD
            white.textAlign = Paint.Align.CENTER
            c.drawText(letter, n / 2f, n / 2f - (white.descent() + white.ascent()) / 2, white)
        }
        return bmp
    }
}

/** Wallpaper buatan: gradien pastel lembut supaya pil hitam terlihat jelas. */
@androidx.compose.runtime.Composable
private fun Wallpaper() {
    ComposeCanvas(Modifier.fillMaxSize()) {
        drawRect(Brush.verticalGradient(listOf(Color(0xFFCFCBF7), Color(0xFFE9D3F0), Color(0xFFF7D5C4), Color(0xFFF2B8A6))))
        drawCircle(
            Brush.radialGradient(listOf(Color(0xAA9FD8FF), Color.Transparent), Offset(size.width * 0.15f, size.height * 0.35f), size.width * 0.7f),
            size.width * 0.7f, Offset(size.width * 0.15f, size.height * 0.35f),
        )
        drawCircle(
            Brush.radialGradient(listOf(Color(0x99FFB3C7), Color.Transparent), Offset(size.width * 0.9f, size.height * 0.7f), size.width * 0.8f),
            size.width * 0.8f, Offset(size.width * 0.9f, size.height * 0.7f),
        )
    }
}
