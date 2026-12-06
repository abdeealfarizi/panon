package dev.kreativa.panon.ui

import android.graphics.Bitmap
import android.graphics.Typeface
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

// Gaya panel musik dan lirik: seek bar, latar panel, font dan ukuran lirik.

private val TrackRest = Color(0xFF2C2C30)

/** Bentuk gelombang per gaya: panjang gelombang (dp), tinggi (dp), satu putaran aliran (ms). */
private class Wave(val len: Float, val amp: Float, val periodMs: Long)

private fun waveOf(style: String) = when (style) {
    "wavy" -> Wave(24f, 3f, 1400)
    "squiggly" -> Wave(11f, 2.4f, 800)
    else -> null
}

/** Gaya yang bergelombang (gelombangnya dianimasikan di Panon). */
fun isWaveStyle(style: String) = waveOf(style) != null

/** Tebal garis dasar per gaya dan pilihan ketebalan. */
fun seekThickness(style: String, thick: String): Float {
    val base = if (style == "slim") 2f else 4f
    val k = when (thick) {
        "s" -> 0.7f
        "l" -> 1.45f
        else -> 1f
    }
    return base * k
}

/**
 * Seek bar dengan beberapa gaya:
 * - "standard": garis dengan bulatan putih di posisi lagu
 * - "slim": garis tipis, bulatan hanya muncul saat diseret
 * - "wavy": bagian yang sudah diputar bergelombang panjang dan mengalir pelan, penanda tegak
 * - "squiggly": gelombang rapat yang mengalir cepat, penanda bulat
 * Gelombang merata saat dijeda atau diseret ([wave] 0..1). [clock] = jam ambient (ms).
 */
fun DrawScope.drawSeek(
    frac: Float, accent: Color, style: String, thick: Float, dragging: Boolean, wave: Float, clock: () -> Long,
) {
    val cy = size.height / 2f
    val w = waveOf(style)
    val edge = 7.dp.toPx() // ruang untuk penanda di ujung
    val start = edge
    val end = size.width - edge
    val px = start + (end - start) * frac
    if (w == null) {
        drawLine(TrackRest, Offset(start, cy), Offset(end, cy), thick, StrokeCap.Round)
        drawLine(accent, Offset(start, cy), Offset(max(px, start), cy), thick, StrokeCap.Round)
        val r = when {
            style == "slim" && !dragging -> 0f
            dragging -> 8.dp.toPx()
            else -> max(6.dp.toPx(), thick * 1.4f)
        }
        if (r > 0f) drawCircle(Color.White, r, Offset(px, cy))
        return
    }
    val gap = 5.dp.toPx()
    if (px + gap < end) drawLine(TrackRest, Offset(px + gap, cy), Offset(end, cy), thick, StrokeCap.Round)
    if (px > start) {
        val amp = w.amp.dp.toPx() * wave
        if (amp < 0.3f) {
            drawLine(accent, Offset(start, cy), Offset(px, cy), thick, StrokeCap.Round)
        } else {
            val len = w.len.dp.toPx()
            val phase = (clock() % w.periodMs) / w.periodMs.toFloat() * 2f * PI.toFloat()
            val taper = len / 2f
            val path = Path()
            var x = start
            while (true) {
                // Gelombang mengecil di kedua ujung supaya tidak terpotong mendadak.
                val k = min(1f, min((x - start) / taper, (px - x) / taper)).coerceAtLeast(0f)
                val y = cy + amp * k * sin((x - start) / len * 2f * PI.toFloat() - phase)
                if (x == start) path.moveTo(x, y) else path.lineTo(x, y)
                if (x >= px) break
                x = min(x + 2f, px)
            }
            drawPath(path, accent, style = Stroke(thick, cap = StrokeCap.Round))
        }
    }
    if (style == "squiggly") {
        drawCircle(Color.White, if (dragging) 8.dp.toPx() else max(5.dp.toPx(), thick * 1.3f), Offset(px, cy))
    } else {
        val h = (if (dragging) 18.dp else 14.dp).toPx()
        drawLine(Color.White, Offset(px, cy - h / 2), Offset(px, cy + h / 2), max(3.dp.toPx(), thick * 0.8f), StrokeCap.Round)
    }
}

/** Latar panel musik: "gradient" (warna album) atau "cover" (sampul yang dikaburkan, berputar pelan). */
@Composable
fun MusicBackdrop(style: String, art: Bitmap?, colors: List<Color>, playing: Boolean, clock: () -> Long) {
    when (style) {
        "gradient" -> Canvas(Modifier.fillMaxSize()) {
            val c1 = colors.firstOrNull() ?: Color.Black
            val c2 = colors.getOrElse(1) { c1 }
            val c3 = colors.getOrElse(2) { c2 }
            drawRect(Color.Black)
            drawRect(
                Brush.linearGradient(
                    listOf(c1.copy(alpha = 0.6f), c2.copy(alpha = 0.38f), c3.copy(alpha = 0.22f)),
                    start = Offset.Zero, end = Offset(size.width, size.height),
                ),
            )
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f))))
        }
        "cover" -> {
            val small = remember(art) { art?.let(::blurredThumb) }
            // Pelan: satu putaran 40 detik, hanya saat lagu diputar.
            val spin by animateFloatAsState(if (playing) 1f else 0f, tween(800), label = "spin")
            Canvas(Modifier.fillMaxSize()) {
                drawRect(Color.Black)
                if (small != null) {
                    val deg = if (spin > 0f) (clock() % 40_000L) / 40_000f * 360f else 0f
                    val s = max(size.width, size.height) * 1.6f
                    rotate(deg, Offset(size.width / 2, size.height / 2)) {
                        drawImage(
                            small,
                            dstOffset = IntOffset(((size.width - s) / 2).roundToInt(), ((size.height - s) / 2).roundToInt()),
                            dstSize = IntSize(s.roundToInt(), s.roundToInt()),
                            alpha = 0.9f,
                            filterQuality = FilterQuality.Low,
                        )
                    }
                }
                drawRect(Color.Black.copy(alpha = 0.42f))
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f))))
            }
        }
    }
}

/**
 * Sampul diperkecil ke 32×32 lalu dikaburkan (box blur 3 kali ≈ gaussian). Diperbesar dengan
 * filter bilinear hasilnya seperti gradien halus, tanpa RenderEffect yang berat tiap frame.
 */
private fun blurredThumb(src: Bitmap): ImageBitmap {
    val n = 32
    val b = Bitmap.createScaledBitmap(src, n, n, true)
    val px = IntArray(n * n)
    b.getPixels(px, 0, n, 0, 0, n, n)
    val tmp = IntArray(n * n)
    repeat(3) {
        boxPass(px, tmp, n, horizontal = true)
        boxPass(tmp, px, n, horizontal = false)
    }
    val out = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
    out.setPixels(px, 0, n, 0, 0, n, n)
    return out.asImageBitmap()
}

private fun boxPass(src: IntArray, dst: IntArray, n: Int, horizontal: Boolean) {
    val r = 3
    for (a in 0 until n) {
        for (b in 0 until n) {
            var rs = 0
            var gs = 0
            var bs = 0
            var c = 0
            for (d in -r..r) {
                val k = (b + d).coerceIn(0, n - 1)
                val p = if (horizontal) src[a * n + k] else src[k * n + a]
                rs += (p shr 16) and 0xFF
                gs += (p shr 8) and 0xFF
                bs += p and 0xFF
                c++
            }
            val i = if (horizontal) a * n + b else b * n + a
            dst[i] = (0xFF shl 24) or ((rs / c) shl 16) or ((gs / c) shl 8) or (bs / c)
        }
    }
}

/** Font lirik dari font bawaan sistem (tanpa menambah file font ke app). */
fun lyricFamily(id: String): FontFamily = when (id) {
    "serif" -> FontFamily.Serif
    "condensed" -> FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL))
    "mono" -> FontFamily.Monospace
    else -> FontFamily.Default
}

/** Ukuran huruf lirik di panel. */
fun lyricSize(id: String): TextUnit = when (id) {
    "s" -> 17.sp
    "l" -> 23.sp
    else -> 20.sp
}

val MusicChoices = mapOf(
    "seek" to listOf("standard" to "Standar", "slim" to "Tipis", "wavy" to "Gelombang", "squiggly" to "Keriting"),
    "thick" to listOf("s" to "Tipis", "m" to "Sedang", "l" to "Tebal"),
    "bg" to listOf("aurora" to "Aurora", "gradient" to "Warna album", "cover" to "Sampul kabur"),
    "font" to listOf("default" to "Bawaan", "serif" to "Serif", "condensed" to "Ramping", "mono" to "Mono"),
    "size" to listOf("s" to "Kecil", "m" to "Sedang", "l" to "Besar"),
)
