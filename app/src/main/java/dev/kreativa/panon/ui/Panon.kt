package dev.kreativa.panon.ui

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import dev.kreativa.panon.pills.Pill
import dev.kreativa.panon.pills.PillHub
import dev.kreativa.panon.settings.Preset
import dev.kreativa.panon.settings.Prefs
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.kreativa.panon.lyrics.Lyrics
import dev.kreativa.panon.lyrics.LyricsHub
import dev.kreativa.panon.media.MediaHub
import dev.kreativa.panon.media.Track
import dev.kreativa.panon.overlay.Anchor
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

private enum class Mode { Idle, Compact, Pill, Expanded }

private val Fallback = Color(0xFF0A84FF)
private val Dim = Color(0xFF9A9AA0)

/** Lirik ditampilkan sedikit lebih awal supaya terasa pas dengan suara. */
private const val LYRIC_LEAD_MS = 150L

/** Ukuran terbesar Panon (panel terbuka dengan lirik). Jendela gambar dibuat sebesar ini dan tidak pernah di-resize. */
val PanelSize = DpSize(344.dp, 224.dp)

private fun sizeOf(mode: Mode, anchor: Anchor, lyrics: Boolean): DpSize = when (mode) {
    Mode.Idle -> DpSize(anchor.idleWidth, anchor.pillHeight)
    Mode.Compact -> if (lyrics) DpSize(300.dp, LyricPill.height) else DpSize(214.dp, anchor.pillHeight)
    Mode.Expanded -> if (lyrics) PanelSize else DpSize(PanelSize.width, 160.dp)
    Mode.Pill -> DpSize(214.dp, anchor.pillHeight) // diganti pillSize() saat ada pill
}

private fun pillSize(p: Pill, anchor: Anchor): DpSize = when (p) {
    is Pill.Notice -> DpSize(316.dp, 86.dp)
    is Pill.Charging -> DpSize(214.dp, anchor.pillHeight)
    is Pill.Device -> DpSize(300.dp, LyricPill.height)
}

private fun pillCorner(p: Pill, anchor: Anchor): Dp = when (p) {
    is Pill.Notice -> 28.dp
    is Pill.Charging -> anchor.pillHeight / 2
    is Pill.Device -> LyricPill.corner
}

private fun cornerOf(mode: Mode, anchor: Anchor, lyrics: Boolean): Dp = when {
    mode == Mode.Expanded -> 34.dp
    mode == Mode.Compact && lyrics -> LyricPill.corner
    else -> anchor.pillHeight / 2
}

/** Bentuk pil yang lebar/tinggi/sudutnya dianimasikan tanpa relayout: hanya outline layer yang berubah. */
private data class PillShape(val w: Float, val h: Float, val r: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val left = (size.width - w) / 2f
        return Outline.Rounded(RoundRect(Rect(left, 0f, left + w, h), CornerRadius(r)))
    }
}

/** Jam untuk posisi lagu: hanya berdetak saat dibutuhkan (lagu diputar dan ada lirik/panel terbuka). */
@Composable
private fun rememberClock(running: Boolean): State<Long> {
    val now = remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(running) {
        now.longValue = SystemClock.elapsedRealtime()
        while (running) {
            delay(100)
            now.longValue = SystemClock.elapsedRealtime()
        }
    }
    return now
}

/**
 * Animasi hanya mengubah properti layer (outline, alpha, skala), bukan ukuran layout,
 * jadi tiap frame cukup digambar ulang tanpa measure/layout ulang.
 * onTarget: ukuran pil tujuan, dipakai jendela sentuh (tidak terlihat) supaya seukuran pil.
 */
@Composable
fun Panon(anchor: Anchor, expanded: MutableState<Boolean>, onTarget: (DpSize) -> Unit) {
    val track by MediaHub.track.collectAsState()
    val lyrics by LyricsHub.lyrics.collectAsState()
    val pill by PillHub.current.collectAsState()
    val mode = when {
        track != null && expanded.value -> Mode.Expanded
        pill != null -> Mode.Pill
        track == null -> Mode.Idle
        else -> Mode.Compact
    }
    // Pill terakhir tetap digambar selama memudar keluar.
    var lastPill by remember { mutableStateOf<Pill?>(null) }
    LaunchedEffect(pill) { if (pill != null) lastPill = pill }
    val shownPill = pill ?: lastPill
    LaunchedEffect(track == null) { if (track == null) expanded.value = false }
    LaunchedEffect(mode) {
        if (mode == Mode.Expanded) {
            delay(8_000)
            expanded.value = false
        }
    }

    val t = track
    val synced = lyrics?.takeIf { it.synced }
    val playing = t?.playing == true
    // Pil lirik hanya saat lagu diputar; saat dijeda kembali ke pil biasa.
    val lyricPill = synced != null && playing
    val lyricPanel = synced != null

    val clock = rememberClock(running = playing && (synced != null || mode == Mode.Expanded))
    val lineIndex by remember(t, synced) {
        derivedStateOf { if (t == null) null else synced?.indexAt(t.positionNow(clock.value) + LYRIC_LEAD_MS) }
    }

    val lyricsHere = if (mode == Mode.Expanded) lyricPanel else lyricPill
    val activePill = pill
    val target = if (mode == Mode.Pill && activePill != null) pillSize(activePill, anchor) else sizeOf(mode, anchor, lyricsHere)
    val corner = if (mode == Mode.Pill && activePill != null) pillCorner(activePill, anchor) else cornerOf(mode, anchor, lyricsHere)
    LaunchedEffect(target) { onTarget(target) }

    // Pegas lembut dengan sedikit pantulan, mirip island iPhone.
    val fluid = spring<Dp>(dampingRatio = 0.7f, stiffness = 320f)
    val w = animateDpAsState(target.width, fluid, label = "w")
    val h = animateDpAsState(target.height, fluid, label = "h")
    val r = animateDpAsState(corner, fluid, label = "r")
    val pillAlpha = animateFloatAsState(
        if (mode == Mode.Pill) 1f else 0f,
        if (mode == Mode.Pill) tween(220, delayMillis = 90) else tween(90), label = "pill",
    )
    val showPill by remember { derivedStateOf { pillAlpha.value > 0.01f } }
    val context = LocalContext.current

    val compactAlpha = animateFloatAsState(
        if (mode == Mode.Compact) 1f else 0f,
        if (mode == Mode.Compact) tween(220, delayMillis = 90) else tween(80), label = "c",
    )
    val panelAlpha = animateFloatAsState(
        if (mode == Mode.Expanded) 1f else 0f,
        if (mode == Mode.Expanded) tween(240, delayMillis = 80) else tween(90), label = "p",
    )
    val showCompact by remember { derivedStateOf { compactAlpha.value > 0.01f } }
    val showPanel by remember { derivedStateOf { panelAlpha.value > 0.01f } }
    val preset by Prefs.preset.collectAsState()
    val auroraOn by Prefs.aurora.flow.collectAsState()
    val albumColor = t?.accent?.let { Color(it) } ?: Fallback
    // Stealth: semua aksen putih, tanpa warna album.
    val accent = if (preset == Preset.Stealth) Color.White else albumColor
    val aurora = t?.palette?.map { Color(it) }.orEmpty().ifEmpty { listOf(albumColor) }
    val showAurora = auroraOn && preset != Preset.Stealth

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .padding(top = anchor.topGap)
                .requiredSize(PanelSize)
                .graphicsLayer {
                    shape = PillShape(w.value.toPx(), h.value.toPx(), r.value.toPx())
                    clip = true
                }
                .background(Color.Black)
                .drawWithContent {
                    drawContent()
                    if (preset == Preset.Neon) drawNeonEdge(albumColor, w.value.toPx(), h.value.toPx(), r.value.toPx())
                },
        ) {
            if (t != null && showAurora) Aurora(aurora, playing, w, h, Modifier.matchParentSize())

            // Panel selalu disiapkan (alpha 0) supaya saat diketuk tidak ada biaya komposisi pertama.
            if (t != null) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(sizeOf(Mode.Expanded, anchor, lyricPanel))
                        .graphicsLayer {
                            alpha = panelAlpha.value
                            val s = 0.94f + 0.06f * panelAlpha.value
                            scaleX = s
                            scaleY = s
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        }
                        .clickable(
                            remember { MutableInteractionSource() }, indication = null, enabled = showPanel,
                        ) { expanded.value = false },
                ) {
                    Expanded(t, accent, synced, lineIndex, clock, active = mode == Mode.Expanded)
                }
            }
            // Pil ringkas di ATAS panel: Compose memberi sentuhan ke lapisan teratas,
            // jadi panel yang tak terlihat tidak boleh menutupinya.
            if (showCompact && t != null) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(sizeOf(Mode.Compact, anchor, lyricPill))
                        .graphicsLayer { alpha = compactAlpha.value }
                        .clickable(remember { MutableInteractionSource() }, indication = null) {
                            expanded.value = true
                        },
                ) {
                    Compact(t, accent, anchor.pillHeight, if (lyricPill) synced else null, lineIndex)
                }
            }
            // Pill paling atas.
            val p = shownPill
            if (showPill && p != null) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(pillSize(p, anchor))
                        .graphicsLayer { alpha = pillAlpha.value }
                        .clickable(remember { MutableInteractionSource() }, indication = null) {
                            if (p is Pill.Notice) p.intent?.let { openNotice(context, it) }
                            PillHub.dismiss()
                        },
                ) {
                    PillContent(p, anchor.pillHeight)
                }
            }
        }
    }
}

/**
 * Ukuran pil lirik. Cover dan visualizer diberi jarak yang SAMA dari tepi atas dan samping,
 * jadi keduanya duduk simetris di dalam lengkung sudut pil (tidak menempel ke sudut).
 */
private object LyricPill {
    val inset = 11.dp          // jarak dari tepi atas dan kiri/kanan
    val icon = 22.dp           // tinggi cover dan baris visualizer
    val gap = 4.dp
    val line = 18.dp
    val bottom = 9.dp
    val height = inset + icon + gap + line + bottom
    val corner = 24.dp
}

@Composable
private fun Compact(t: Track, accent: Color, pillHeight: Dp, lyrics: Lyrics?, index: Int?) {
    if (lyrics == null) {
        // Pil biasa: cover dan visualizer berpusat di tengah ujung bulat kiri dan kanan.
        val cap = pillHeight / 2
        val art = pillHeight - 8.dp
        val bars = DpSize(18.dp, 12.dp)
        Row(
            Modifier.fillMaxSize().padding(start = cap - art / 2, end = cap - bars.width / 2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Artwork(t.art, accent, art, art / 3)
            Spacer(Modifier.weight(1f))
            Bars(accent, t.playing, Modifier.size(bars))
        }
        return
    }
    Column(
        Modifier.fillMaxSize().padding(
            start = LyricPill.inset, end = LyricPill.inset, top = LyricPill.inset, bottom = LyricPill.bottom,
        ),
    ) {
        Row(Modifier.fillMaxWidth().height(LyricPill.icon), verticalAlignment = Alignment.CenterVertically) {
            Artwork(t.art, accent, LyricPill.icon, 7.dp)
            Spacer(Modifier.weight(1f))
            Bars(accent, t.playing, Modifier.size(LyricPill.icon, 14.dp))
        }
        Spacer(Modifier.height(LyricPill.gap))
        LyricLine(
            text = index?.let { lyrics.lines[it].text }.orEmpty(),
            key = index ?: -1,
            style = TextStyle(Color.White, 13.sp, FontWeight.Medium, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth().height(LyricPill.line).padding(horizontal = 6.dp),
        )
    }
}

private val Green = Color(0xFF30D158)
private val Blue = Color(0xFF0A84FF)

/** Isi pill. Tata letak mengikuti pil lirik: ikon di baris atas (menghindari kamera), teks di bawah. */
@Composable
private fun PillContent(p: Pill, pillHeight: Dp) {
    when (p) {
        is Pill.Charging -> {
            val cap = pillHeight / 2
            Row(
                Modifier.fillMaxSize().padding(start = cap - 7.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(14.dp, 18.dp)) { drawBolt(Green) }
                Spacer(Modifier.weight(1f))
                BasicText("${p.level}%", style = TextStyle(Green, 13.sp, FontWeight.SemiBold))
            }
        }
        is Pill.Device -> Column(
            Modifier.fillMaxSize().padding(
                start = LyricPill.inset, end = LyricPill.inset, top = LyricPill.inset, bottom = LyricPill.bottom,
            ),
        ) {
            Row(Modifier.fillMaxWidth().height(LyricPill.icon), verticalAlignment = Alignment.CenterVertically) {
                BasicText("🎧", style = TextStyle(fontSize = 15.sp))
                Spacer(Modifier.weight(1f))
                BasicText("Terhubung", style = TextStyle(Blue, 11.sp, FontWeight.Medium))
            }
            Spacer(Modifier.height(LyricPill.gap))
            BasicText(
                p.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = TextStyle(Color.White, 13.sp, FontWeight.Medium, textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth().height(LyricPill.line).padding(horizontal = 6.dp),
            )
        }
        is Pill.Notice -> Column(Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 11.dp)) {
            Row(Modifier.fillMaxWidth().height(22.dp), verticalAlignment = Alignment.CenterVertically) {
                Artwork(p.icon, Dim, 22.dp, 6.dp)
                Spacer(Modifier.weight(1f))
                BasicText(
                    p.appLabel, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(Dim, 11.sp, textAlign = TextAlign.End),
                    modifier = Modifier.width(110.dp),
                )
            }
            Spacer(Modifier.height(5.dp))
            BasicText(
                p.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = TextStyle(Color.White, 13.sp, FontWeight.SemiBold),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            )
            BasicText(
                p.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = TextStyle(Dim, 12.sp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
    }
}

private fun DrawScope.drawBolt(color: Color) {
    val w = size.width
    val h = size.height
    drawPath(Path().apply {
        moveTo(w * 0.62f, 0f); lineTo(w * 0.08f, h * 0.57f); lineTo(w * 0.46f, h * 0.57f)
        lineTo(w * 0.36f, h); lineTo(w * 0.92f, h * 0.42f); lineTo(w * 0.54f, h * 0.42f); close()
    }, color)
}

/** Buka notifikasi. Android 14 mewajibkan pengirim mengizinkan aktivitas dimulai dari latar. */
private fun openNotice(context: Context, pi: PendingIntent) {
    runCatching {
        val opts = if (Build.VERSION.SDK_INT >= 34) {
            ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                .toBundle()
        } else null
        pi.send(context, 0, null, null, null, null, opts)
    }
}

/** Satu baris lirik yang bergeser ke atas saat berganti. Baris kosong (jeda) tampil sebagai ♪. */
@Composable
private fun LyricLine(text: String, key: Int, style: TextStyle, modifier: Modifier) {
    AnimatedContent(
        targetState = key to text.ifBlank { "♪" },
        transitionSpec = {
            (slideInVertically(tween(260)) { it / 2 } + fadeIn(tween(260))) togetherWith
                (slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(160))) using null
        },
        modifier = modifier,
        contentAlignment = Alignment.Center,
        label = "line",
    ) { (_, line) ->
        BasicText(line, maxLines = 1, overflow = TextOverflow.Ellipsis, style = style, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun Expanded(t: Track, accent: Color, lyrics: Lyrics?, index: Int?, clock: State<Long>, active: Boolean) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Artwork(t.art, accent, 52.dp, 14.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                BasicText(
                    t.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(Color.White, 15.sp, FontWeight.SemiBold),
                )
                BasicText(
                    t.artist, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(Dim, 13.sp),
                )
            }
            Bars(accent, t.playing && active, Modifier.size(22.dp, 16.dp))
        }
        if (lyrics != null) {
            Spacer(Modifier.height(10.dp))
            LyricBlock(lyrics, index)
        }
        Spacer(Modifier.height(10.dp))
        Progress(t, clock, accent, active)
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Glyph(GlyphKind.Previous, 20.dp) { MediaHub.previous() }
            Glyph(if (t.playing) GlyphKind.Pause else GlyphKind.Play, 26.dp) { MediaHub.toggle() }
            Glyph(GlyphKind.Next, 20.dp) { MediaHub.next() }
        }
    }
}

/** Tiga baris: sebelumnya (redup), sekarang (terang), berikutnya (redup). */
@Composable
private fun LyricBlock(lyrics: Lyrics, index: Int?) {
    val lines = lyrics.lines
    fun at(i: Int) = lines.getOrNull(i)?.text.orEmpty()
    val i = index ?: -1
    Column(Modifier.fillMaxWidth().height(58.dp), verticalArrangement = Arrangement.Center) {
        val small = TextStyle(Dim, 12.sp, textAlign = TextAlign.Center)
        LyricLine(at(i - 1), i - 1, small, Modifier.fillMaxWidth().height(17.dp))
        LyricLine(
            if (index == null) "" else at(i), i,
            TextStyle(Color.White, 15.sp, FontWeight.SemiBold, textAlign = TextAlign.Center),
            Modifier.fillMaxWidth().height(24.dp),
        )
        LyricLine(at(i + 1), i + 1, small, Modifier.fillMaxWidth().height(17.dp))
    }
}

@Composable
private fun Progress(t: Track, clock: State<Long>, accent: Color, active: Boolean) {
    val duration = t.durationMs
    // Panel tersembunyi tidak membaca jam, jadi tidak ikut recompose 10×/detik.
    val pos = if (active) t.positionNow(clock.value) else t.positionNow()
    val frac = if (duration > 0) (pos.toFloat() / duration).coerceIn(0f, 1f) else 0f
    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicText(clockText(pos), style = TextStyle(Dim, 11.sp))
        Box(
            Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
                .height(18.dp)
                .pointerInput(duration) {
                    detectTapGestures { o ->
                        if (duration > 0) MediaHub.seekTo((o.x / size.width * duration).toLong())
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(Color(0xFF2C2C30)))
            Box(Modifier.fillMaxWidth(frac).height(4.dp).clip(CircleShape).background(accent))
        }
        BasicText("-" + clockText((duration - pos).coerceAtLeast(0)), style = TextStyle(Dim, 11.sp))
    }
}

private fun clockText(ms: Long): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

/**
 * Aurora: cahaya lembut warna album di bagian bawah Panon, seperti ABRA desktop.
 * Membaca ukuran pil saat menggambar saja, jadi tidak memicu recomposition.
 */
@Composable
private fun Aurora(colors: List<Color>, playing: Boolean, w: State<Dp>, h: State<Dp>, modifier: Modifier) {
    if (playing) {
        val wave = rememberInfiniteTransition(label = "aurora")
        val phase = wave.animateFloat(
            0f, (2 * PI).toFloat(),
            infiniteRepeatable(tween(7000, easing = LinearEasing), RepeatMode.Restart), label = "phase",
        )
        Canvas(modifier) { drawAurora(colors, phase.value, w.value.toPx(), h.value.toPx()) }
    } else {
        Canvas(modifier) { drawAurora(colors, 0f, w.value.toPx(), h.value.toPx()) }
    }
}

/** Neon: garis tepi warna album dengan cahaya lembut ke dalam (di luar pil sudah terpotong clip). */
private fun DrawScope.drawNeonEdge(color: Color, w: Float, h: Float, r: Float) {
    val left = (size.width - w) / 2f
    val glow = 6.dp.toPx()
    val line = 1.5.dp.toPx()
    drawRoundRect(
        color.copy(alpha = 0.28f), Offset(left, 0f), Size(w, h), CornerRadius(r), style = Stroke(glow),
    )
    drawRoundRect(
        color, Offset(left + line / 2, line / 2), Size(w - line, h - line), CornerRadius((r - line / 2).coerceAtLeast(0f)),
        style = Stroke(line),
    )
}

private fun DrawScope.drawAurora(colors: List<Color>, phase: Float, w: Float, h: Float) {
    val left = (size.width - w) / 2f
    val radius = h * 0.85f + w * 0.12f
    colors.take(3).forEachIndexed { i, c ->
        val cx = left + w * (0.2f + 0.3f * i) + sin(phase + i * 2.1f) * w * 0.12f
        val cy = h * (1.05f + 0.06f * sin(phase * 2 + i))
        drawCircle(
            Brush.radialGradient(listOf(c.copy(alpha = 0.38f), Color.Transparent), Offset(cx, cy), radius),
            radius, Offset(cx, cy),
        )
    }
}

@Composable
private fun Artwork(art: Bitmap?, accent: Color, size: Dp, corner: Dp) {
    val shape = RoundedCornerShape(corner)
    if (art != null) {
        val img = remember(art) { art.asImageBitmap() }
        Image(img, null, Modifier.size(size).clip(shape), contentScale = ContentScale.Crop)
    } else {
        Box(Modifier.size(size).clip(shape).background(accent.copy(alpha = 0.6f)))
    }
}

/** Visualizer ringan: 4 batang bergerak saat lagu diputar, diam (tanpa animasi) saat dijeda. */
@Composable
private fun Bars(color: Color, playing: Boolean, modifier: Modifier) {
    if (playing) BarsLive(color, modifier) else BarsStill(color, modifier)
}

@Composable
private fun BarsStill(color: Color, modifier: Modifier) {
    Canvas(modifier) { drawBars(color, List(4) { 0.25f }) }
}

@Composable
private fun BarsLive(color: Color, modifier: Modifier) {
    val beat = rememberInfiniteTransition(label = "bars")
    val speeds = intArrayOf(420, 560, 380, 500)
    val levels = speeds.mapIndexed { i, ms ->
        beat.animateFloat(
            initialValue = 0.25f + 0.1f * i,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(ms), RepeatMode.Reverse),
            label = "bar$i",
        )
    }
    Canvas(modifier) { drawBars(color, levels.map { it.value }) }
}

private fun DrawScope.drawBars(color: Color, levels: List<Float>) {
    val n = levels.size
    val gap = size.width * 0.12f
    val w = (size.width - gap * (n - 1)) / n
    levels.forEachIndexed { i, s ->
        val h = size.height * s
        drawRoundRect(color, Offset(i * (w + gap), (size.height - h) / 2), Size(w, h), CornerRadius(w / 2))
    }
}

private enum class GlyphKind { Play, Pause, Next, Previous }

@Composable
private fun Glyph(kind: GlyphKind, size: Dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size + 20.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) { drawGlyph(kind) }
    }
}

private fun DrawScope.drawGlyph(kind: GlyphKind) {
    val w = size.width
    val h = size.height
    val white = Color.White
    fun tri(x0: Float, x1: Float) = Path().apply {
        moveTo(w * x0, h * 0.12f); lineTo(w * x1, h * 0.5f); lineTo(w * x0, h * 0.88f); close()
    }
    when (kind) {
        GlyphKind.Play -> drawPath(tri(0.2f, 0.9f), white)
        GlyphKind.Pause -> {
            val r = CornerRadius(w * 0.06f)
            drawRoundRect(white, Offset(w * 0.18f, h * 0.1f), Size(w * 0.22f, h * 0.8f), r)
            drawRoundRect(white, Offset(w * 0.6f, h * 0.1f), Size(w * 0.22f, h * 0.8f), r)
        }
        GlyphKind.Next -> {
            drawPath(tri(0.08f, 0.72f), white)
            drawRect(white, Offset(w * 0.76f, h * 0.12f), Size(w * 0.14f, h * 0.76f))
        }
        GlyphKind.Previous -> {
            drawPath(Path().apply {
                moveTo(w * 0.92f, h * 0.12f); lineTo(w * 0.28f, h * 0.5f); lineTo(w * 0.92f, h * 0.88f); close()
            }, white)
            drawRect(white, Offset(w * 0.1f, h * 0.12f), Size(w * 0.14f, h * 0.76f))
        }
    }
}
