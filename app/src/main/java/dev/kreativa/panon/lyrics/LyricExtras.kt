package dev.kreativa.panon.lyrics

import android.content.Context
import android.icu.text.Transliterator
import dev.kreativa.panon.settings.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/** Teks tambahan di bawah tiap baris lirik (romanisasi dan/atau terjemahan), untuk lirik [of]. */
class LyricSub(val of: Lyrics, val lines: List<String?>)

/**
 * Romanisasi (luring, ICU bawaan Android) dan terjemahan lirik (opsional, Google Translate).
 * Terjemahan hanya mengirim teks lirik, disimpan di cache supaya tiap lagu cukup sekali.
 */
object LyricExtras {
    private const val TIMEOUT_MS = 8000

    private val _sub = MutableStateFlow<LyricSub?>(null)
    val sub: StateFlow<LyricSub?> = _sub

    @Volatile
    private var started = false

    fun start(context: Context) {
        if (started) return
        started = true
        val cache = File(context.applicationContext.filesDir, "lyrics-translate").apply { mkdirs() }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            combine(LyricsHub.lyrics, Prefs.lyricRoman.flow, Prefs.lyricTranslate.flow) { l, r, t -> Triple(l, r, t) }
                .collectLatest { (l, roman, translate) ->
                    _sub.value = null
                    if (l == null || (!roman && !translate)) return@collectLatest
                    val texts = l.lines.map { it.text }
                    val romans = if (roman) runCatching { romanize(texts) }.getOrNull() else null
                    if (romans != null) _sub.value = LyricSub(l, romans)
                    val tr = if (translate) translate(cache, texts) else null
                    if (romans == null && tr == null) return@collectLatest
                    _sub.value = LyricSub(
                        l,
                        texts.indices.map { i ->
                            listOfNotNull(romans?.get(i), tr?.get(i)).joinToString("\n").ifEmpty { null }
                        },
                    )
                }
        }
    }

    // ---- Romanisasi ----

    private val latinish = setOf(
        Character.UnicodeScript.LATIN, Character.UnicodeScript.COMMON, Character.UnicodeScript.INHERITED,
    )

    private fun needsRoman(s: String) = s.any { Character.isLetter(it) && Character.UnicodeScript.of(it.code) !in latinish }

    private fun isKana(c: Char) = Character.UnicodeScript.of(c.code).let {
        it == Character.UnicodeScript.HIRAGANA || it == Character.UnicodeScript.KATAKANA
    }

    /**
     * Huruf Korea, kana Jepang, Mandarin (pinyin), Kiril, Thai, dll. ke huruf Latin.
     * Lagu Jepang (ada kana): hanya kana yang diubah, karena kanji akan terbaca sebagai pinyin Mandarin.
     */
    private fun romanize(texts: List<String>): List<String?>? {
        if (texts.none(::needsRoman)) return null
        val japanese = texts.any { t -> t.any(::isKana) }
        val tr = Transliterator.getInstance(if (japanese) "Hiragana-Latin; Katakana-Latin" else "Any-Latin")
        return texts.map { t ->
            if (!needsRoman(t)) null
            else tr.transliterate(t).trim().takeIf { it.isNotEmpty() && it != t.trim() }
        }
    }

    // ---- Terjemahan ----

    /** Bahasa HP, kode ISO 639-1 (misalnya "id"). */
    private fun target(): String = Locale.getDefault().toLanguageTag().substringBefore('-').ifEmpty { "en" }

    private fun translate(cache: File, texts: List<String>): List<String?>? {
        val tl = target()
        val idx = texts.indices.filter { texts[it].isNotBlank() }
        if (idx.isEmpty()) return null
        val src = idx.map { texts[it].trim() }
        val key = Integer.toHexString(src.joinToString("\n").hashCode()) + "-" + tl
        val hit = File(cache, "$key.json")
        val same = File(cache, "$key.same")
        if (same.exists()) return null
        val out: List<String> = if (hit.exists()) {
            runCatching { JSONArray(hit.readText()).let { a -> List(a.length()) { a.getString(it) } } }.getOrNull()
        } else {
            val r = ask(src, tl) ?: return null // gagal jaringan: coba lagi lain kali
            if (r.first == tl) {
                runCatching { same.writeText("") }
                return null
            }
            r.second?.also { list -> runCatching { hit.writeText(JSONArray(list).toString()) } }
        } ?: return null
        if (out.size != src.size) return null
        val res = arrayOfNulls<String>(texts.size)
        idx.forEachIndexed { k, i ->
            res[i] = out[k].trim().takeIf { it.isNotEmpty() && !it.equals(src[k], ignoreCase = true) }
        }
        return res.toList()
    }

    /** (bahasa terdeteksi, baris terjemahan; null kalau jumlah baris tidak cocok) atau null kalau gagal. */
    private fun ask(src: List<String>, tl: String): Pair<String, List<String>?>? = runCatching {
        val url = URL("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&dt=t&tl=$tl")
        val c = url.openConnection() as HttpURLConnection
        try {
            c.connectTimeout = TIMEOUT_MS
            c.readTimeout = TIMEOUT_MS
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            c.outputStream.use { it.write(("q=" + URLEncoder.encode(src.joinToString("\n"), "UTF-8")).toByteArray()) }
            if (c.responseCode != 200) return null
            val arr = JSONArray(c.inputStream.bufferedReader().use { it.readText() })
            val segs = arr.getJSONArray(0)
            val sb = StringBuilder()
            for (i in 0 until segs.length()) {
                val seg = segs.optJSONArray(i) ?: continue
                if (!seg.isNull(0)) sb.append(seg.getString(0))
            }
            val lang = arr.optString(2).substringBefore('-')
            val lines = sb.toString().split('\n').let { if (it.size == src.size + 1 && it.last().isBlank()) it.dropLast(1) else it }
            lang to lines.takeIf { it.size == src.size }
        } finally {
            c.disconnect()
        }
    }.getOrNull()
}
