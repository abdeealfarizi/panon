package dev.kreativa.panon.lyrics

import android.content.Context
import dev.kreativa.panon.media.MediaHub
import dev.kreativa.panon.settings.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lirik untuk lagu yang sedang dimuat. Urutan sama dengan ABRA desktop:
 * 1. file lokal  Android/data/dev.kreativa.panon/files/lyrics/"Artis - Judul.lrc"
 * 2. cache       (hasil LRCLIB sebelumnya, atau tanda "tidak ada" selama 3 hari)
 * 3. LRCLIB      hanya judul, artis, album, dan durasi yang dikirim.
 */
object LyricsHub {
    private const val NONE_TTL_MS = 3L * 24 * 3600 * 1000
    private const val TIMEOUT_MS = 8000
    private const val USER_AGENT = "Panon/0.1"

    private val _lyrics = MutableStateFlow<Lyrics?>(null)
    val lyrics: StateFlow<Lyrics?> = _lyrics

    @Volatile
    private var started = false

    fun start(context: Context) {
        if (started) return
        started = true
        val app = context.applicationContext
        LyricExtras.start(app)
        val localDir = app.getExternalFilesDir("lyrics")?.apply { mkdirs() }
        val cacheDir = File(app.filesDir, "lyrics-cache").apply { mkdirs() }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            // Lirik dimatikan = tidak dicari sama sekali (juga tidak ke jaringan).
            combine(MediaHub.track, Prefs.showLyrics.flow) { t, on -> t.takeIf { on } }
                .map { t ->
                    t?.let {
                        val (title, artist) = Lrclib.clean(it.title, it.artist)
                        LrcTrack(title, artist, it.album, (it.durationMs / 1000).toInt().takeIf { d -> d > 0 })
                    }
                }
                .distinctUntilChanged()
                .collectLatest { q ->
                    _lyrics.value = null
                    if (q == null) return@collectLatest
                    val text = lookup(localDir, cacheDir, q)
                    _lyrics.value = text?.let(Lrc::parse)?.takeIf { !it.isEmpty }
                }
        }
    }

    private fun fileSafe(s: String) =
        s.map { if ("\\/:*?\"<>|".contains(it) || it.isISOControl()) '_' else it }.joinToString("").trim()

    private fun localFile(dir: File?, t: LrcTrack): String? {
        val files = dir?.listFiles() ?: return null
        val want = buildList {
            if (t.artist.isNotEmpty()) add("${fileSafe(t.artist)} - ${fileSafe(t.title)}.lrc".lowercase())
            add("${fileSafe(t.title)}.lrc".lowercase())
        }
        for (w in want) {
            files.firstOrNull { it.name.lowercase() == w }?.let { f -> runCatching { return f.readText() } }
        }
        return null
    }

    private fun lookup(localDir: File?, cache: File, t: LrcTrack): String? {
        localFile(localDir, t)?.let { return it }
        val key = Lrclib.cacheKey(t)
        val hit = File(cache, "$key.lrc")
        if (hit.exists()) return runCatching { hit.readText() }.getOrNull()
        val none = File(cache, "$key.none")
        if (none.exists() && System.currentTimeMillis() - none.lastModified() < NONE_TTL_MS) return null
        if (!Prefs.lyricsOnline.value) return null // luring: tidak menyentuh jaringan

        val result = ask(t) ?: return null // gagal jaringan: coba lagi lain kali
        val found = result.getOrNull()
        return if (found != null) {
            val text = found.text()
            runCatching { hit.writeText(text) }
            text
        } else {
            runCatching { none.writeText("") }
            null
        }
    }

    /** null = gagal jaringan; Result(null) = tidak ada lirik; Result(found) = ditemukan. */
    private fun ask(t: LrcTrack): Result<Found?>? {
        Lrclib.getUrl(t)?.let { url ->
            val r = httpGet(url) ?: return null
            when (r.first) {
                200 -> Lrclib.parseGet(r.second)?.let { return Result.success(it) }
                404 -> Unit
                else -> return null
            }
        }
        val url = Lrclib.searchUrl(t) ?: return Result.success(null)
        val r = httpGet(url) ?: return null
        return when (r.first) {
            200 -> Result.success(Lrclib.pickSearch(r.second, t.durationS))
            404 -> Result.success(null)
            else -> null
        }
    }

    private fun httpGet(url: String): Pair<Int, String>? = runCatching {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = TIMEOUT_MS
            c.readTimeout = TIMEOUT_MS
            c.setRequestProperty("User-Agent", USER_AGENT)
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            code to (stream?.bufferedReader()?.use { it.readText() } ?: "")
        } finally {
            c.disconnect()
        }
    }.getOrNull()
}
