package dev.kreativa.panon.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kreativa.panon.pills.Pill

/** Warna Panon, dipakai bersama oleh island dan layar balas. */
object Ink {
    val Dim = Color(0xFF9A9AA0)
    val Soft = Color(0xFFD1D1D6)
    val Chip = Color(0xFF2C2C30)
    val Blue = Color(0xFF0A84FF)
    val Green = Color(0xFF30D158)
    val Red = Color(0xFFFF453A)
    /** Balasan sendiri di daftar pesan. */
    val Mine = Color(0xFF64D2FF)
}

/**
 * Tata letak notifikasi ala Dynamic Island:
 *  - pita atas (sejajar kamera): ikon + nama app di kiri, waktu di kanan; bagian tengah dibiarkan kosong untuk kamera;
 *  - isi di bawah pita: avatar di kiri, nama dan pesan di kanannya;
 *  - semua jarak tepi sama (14dp) supaya isi sejajar dengan lengkung sudut island.
 */
object NoticeMetrics {
    val pad = 14.dp
    val band = 20.dp
    val bandGap = 8.dp
    val avatarSmall = 36.dp
    val avatarBig = 40.dp
    val field = 44.dp
    val collapsed = DpSize(336.dp, 92.dp)
    val corner = 30.dp

    /** Tinggi panel terbuka: tergantung jumlah pesan dan ada tidaknya kolom balas. */
    fun expanded(n: Pill.Notice): DpSize = expanded(n.lines.size.coerceAtMost(3), n.reply != null)

    fun expanded(lineCount: Int, reply: Boolean): DpSize {
        val lines = lineCount.coerceAtLeast(1)
        val body = 20.dp + 20.dp * (lines - 1) + 38.dp
        val field = if (reply) 12.dp + this.field else 0.dp
        return DpSize(344.dp, pad + band + bandGap + maxOf(avatarBig, body) + field + pad)
    }
}

/** "sekarang", "3 mnt", "2 j", atau jam. */
fun ago(time: Long, now: Long = System.currentTimeMillis()): String {
    val m = ((now - time) / 60_000).coerceAtLeast(0)
    return when {
        m < 1 -> "sekarang"
        m < 60 -> "$m mnt"
        m < 24 * 60 -> "${m / 60} j"
        else -> java.text.SimpleDateFormat("d MMM", java.util.Locale("id")).format(java.util.Date(time))
    }
}

@Composable
private fun Band(n: Pill.Notice) {
    Row(Modifier.fillMaxWidth().height(NoticeMetrics.band), verticalAlignment = Alignment.CenterVertically) {
        Pic(n.icon, 16.dp, RoundedCornerShape(4.dp))
        Spacer(Modifier.width(6.dp))
        BasicText(
            n.appLabel, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = TextStyle(Ink.Dim, 12.sp, FontWeight.Medium),
            modifier = Modifier.widthIn(max = 116.dp),
        )
        Spacer(Modifier.weight(1f))
        BasicText(ago(n.time), maxLines = 1, style = TextStyle(Ink.Dim, 12.sp))
    }
}

@Composable
private fun Pic(bmp: Bitmap?, size: Dp, shape: androidx.compose.ui.graphics.Shape) {
    if (bmp != null) {
        val img = remember(bmp) { bmp.asImageBitmap() }
        Image(img, null, Modifier.size(size).clip(shape), contentScale = ContentScale.Crop)
    } else {
        Box(Modifier.size(size).clip(shape).background(Ink.Chip))
    }
}

/** Pill notifikasi (belum dibuka). Garis kecil di bawah = bisa ditarik ke bawah. */
@Composable
fun NoticeCollapsed(n: Pill.Notice) {
    Box(Modifier.fillMaxSize()) {
        Glow(n.accent)
        Column(Modifier.fillMaxSize().padding(start = NoticeMetrics.pad, end = NoticeMetrics.pad, top = 12.dp)) {
            Band(n)
            Spacer(Modifier.height(NoticeMetrics.bandGap))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pic(n.avatar ?: n.icon, NoticeMetrics.avatarSmall, CircleShape)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    BasicText(
                        n.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = TextStyle(Color.White, 14.sp, FontWeight.SemiBold),
                    )
                    BasicText(
                        n.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = TextStyle(Ink.Soft, 13.sp),
                    )
                }
            }
        }
        Grabber()
    }
}

@Composable
private fun BoxScope.Grabber() {
    Box(
        Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp).size(30.dp, 4.dp)
            .clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
    )
}

/**
 * Notifikasi terbuka: pesan terakhir dan (kalau bisa dibalas) kolom balas di bawahnya.
 * [field] diisi kolom asli di layar balas, atau tampilan diamnya di island; ukurannya sama persis.
 */
@Composable
fun NoticeExpanded(
    n: Pill.Notice,
    header: Modifier = Modifier,
    lines: List<dev.kreativa.panon.reply.Line> = n.lines,
    maxLines: Int = 3,
    field: (@Composable () -> Unit)?,
) {
    Glow(n.accent)
    Column(Modifier.fillMaxSize().padding(start = NoticeMetrics.pad, end = NoticeMetrics.pad, top = 12.dp)) {
        Band(n)
        Spacer(Modifier.height(NoticeMetrics.bandGap))
        Row(header, verticalAlignment = Alignment.Top) {
            Pic(n.avatar ?: n.icon, NoticeMetrics.avatarBig, CircleShape)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                BasicText(
                    n.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(Color.White, 15.sp, FontWeight.SemiBold),
                    modifier = Modifier.height(20.dp),
                )
                val shown = lines.ifEmpty { listOf(dev.kreativa.panon.reply.Line(null, n.text)) }.takeLast(maxLines)
                val group = shown.any { it.sender != null && it.sender != n.title }
                shown.forEachIndexed { i, l ->
                    val last = i == shown.lastIndex
                    // Seperti chat: pesan pengirim rata kiri, balasan sendiri rata kanan.
                    val text = if (!l.mine && group && l.sender != null) "${l.sender}: ${l.text}" else l.text
                    BasicText(
                        text, maxLines = if (last) 2 else 1, overflow = TextOverflow.Ellipsis,
                        style = TextStyle(
                            when {
                                l.mine -> Ink.Mine
                                last -> Ink.Soft
                                else -> Ink.Dim
                            },
                            14.sp, lineHeight = 19.sp,
                            textAlign = if (l.mine) TextAlign.End else TextAlign.Start,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        if (field != null) {
            Spacer(Modifier.weight(1f))
            field()
            Spacer(Modifier.height(NoticeMetrics.pad))
        }
    }
}

/** Kolom balas: kapsul abu, teks di kiri, tombol kirim bulat di dalam kapsul (seperti Pesan di iPhone). */
@Composable
fun ReplyBox(
    placeholder: String,
    canSend: Boolean,
    sendModifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(NoticeMetrics.field).clip(RoundedCornerShape(22.dp)).background(Ink.Chip)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            content()
            if (placeholder.isNotEmpty()) {
                BasicText(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(Ink.Dim, 15.sp))
            }
        }
        Box(
            sendModifier.size(32.dp).clip(CircleShape).background(if (canSend) Ink.Blue else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            if (canSend) Canvas(Modifier.size(14.dp)) { drawSendArrow(Color.White) }
        }
    }
}

/** Status setelah kirim, menggantikan kolom balas dengan ukuran yang sama. */
@Composable
fun SentBox(ok: Boolean, appLabel: String) {
    Row(
        Modifier.fillMaxWidth().height(NoticeMetrics.field).clip(RoundedCornerShape(22.dp))
            .background((if (ok) Ink.Green else Ink.Red).copy(alpha = 0.16f)).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (ok) {
            Canvas(Modifier.size(14.dp)) { drawCheck(Ink.Green) }
            Spacer(Modifier.width(8.dp))
        }
        BasicText(
            if (ok) "Terkirim" else "Gagal. Ketuk nama untuk membuka $appLabel.",
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = TextStyle(if (ok) Ink.Green else Ink.Red, 14.sp, FontWeight.SemiBold),
        )
    }
}

fun DrawScope.drawSendArrow(c: Color) {
    val s = size.width * 0.16f
    val w = size.width
    val h = size.height
    drawLine(c, Offset(w / 2, h * 0.92f), Offset(w / 2, h * 0.1f), s, StrokeCap.Round)
    drawLine(c, Offset(w / 2, h * 0.1f), Offset(w * 0.14f, h * 0.46f), s, StrokeCap.Round)
    drawLine(c, Offset(w / 2, h * 0.1f), Offset(w * 0.86f, h * 0.46f), s, StrokeCap.Round)
}

fun DrawScope.drawCheck(c: Color) {
    val s = size.width * 0.16f
    val w = size.width
    val h = size.height
    drawLine(c, Offset(w * 0.1f, h * 0.55f), Offset(w * 0.4f, h * 0.84f), s, StrokeCap.Round)
    drawLine(c, Offset(w * 0.4f, h * 0.84f), Offset(w * 0.92f, h * 0.2f), s, StrokeCap.Round)
}

/** Garis tepi 0,75dp putih sangat tipis, menyerupai kilau tepi kaca hitam. */
fun DrawScope.drawIslandRim(left: Float, top: Float, w: Float, h: Float, r: Float, tint: Color? = null, tintAmount: Float = 0f) {
    val st = 0.75.dp.toPx()
    // Saat musik diputar, tepi ikut berwarna album: island tetap terbaca di atas status bar hitam.
    val topColor = if (tint != null) lerpColor(Color.White.copy(alpha = 0.16f), tint.copy(alpha = 0.55f), tintAmount) else Color.White.copy(alpha = 0.16f)
    val bottomColor = if (tint != null) lerpColor(Color.White.copy(alpha = 0.05f), tint.copy(alpha = 0.18f), tintAmount) else Color.White.copy(alpha = 0.05f)
    drawRoundRect(
        Brush.verticalGradient(listOf(topColor, bottomColor), startY = top, endY = top + h),
        Offset(left + st / 2, top + st / 2), Size(w - st, h - st), CornerRadius((r - st / 2).coerceAtLeast(0f)),
        style = Stroke(st),
    )
}

private fun lerpColor(a: Color, b: Color, t: Float) = androidx.compose.ui.graphics.lerp(a, b, t.coerceIn(0f, 1f))

/** Cahaya warna app (hijau WhatsApp, biru Telegram, ...) di belakang avatar, seperti Aurora untuk musik. */
@Composable
private fun Glow(accent: Int?) {
    if (accent == null) return
    val c = Color(accent)
    Canvas(Modifier.fillMaxSize()) {
        val center = Offset(NoticeMetrics.pad.toPx() + 20.dp.toPx(), size.height * 0.95f)
        val radius = size.width * 0.55f
        drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.30f), Color.Transparent), center, radius), radius, center)
    }
}

/**
 * Bayangan lembut di bawah island: beberapa lapis persegi membulat yang makin lebar dan makin pudar.
 * Tanpa BlurMaskFilter, jadi ringan dan tetap di akselerasi GPU.
 */
fun DrawScope.drawIslandShadow(left: Float, top: Float, w: Float, h: Float, r: Float) {
    val layers = 9
    val spread = 1.3.dp.toPx()
    val drop = 2.5.dp.toPx()
    for (i in layers downTo 1) {
        val k = i * spread
        val a = 0.06f * (1f - i / (layers + 1f)) * (1f - i / (layers + 1f)) + 0.008f
        drawRoundRect(
            Color.Black.copy(alpha = a),
            Offset(left - k, top - k * 0.4f + drop),
            Size(w + 2 * k, h + k * 1.4f),
            CornerRadius(r + k),
        )
    }
}
