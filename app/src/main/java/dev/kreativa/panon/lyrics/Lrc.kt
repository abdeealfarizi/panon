package dev.kreativa.panon.lyrics

/**
 * Parser LRC, port dari ABRA desktop (crates/core/src/notch/lyrics.rs) supaya perilakunya sama:
 * [offset:], beberapa cap waktu per baris, cap waktu per kata <mm:ss.xx>, baris kosong sebagai jeda.
 */
data class Line(val atMs: Long, val text: String)

data class Lyrics(val lines: List<Line>, val synced: Boolean) {
    val isEmpty: Boolean get() = lines.all { it.text.isEmpty() }

    /** Baris aktif pada waktu tMs, atau null sebelum baris pertama / lirik tidak tersinkron. */
    fun indexAt(tMs: Long): Int? {
        if (!synced) return null
        var lo = 0
        var hi = lines.size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (lines[mid].atMs <= tMs) lo = mid + 1 else hi = mid
        }
        return if (lo == 0) null else lo - 1
    }
}

object Lrc {
    private fun stamp(tag: String): Long? {
        if (tag.isEmpty() || !tag.all { it.isDigit() || it == ':' || it == '.' }) return null
        val parts = tag.split(':')
        val (min, sec, frac) = when (parts.size) {
            2 -> {
                val s = parts[1]
                val dot = s.indexOf('.')
                if (dot >= 0) Triple(parts[0], s.substring(0, dot), s.substring(dot + 1)) else Triple(parts[0], s, "")
            }
            3 -> Triple(parts[0], parts[1], parts[2])
            else -> return null
        }
        val m = min.toLongOrNull() ?: return null
        val s = sec.toLongOrNull() ?: return null
        if (s >= 60 || frac.length > 3) return null
        val ms = if (frac.isEmpty()) 0L else (frac.toLongOrNull() ?: return null) * pow10(3 - frac.length)
        return m * 60_000 + s * 1000 + ms
    }

    private fun pow10(n: Int): Long {
        var r = 1L
        repeat(n) { r *= 10 }
        return r
    }

    private fun stripWordStamps(s: String): String {
        val out = StringBuilder(s.length)
        var rest = s
        while (true) {
            val i = rest.indexOf('<')
            if (i < 0) break
            val j = rest.indexOf('>', i + 1)
            if (j >= 0 && stamp(rest.substring(i + 1, j)) != null) {
                out.append(rest, 0, i)
                rest = rest.substring(j + 1)
            } else {
                out.append(rest, 0, i + 1)
                rest = rest.substring(i + 1)
            }
        }
        out.append(rest)
        return out.split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString(" ")
    }

    fun parse(src: String): Lyrics {
        var offset = 0L
        val timed = mutableListOf<Line>()
        val plain = mutableListOf<String>()
        for (raw in src.removePrefix("﻿").lines()) {
            var rest = raw.trim()
            val stamps = mutableListOf<Long>()
            var meta = false
            while (rest.startsWith('[')) {
                val end = rest.indexOf(']')
                if (end < 0) break
                val tag = rest.substring(1, end)
                val ms = stamp(tag)
                if (ms != null) {
                    stamps += ms
                } else if (stamps.isEmpty()) {
                    if (tag.startsWith("offset:")) {
                        offset = tag.removePrefix("offset:").trim().trimStart('+').toLongOrNull() ?: 0L
                    }
                    meta = tag.contains(':')
                }
                rest = rest.substring(end + 1).trimStart()
                if (meta) break
            }
            if (meta && stamps.isEmpty()) continue
            val text = stripWordStamps(rest)
            if (stamps.isEmpty()) plain += text else stamps.forEach { timed += Line(it, text) }
        }
        if (timed.isNotEmpty()) {
            return Lyrics(timed.map { it.copy(atMs = (it.atMs - offset).coerceAtLeast(0)) }.sortedBy { it.atMs }, true)
        }
        val lines = mutableListOf<Line>()
        for (t in plain) {
            if (t.isEmpty() && (lines.isEmpty() || lines.last().text.isEmpty())) continue
            lines += Line(0, t)
        }
        while (lines.isNotEmpty() && lines.last().text.isEmpty()) lines.removeAt(lines.lastIndex)
        return Lyrics(lines, false)
    }
}
