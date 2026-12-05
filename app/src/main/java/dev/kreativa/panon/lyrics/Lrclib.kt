package dev.kreativa.panon.lyrics

import org.json.JSONArray
import org.json.JSONObject

/** Port dari ABRA desktop (crates/core/src/notch/lrclib.rs). */
data class LrcTrack(val title: String, val artist: String, val album: String, val durationS: Int?)

data class Found(val synced: String?, val plain: String?, val instrumental: Boolean) {
    fun text(): String {
        if (instrumental) return ""
        return synced?.takeIf { it.isNotBlank() } ?: plain.orEmpty()
    }
}

object Lrclib {
    const val API = "https://lrclib.net/api"

    fun encode(s: String): String {
        val out = StringBuilder(s.length * 3)
        for (b in s.toByteArray(Charsets.UTF_8)) {
            val c = b.toInt() and 0xFF
            val ch = c.toChar()
            if ((ch in 'a'..'z') || (ch in 'A'..'Z') || (ch in '0'..'9') || ch == '-' || ch == '_' || ch == '.' || ch == '~') {
                out.append(ch)
            } else {
                out.append('%').append("%02X".format(c))
            }
        }
        return out.toString()
    }

    private val NOISE = listOf(
        "official", "video", "audio", "lyric", "lyrics", "visualizer", "visualiser", "mv", "m/v", "hd", "4k",
        "remaster", "remastered", "explicit", "clean", "color coded",
    )

    private fun isNoise(inner: String): Boolean {
        val l = inner.lowercase()
        val tokens = l.split(Regex("[^\\p{L}\\p{N}/]+"))
        return NOISE.any { w -> tokens.any { it == w } || (w.contains(' ') && l.contains(w)) }
    }

    /** Bersihkan judul YouTube dan sejenisnya: "(Official Video)", "Artis - Topic", "Artis - Judul". */
    fun clean(title: String, artistIn: String): Pair<String, String> {
        var artist = artistIn.trim()
        for (suffix in listOf(" - Topic", "VEVO")) {
            if (artist.length > suffix.length && artist.lowercase().endsWith(suffix.lowercase())) {
                artist = artist.substring(0, artist.length - suffix.length).trim()
            }
        }
        val t = StringBuilder()
        var rest = title.trim()
        while (true) {
            val i = rest.indexOfFirst { it == '(' || it == '[' }
            if (i < 0) break
            val close = if (rest[i] == '(') ')' else ']'
            val j = rest.indexOf(close, i + 1)
            if (j >= 0 && isNoise(rest.substring(i + 1, j))) {
                t.append(rest, 0, i)
                rest = rest.substring(j + 1)
            } else {
                t.append(rest, 0, i + 1)
                rest = rest.substring(i + 1)
            }
        }
        t.append(rest)
        var out = t.split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")
        for (sep in listOf(" - ", " – ", " — ")) {
            val k = out.indexOf(sep)
            if (k >= 0) {
                val l = out.substring(0, k).trim()
                val r = out.substring(k + sep.length).trim()
                if (artist.isEmpty()) {
                    artist = l
                    out = r
                } else if (l.equals(artist, ignoreCase = true)) {
                    out = r
                }
                break
            }
        }
        for (sep in listOf(" - ", " – ")) {
            val k = out.indexOf(sep)
            if (k >= 0 && isNoise(out.substring(k + sep.length))) out = out.substring(0, k).trim()
        }
        return out to artist
    }

    private fun query(t: LrcTrack, withAlbum: Boolean): String {
        val q = StringBuilder("track_name=${encode(t.title)}&artist_name=${encode(t.artist)}")
        if (withAlbum && t.album.isNotBlank()) q.append("&album_name=${encode(t.album)}")
        t.durationS?.let { q.append("&duration=$it") }
        return q.toString()
    }

    fun getUrl(t: LrcTrack): String? =
        if (t.title.isNotEmpty() && t.artist.isNotEmpty() && t.album.isNotBlank() && t.durationS != null) {
            "$API/get?${query(t, true)}"
        } else null

    fun searchUrl(t: LrcTrack): String? {
        if (t.title.isEmpty()) return null
        val q = StringBuilder("track_name=${encode(t.title)}")
        if (t.artist.isNotEmpty()) q.append("&artist_name=${encode(t.artist)}")
        return "$API/search?$q"
    }

    private fun found(o: JSONObject): Pair<Found, Double?>? {
        fun s(k: String) = if (o.isNull(k)) null else o.optString(k).takeIf { it.isNotBlank() }
        val f = Found(s("syncedLyrics"), s("plainLyrics"), o.optBoolean("instrumental", false))
        if (f.synced == null && f.plain == null && !f.instrumental) return null
        val d = if (o.has("duration") && !o.isNull("duration")) o.optDouble("duration") else null
        return f to d
    }

    fun parseGet(body: String): Found? = runCatching { found(JSONObject(body))?.first }.getOrNull()

    /** Pilih hasil pencarian: utamakan yang tersinkron, lalu durasi paling dekat (selisih maks 8 detik). */
    fun pickSearch(body: String, durationS: Int?): Found? = runCatching {
        val arr = JSONArray(body)
        var best: Found? = null
        var bestKey: Pair<Boolean, Long>? = null
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val (f, d) = found(o) ?: continue
            val diff = if (durationS != null && d != null) {
                val x = kotlin.math.abs(d - durationS)
                if (x > 8.0) continue
                (x * 1000).toLong()
            } else 0L
            val key = (f.synced == null) to diff
            if (bestKey == null || compareValuesBy(key, bestKey, { it.first }, { it.second }) < 0) {
                best = f
                bestKey = key
            }
        }
        best
    }.getOrNull()

    /** FNV-1a 64-bit, sama dengan ABRA desktop, jadi nama file cache-nya cocok. */
    fun cacheKey(t: LrcTrack): String {
        val norm = listOf(
            t.artist.trim().lowercase(), t.title.trim().lowercase(), t.album.trim().lowercase(), (t.durationS ?: 0).toString(),
        ).joinToString("\u001f")
        var h = -0x340d631b7bdddcdbL // 0xcbf29ce484222325
        for (b in norm.toByteArray(Charsets.UTF_8)) {
            h = h xor (b.toLong() and 0xFF)
            h *= 0x100000001b3L
        }
        return "%016x".format(h)
    }
}
