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
import dev.kreativa.panon.sessions.Phase
import dev.kreativa.panon.sessions.Session
import dev.kreativa.panon.sessions.Sessions
import android.media.AudioManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import dev.kreativa.panon.overlay.Screen
import android.animation.ValueAnimator
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import dev.kreativa.panon.shortcuts.Action
import dev.kreativa.panon.shortcuts.FavoriteApp
import dev.kreativa.panon.shortcuts.Shortcuts
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.StrokeCap
import dev.kreativa.panon.settings.Preview
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalConfiguration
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

private enum class Mode { Idle, Compact, Session, Pill, Expanded }

/** Isi panel terbuka: musik, sesi timer/fokus yang berjalan, atau panel cepat untuk memulai sesi. */
private enum class PanelKind { Music, Session, Quick, Shortcuts }

private val Fallback = Color(0xFF0A84FF)
private val Dim = Color(0xFF9A9AA0)
private val Orange = Color(0xFFFF9F0A)
private val Chip = Color(0xFF2C2C30)

private fun phaseColor(p: Phase) = when (p) {
    Phase.Timer -> Orange
    Phase.Focus -> Color(0xFF30D158)
    Phase.Break -> Color(0xFF0A84FF)
}

/** Lirik ditampilkan sedikit lebih awal supaya terasa pas dengan suara. */
private const val LYRIC_LEAD_MS = 150L

/** Ukuran dasar panel terbuka dengan lirik (sebelum skala pengguna). */
val PanelSize = DpSize(344.dp, 224.dp)

/** Tinggi jendela gambar: cukup untuk panel terbesar + geser vertikal terjauh. Lebarnya selebar layar. */
val DrawHeight = 224.dp * 1.3f + 60.dp + 40.dp

private fun sizeOf(mode: Mode, anchor: Anchor, lyrics: Boolean): DpSize = when (mode) {
    Mode.Idle -> DpSize(anchor.idleWidth, anchor.pillHeight)
    Mode.Compact -> if (lyrics) DpSize(300.dp, LyricPill.height) else DpSize(214.dp, anchor.pillHeight)
    Mode.Session -> DpSize(214.dp, anchor.pillHeight)
    Mode.Expanded -> if (lyrics) PanelSize else DpSize(PanelSize.width, 160.dp)
    Mode.Pill -> DpSize(214.dp, anchor.pillHeight) // diganti pillSize() saat ada pill
}

private fun panelSize(kind: PanelKind, lyrics: Boolean): DpSize = when (kind) {
    PanelKind.Music -> if (lyrics) PanelSize else DpSize(PanelSize.width, 160.dp)
    PanelKind.Session -> DpSize(PanelSize.width, 172.dp)
    PanelKind.Quick -> DpSize(PanelSize.width, 172.dp)
    PanelKind.Shortcuts -> DpSize(PanelSize.width, if (Shortcuts.favorites.value.isEmpty()) 136.dp else 178.dp)
}

private fun pillSize(p: Pill, anchor: Anchor): DpSize = when (p) {
    is Pill.Notice -> DpSize(316.dp, 86.dp)
    is Pill.Charging -> DpSize(214.dp, anchor.pillHeight)
    is Pill.Device -> DpSize(300.dp, LyricPill.height)
    is Pill.Done -> DpSize(300.dp, 86.dp)
    is Pill.Battery -> DpSize(300.dp, LyricPill.height)
    is Pill.Ringer -> DpSize(214.dp, anchor.pillHeight)
}

private fun pillCorner(p: Pill, anchor: Anchor): Dp = when (p) {
    is Pill.Notice, is Pill.Done -> 28.dp
    is Pill.Charging, is Pill.Ringer -> anchor.pillHeight / 2
    is Pill.Device, is Pill.Battery -> LyricPill.corner
}

private fun cornerOf(mode: Mode, anchor: Anchor, lyrics: Boolean): Dp = when {
    mode == Mode.Expanded -> 34.dp
    mode == Mode.Compact && lyrics -> LyricPill.corner
    else -> anchor.pillHeight / 2
}

/** Area sentuh untuk jendela sentuh (tidak terlihat), dalam dp relatif terhadap kamera. */
data class TouchTarget(val width: Dp, val height: Dp, val x: Dp, val y: Dp)

/** Skala dan geser dari Pengaturan, untuk saat diam atau saat terbuka. */
private data class Layout(val sx: Float, val sy: Float, val dx: Dp, val dy: Dp)

/**
 * Bentuk Panon di koordinat jendela gambar. top/rTop dianimasikan untuk mode Visor
 * (menempel ke tepi atas, sudut atas tegak).
 */
private data class PanonShape(
    val left: Float, val top: Float, val w: Float, val h: Float, val rTop: Float, val rBottom: Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Rounded(
            RoundRect(
                Rect(left, top, left + w, top + h),
                topLeft = CornerRadius(rTop), topRight = CornerRadius(rTop),
                bottomRight = CornerRadius(rBottom), bottomLeft = CornerRadius(rBottom),
            ),
        )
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
 * Jam bersama untuk animasi ambient (Aurora, visualizer), 30 fps, bukan mengikuti refresh rate layar (90 Hz).
 * Hanya berdetak saat dibutuhkan; saat berhenti, gambar diam di posisi terakhir.
 */
private val LocalAmbient = staticCompositionLocalOf<State<Long>> { mutableLongStateOf(0L) }

@Composable
private fun rememberAmbientClock(running: Boolean): State<Long> {
    val t = remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    LaunchedEffect(running) {
        while (running) {
            t.longValue = SystemClock.uptimeMillis()
            delay(33)
        }
    }
    return t
}

/** Jam dinding untuk sesi timer/fokus (waktu berakhirnya disimpan sebagai jam dinding). */
@Composable
private fun rememberWallClock(running: Boolean): State<Long> {
    val now = remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(running) {
        now.longValue = System.currentTimeMillis()
        while (running) {
            delay(250)
            now.longValue = System.currentTimeMillis()
        }
    }
    return now
}

private fun countdown(ms: Long): String {
    val s = (ms + 999) / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

/**
 * Semua animasi (ukuran, posisi, sudut, mode Visor) hanya mengubah properti layer dan gambar,
 * bukan layout dan bukan ukuran jendela, jadi tiap frame cukup digambar ulang.
 * onTarget: area sentuh tujuan untuk jendela sentuh.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Panon(
    anchor: Anchor,
    expanded: MutableState<Boolean>,
    shortcuts: MutableState<Boolean>,
    onTarget: (TouchTarget) -> Unit,
) {
    val favorites by Shortcuts.favorites.collectAsState()
    val track by MediaHub.track.collectAsState()
    val lyrics by LyricsHub.lyrics.collectAsState()
    val pill by PillHub.current.collectAsState()
    val session by Sessions.current.collectAsState()
    val previewOpen by Preview.open.collectAsState()
    val screenOn by Screen.on.collectAsState()
    val landscape by Screen.landscape.collectAsState()
    val locked by Screen.locked.collectAsState()
    val showOnLock by Prefs.showOnLock.flow.collectAsState()
    // Sembunyi saat landscape (kamera pindah ke samping; video/game layar penuh) atau terkunci (kalau dimatikan).
    val hidden = !previewOpen && (landscape || (locked && !showOnLock))
    LaunchedEffect(hidden) {
        if (hidden) {
            expanded.value = false
            shortcuts.value = false
        }
    }
    val mode = when {
        previewOpen || expanded.value || shortcuts.value -> Mode.Expanded
        pill != null -> Mode.Pill
        session != null -> Mode.Session
        track == null -> Mode.Idle
        else -> Mode.Compact
    }
    val panel = when {
        shortcuts.value && !previewOpen -> PanelKind.Shortcuts
        session != null -> PanelKind.Session
        track != null -> PanelKind.Music
        else -> PanelKind.Quick
    }
    // Pill terakhir tetap digambar selama memudar keluar.
    var lastPill by remember { mutableStateOf<Pill?>(null) }
    LaunchedEffect(pill) {
        if (pill != null) lastPill = pill
        // Timer habis / ganti fokus-istirahat harus terlihat: tutup panel yang sedang terbuka.
        if (pill is Pill.Done && !Preview.open.value) {
            expanded.value = false
            shortcuts.value = false
        }
    }
    val shownPill = pill ?: lastPill
    LaunchedEffect(mode, previewOpen, panel) {
        if (mode == Mode.Expanded && !previewOpen) {
            delay(if (panel == PanelKind.Music) 8_000 else 12_000)
            expanded.value = false
            shortcuts.value = false
        }
    }

    val t = track
    val s = session
    val synced = lyrics?.takeIf { it.synced }
    val playing = t?.playing == true
    // Pil lirik hanya saat lagu diputar; saat dijeda kembali ke pil biasa.
    val lyricPill = synced != null && playing
    val lyricPanel = synced != null

    val clock = rememberClock(running = screenOn && playing && (synced != null || mode == Mode.Expanded))
    val lineIndex by remember(t, synced) {
        derivedStateOf { if (t == null) null else synced?.indexAt(t.positionNow(clock.value) + LYRIC_LEAD_MS) }
    }
    val wall = rememberWallClock(running = screenOn && s != null && !s.paused && (mode == Mode.Session || mode == Mode.Expanded))
    // Animasi ambient hanya saat layar menyala, lagu diputar, dan animasi sistem tidak dimatikan.
    val motion = remember(screenOn) { ValueAnimator.areAnimatorsEnabled() }
    val ambient = rememberAmbientClock(screenOn && !hidden && motion && playing && (mode == Mode.Compact || mode == Mode.Expanded))

    // Pengaturan tampilan, ukuran, dan posisi.
    val auroraOn by Prefs.aurora.flow.collectAsState()
    val shadowOn by Prefs.shadow.flow.collectAsState()
    val idle = Layout(
        Prefs.idleWidth.flow.collectAsState().value, Prefs.idleHeight.flow.collectAsState().value,
        Prefs.idleX.flow.collectAsState().value.dp, Prefs.idleY.flow.collectAsState().value.dp,
    )
    val open = Layout(
        Prefs.openWidth.flow.collectAsState().value, Prefs.openHeight.flow.collectAsState().value,
        Prefs.openX.flow.collectAsState().value.dp, Prefs.openY.flow.collectAsState().value.dp,
    )
    val screenW = LocalConfiguration.current.screenWidthDp.dp

    fun scaled(base: DpSize, l: Layout, isOpen: Boolean) = DpSize(
        (base.width * l.sx).coerceAtMost(screenW - if (isOpen) 8.dp else 16.dp),
        base.height * l.sy,
    )

    val isOpen = mode == Mode.Expanded
    val lay = if (isOpen) open else idle
    val lyricsHere = if (isOpen) lyricPanel else lyricPill
    val activePill = pill
    val base = when {
        mode == Mode.Pill && activePill != null -> pillSize(activePill, anchor)
        mode == Mode.Expanded -> panelSize(panel, lyricPanel)
        else -> sizeOf(mode, anchor, lyricsHere)
    }
    val baseCorner = if (mode == Mode.Pill && activePill != null) pillCorner(activePill, anchor) else cornerOf(mode, anchor, lyricsHere)
    val target = scaled(base, lay, isOpen)
    val corner = (baseCorner * lay.sy).coerceAtMost(target.height / 2)
    val offX = lay.dx
    val offY = lay.dy

    LaunchedEffect(target, offX, offY, hidden) {
        onTarget(if (hidden) TouchTarget(0.dp, 0.dp, 0.dp, 0.dp) else TouchTarget(target.width, anchor.topGap + target.height, offX, offY))
    }
    val shown = animateFloatAsState(if (hidden) 0f else 1f, tween(if (hidden) 120 else 220), label = "shown")

    // Pegas lembut dengan sedikit pantulan, mirip island iPhone.
    val fluid = spring<Dp>(dampingRatio = 0.7f, stiffness = 320f)
    val w = animateDpAsState(target.width, fluid, label = "w")
    val h = animateDpAsState(target.height, fluid, label = "h")
    val r = animateDpAsState(corner, fluid, label = "r")
    val x = animateDpAsState(offX, fluid, label = "x")
    val y = animateDpAsState(offY, fluid, label = "y")

    fun fade(on: Boolean, label: String) =
        if (on) tween<Float>(220, delayMillis = 90) else tween(80)

    val pillAlpha = animateFloatAsState(if (mode == Mode.Pill) 1f else 0f, fade(mode == Mode.Pill, ""), label = "pill")
    val compactAlpha = animateFloatAsState(if (mode == Mode.Compact) 1f else 0f, fade(mode == Mode.Compact, ""), label = "c")
    val sessionAlpha = animateFloatAsState(if (mode == Mode.Session) 1f else 0f, fade(mode == Mode.Session, ""), label = "s")
    val panelAlpha = animateFloatAsState(
        if (mode == Mode.Expanded) 1f else 0f,
        if (mode == Mode.Expanded) tween(240, delayMillis = 80) else tween(90), label = "p",
    )
    val showPill by remember { derivedStateOf { pillAlpha.value > 0.01f } }
    val showCompact by remember { derivedStateOf { compactAlpha.value > 0.01f } }
    val showSession by remember { derivedStateOf { sessionAlpha.value > 0.01f } }
    val showPanel by remember { derivedStateOf { panelAlpha.value > 0.01f } }
    val context = LocalContext.current

    val albumColor = t?.accent?.let { Color(it) } ?: Fallback
    val accent = albumColor
    val aurora = t?.palette?.map { Color(it) }.orEmpty().ifEmpty { listOf(albumColor) }
    val anchorX = anchor.offsetX.toFloat()
    val collapse = {
        expanded.value = false
        shortcuts.value = false
    }
    // Tahan pil: panel shortcut, dengan getar singkat sebagai tanda.
    val haptic = LocalHapticFeedback.current
    val nudge = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val openShortcuts = {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        shortcuts.value = true
    }

    CompositionLocalProvider(LocalAmbient provides ambient) {
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = shown.value }) {
    // Bayangan di luar pil (tidak ikut terpotong bentuk pil) untuk kesan kedalaman.
    if (shadowOn) {
        Canvas(Modifier.fillMaxSize()) {
            val ww = w.value.toPx()
            val left = size.width / 2f + anchorX + x.value.toPx() - ww / 2f
            drawSoftShadow(left, anchor.topGap.toPx() + y.value.toPx(), ww, h.value.toPx(), r.value.toPx())
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                val ww = w.value.toPx()
                val left = size.width / 2f + anchorX + x.value.toPx() - ww / 2f
                val top = anchor.topGap.toPx() + y.value.toPx()
                shape = PanonShape(left, top, ww, h.value.toPx(), r.value.toPx(), r.value.toPx())
                clip = true
            }
            .background(Color.Black),
    ) {
        // Isi digeser ke posisi pil.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = anchorX + x.value.toPx()
                    translationY = anchor.topGap.toPx() + y.value.toPx()
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            if (t != null && auroraOn && s == null) Aurora(aurora, playing, w, h, Modifier.matchParentSize())

            // Saat diam: ketuk Panon untuk panel cepat (mulai timer atau sesi fokus).
            if (mode == Mode.Idle) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(target)
                        .combinedClickable(
                            remember { MutableInteractionSource() }, indication = null,
                            onLongClick = openShortcuts,
                        ) { expanded.value = true },
                )
            }

            // Panel musik selalu disiapkan (alpha 0) supaya saat diketuk tidak ada biaya komposisi pertama.
            if (t != null) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(scaled(panelSize(PanelKind.Music, lyricPanel), open, true))
                        .graphicsLayer {
                            val a = if (panel == PanelKind.Music) panelAlpha.value else 0f
                            alpha = a
                            val k = 0.94f + 0.06f * a
                            scaleX = k
                            scaleY = k
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        }
                        .clickable(
                            remember { MutableInteractionSource() }, indication = null,
                            enabled = showPanel && panel == PanelKind.Music,
                        ) { collapse() },
                ) {
                    Expanded(t, accent, synced, lineIndex, clock, active = mode == Mode.Expanded && panel == PanelKind.Music) {
                        collapse()
                        MediaHub.openPlayer(context)
                    }
                }
            }
            if (showPanel && panel != PanelKind.Music) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(scaled(panelSize(panel, false), open, true))
                        .graphicsLayer {
                            alpha = panelAlpha.value
                            val k = 0.94f + 0.06f * panelAlpha.value
                            scaleX = k
                            scaleY = k
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        }
                        .clickable(remember { MutableInteractionSource() }, indication = null) { collapse() },
                ) {
                    when {
                        panel == PanelKind.Shortcuts -> ShortcutsPanel(favorites, collapse)
                        panel == PanelKind.Session && s != null -> SessionPanel(s, wall, collapse)
                        else -> QuickPanel(collapse)
                    }
                }
            }
            // Pil ringkas di ATAS panel: Compose memberi sentuhan ke lapisan teratas,
            // jadi panel yang tak terlihat tidak boleh menutupinya.
            if (showCompact && t != null) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(scaled(sizeOf(Mode.Compact, anchor, lyricPill), idle, false))
                        .graphicsLayer {
                            alpha = compactAlpha.value
                            translationX = nudge.value
                        }
                        .swipeGestures(
                            onLeft = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); MediaHub.next() },
                            onRight = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); MediaHub.previous() },
                            nudge = nudge, scope = scope,
                        )
                        .combinedClickable(
                            remember { MutableInteractionSource() }, indication = null,
                            onLongClick = openShortcuts,
                        ) { expanded.value = true }
                        .semantics {
                            contentDescription = "Sedang diputar: ${t.title}, ${t.artist}. Ketuk untuk membuka, geser untuk ganti lagu."
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Compact(t, accent, anchor.pillHeight * idle.sy, if (lyricPill) synced else null, lineIndex)
                }
            }
            if (showSession && s != null) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(scaled(sizeOf(Mode.Session, anchor, false), idle, false))
                        .graphicsLayer { alpha = sessionAlpha.value }
                        .combinedClickable(
                            remember { MutableInteractionSource() }, indication = null,
                            onLongClick = openShortcuts,
                        ) { expanded.value = true }
                        .semantics { contentDescription = "Timer berjalan, sisa ${countdown(s.left())}. Ketuk untuk kontrol." },
                ) {
                    SessionPill(s, wall, anchor.pillHeight * idle.sy)
                }
            }
            // Pill paling atas.
            val p = shownPill
            if (showPill && p != null) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(scaled(pillSize(p, anchor), idle, false))
                        .graphicsLayer { alpha = pillAlpha.value }
                        .clickable(remember { MutableInteractionSource() }, indication = null) {
                            if (p is Pill.Notice) p.intent?.let { openNotice(context, it) }
                            PillHub.dismiss()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    PillContent(p, anchor.pillHeight * idle.sy)
                }
            }
        }
    }
    }
    }
}

/** Pil sesi: cincin progres di kiri (ujung bulat), sisa waktu di kanan. */
@Composable
private fun SessionPill(s: Session, wall: State<Long>, pillHeight: Dp) {
    val color = phaseColor(s.phase)
    val cap = pillHeight / 2
    val ring = pillHeight - 10.dp
    Row(
        Modifier.fillMaxSize().padding(start = cap - ring / 2, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(ring)) { drawRing(color, s.progress(wall.value), 2.5.dp.toPx()) }
        Spacer(Modifier.weight(1f))
        BasicText(
            if (s.paused) "II  " + countdown(s.left(wall.value)) else countdown(s.left(wall.value)),
            style = TextStyle(if (s.paused) Dim else color, 14.sp, FontWeight.SemiBold, fontFeatureSettings = "tnum"),
        )
    }
}

private fun DrawScope.drawRing(color: Color, progress: Float, stroke: Float) {
    val inset = stroke / 2
    val arc = Size(size.width - stroke, size.height - stroke)
    drawArc(color.copy(alpha = 0.25f), 0f, 360f, false, Offset(inset, inset), arc, style = Stroke(stroke))
    drawArc(color, -90f, 360f * progress, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
}

@Composable
private fun SessionPanel(s: Session, wall: State<Long>, collapse: () -> Unit) {
    val color = phaseColor(s.phase)
    val title = when (s.phase) {
        Phase.Timer -> "Timer"
        Phase.Focus -> "Fokus"
        Phase.Break -> "Istirahat"
    }
    val sub = when (s.phase) {
        Phase.Timer -> "${s.totalMs / 60_000} menit"
        else -> "Putaran ${s.round} dari ${s.rounds}"
    }
    Column(Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(s.phase, 30.dp)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                BasicText(title, style = TextStyle(Color.White, 14.sp, FontWeight.SemiBold))
                BasicText(sub, style = TextStyle(Dim, 12.sp))
            }
            if (s.phase != Phase.Timer) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    repeat(s.rounds) { i ->
                        val done = i < s.round - 1 || (i == s.round - 1 && s.phase == Phase.Break)
                        val now = i == s.round - 1 && s.phase == Phase.Focus
                        Box(
                            Modifier.size(if (now) 16.dp else 7.dp, 7.dp).clip(CircleShape)
                                .background(if (done || now) color else Chip),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            BasicText(
                countdown(s.left(wall.value)),
                style = TextStyle(if (s.paused) Dim else Color.White, 36.sp, FontWeight.SemiBold, fontFeatureSettings = "tnum"),
            )
            if (s.paused) {
                BasicText("dijeda", style = TextStyle(Dim, 12.sp), modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
            }
        }
        Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Chip)) {
            Box(Modifier.fillMaxWidth(s.progress(wall.value)).height(5.dp).clip(CircleShape).background(color))
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Aksi utama: jeda/lanjut, diberi warna fase.
            RoundButton(color, if (s.paused) GlyphKind.Play else GlyphKind.Pause, Color.Black) { Sessions.togglePause() }
            Spacer(Modifier.weight(1f))
            RoundTextButton("+1") { Sessions.addMinute() }
            if (s.phase != Phase.Timer) {
                Spacer(Modifier.width(10.dp))
                RoundButton(Chip, GlyphKind.Next, Color.White) { Sessions.skip() }
            }
            Spacer(Modifier.width(10.dp))
            RoundButton(Chip, GlyphKind.Stop, Color.White) {
                Sessions.stop()
                collapse()
            }
        }
    }
}

/** Panel cepat saat diam: mulai timer atau sesi fokus. */
@Composable
private fun QuickPanel(collapse: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp)) {
        BasicText("Timer", style = TextStyle(Dim, 12.sp, FontWeight.Medium), modifier = Modifier.padding(start = 2.dp))
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(5, 10, 25).forEach { m ->
                Column(
                    Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(16.dp)).background(Chip)
                        .clickable { Sessions.startTimer(m); collapse() },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    BasicText("$m", style = TextStyle(Color.White, 20.sp, FontWeight.SemiBold, fontFeatureSettings = "tnum"))
                    BasicText("menit", style = TextStyle(Dim, 11.sp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        val green = phaseColor(Phase.Focus)
        Row(
            Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(16.dp)).background(green.copy(alpha = 0.14f))
                .clickable { Sessions.startFocus(); collapse() }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBadge(Phase.Focus, 32.dp)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                BasicText("Sesi fokus", style = TextStyle(Color.White, 14.sp, FontWeight.SemiBold))
                BasicText("25 fokus · 5 istirahat · 4 putaran", style = TextStyle(Dim, 11.sp))
            }
            Box(Modifier.size(32.dp).clip(CircleShape).background(green), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(12.dp)) { drawGlyph(GlyphKind.Play, Color.Black) }
            }
        }
    }
}

/** Tombol bulat 48dp (target sentuh Material) dengan ikon vektor. */
@Composable
private fun RoundButton(bg: Color, kind: GlyphKind, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(bg).clickable(onClick = onClick)
            .semantics { contentDescription = glyphLabel(kind) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(16.dp)) { drawGlyph(kind, tint) }
    }
}

@Composable
private fun RoundTextButton(text: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(Chip).clickable(onClick = onClick)
            .semantics { contentDescription = if (text == "+1") "Tambah satu menit" else text },
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, style = TextStyle(Color.White, 14.sp, FontWeight.SemiBold, fontFeatureSettings = "tnum"))
    }
}

/** Ikon fase dalam lingkaran berwarna lembut. Ikon digambar sebagai vektor (bukan emoji). */
@Composable
private fun IconBadge(phase: Phase, size: Dp) {
    val color = phaseColor(phase)
    Box(Modifier.size(size).clip(CircleShape).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size * 0.56f)) { drawPhaseIcon(phase, color) }
    }
}

/** Stopwatch (timer), target (fokus), cangkir (istirahat). Garis 1.8dp, ujung bulat. */
private fun DrawScope.drawPhaseIcon(phase: Phase, color: Color) {
    val w = size.width
    val h = size.height
    val st = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
    when (phase) {
        Phase.Timer -> {
            val c = Offset(w / 2, h * 0.58f)
            val r = w * 0.38f
            drawCircle(color, r, c, style = st)
            drawLine(color, Offset(w * 0.4f, h * 0.06f), Offset(w * 0.6f, h * 0.06f), st.width, StrokeCap.Round)
            drawLine(color, Offset(w / 2, h * 0.06f), Offset(w / 2, h * 0.18f), st.width, StrokeCap.Round)
            drawLine(color, c, Offset(c.x + r * 0.45f, c.y - r * 0.55f), st.width, StrokeCap.Round)
        }
        Phase.Focus -> {
            val c = Offset(w / 2, h / 2)
            drawCircle(color, w * 0.42f, c, style = st)
            drawCircle(color, w * 0.22f, c, style = st)
            drawCircle(color, w * 0.07f, c)
        }
        Phase.Break -> {
            val body = Path().apply {
                moveTo(w * 0.1f, h * 0.42f)
                lineTo(w * 0.72f, h * 0.42f)
                lineTo(w * 0.66f, h * 0.84f)
                quadraticTo(w * 0.64f, h * 0.95f, w * 0.52f, h * 0.95f)
                lineTo(w * 0.3f, h * 0.95f)
                quadraticTo(w * 0.18f, h * 0.95f, w * 0.16f, h * 0.84f)
                close()
            }
            drawPath(body, color, style = st)
            drawArc(color, -90f, 180f, false, Offset(w * 0.62f, h * 0.5f), Size(w * 0.26f, h * 0.24f), style = st)
            drawLine(color, Offset(w * 0.32f, h * 0.06f), Offset(w * 0.32f, h * 0.24f), st.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.5f, h * 0.06f), Offset(w * 0.5f, h * 0.24f), st.width, StrokeCap.Round)
        }
    }
}

/**
 * Bayangan lembut di bawah pil: beberapa lapis persegi membulat yang makin lebar dan makin pudar,
 * sedikit turun ke bawah. Tanpa BlurMaskFilter, jadi tetap ringan dan berjalan di akselerasi GPU.
 */
private fun DrawScope.drawSoftShadow(left: Float, top: Float, w: Float, h: Float, r: Float) {
    val layers = 9
    val spread = 1.6.dp.toPx()
    val drop = 3.dp.toPx()
    for (i in layers downTo 1) {
        val k = i * spread
        val a = 0.085f * (1f - i / (layers + 1f)) * (1f - i / (layers + 1f)) + 0.012f
        drawRoundRect(
            Color.Black.copy(alpha = a),
            Offset(left - k, top - k * 0.4f + drop),
            Size(w + 2 * k, h + k * 1.4f),
            CornerRadius(r + k),
        )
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
        is Pill.Battery -> Column(
            Modifier.fillMaxSize().padding(
                start = LyricPill.inset, end = LyricPill.inset, top = LyricPill.inset, bottom = LyricPill.bottom,
            ),
        ) {
            val red = if (p.level <= 10) Color(0xFFFF453A) else Orange
            Row(Modifier.fillMaxWidth().height(LyricPill.icon), verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(28.dp, 14.dp)) { drawBattery(red, p.level / 100f) }
                Spacer(Modifier.weight(1f))
                BasicText("Baterai lemah", style = TextStyle(red, 11.sp, FontWeight.Medium))
            }
            Spacer(Modifier.height(LyricPill.gap - 2.dp))
            BasicText(
                "Sisa ${p.level}% · colokkan pengisi daya",
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = TextStyle(Color.White, 13.sp, FontWeight.Medium, textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth().height(LyricPill.line + 4.dp).padding(horizontal = 6.dp),
            )
        }
        is Pill.Ringer -> {
            val (label, color) = when (p.mode) {
                AudioManager.RINGER_MODE_SILENT -> "Senyap" to Color(0xFFFF453A)
                AudioManager.RINGER_MODE_VIBRATE -> "Getar" to Orange
                else -> "Dering" to Color.White
            }
            val cap = pillHeight / 2
            Row(
                Modifier.fillMaxSize().padding(start = cap - 9.dp, end = 12.dp)
                    .semantics { contentDescription = "Mode dering: $label" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(18.dp)) {
                    when (p.mode) {
                        AudioManager.RINGER_MODE_VIBRATE -> drawVibrate(color)
                        else -> {
                            drawSystemIcon(SystemIcon.Bell, color)
                            if (p.mode == AudioManager.RINGER_MODE_SILENT) {
                                drawLine(color, Offset(size.width * 0.12f, size.height * 0.1f), Offset(size.width * 0.88f, size.height * 0.92f), size.width * 0.1f, StrokeCap.Round)
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                BasicText(label, style = TextStyle(color, 13.sp, FontWeight.SemiBold))
            }
        }
        is Pill.Done -> Column(Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 11.dp)) {
            val color = phaseColor(p.phase)
            Row(Modifier.fillMaxWidth().height(22.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBadge(p.phase, 24.dp)
                Spacer(Modifier.weight(1f))
                BasicText(
                    when (p.phase) { Phase.Timer -> "Timer"; else -> "Fokus" },
                    style = TextStyle(color, 11.sp, FontWeight.Medium),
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
private fun Expanded(
    t: Track, accent: Color, lyrics: Lyrics?, index: Int?, clock: State<Long>, active: Boolean, onOpen: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Cover + judul = satu area ketuk untuk membuka app player.
            Row(
                Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).clickable(onClickLabel = "Buka player", onClick = onOpen),
                verticalAlignment = Alignment.CenterVertically,
            ) {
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
    val live = if (active) t.positionNow(clock.value) else t.positionNow()
    // Saat diseret, bar mengikuti jari; lagu baru dipindah saat jari dilepas.
    var drag by remember { mutableStateOf<Float?>(null) }
    val frac = drag ?: if (duration > 0) (live.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val pos = if (drag != null) (frac * duration).toLong() else live
    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicText(clockText(pos), style = TextStyle(Dim, 11.sp, fontFeatureSettings = "tnum"))
        Box(
            Modifier
                .weight(1f)
                .padding(horizontal = 10.dp)
                .height(28.dp)
                .pointerInput(duration) {
                    detectTapGestures { o ->
                        if (duration > 0) MediaHub.seekTo((o.x / size.width * duration).toLong())
                    }
                }
                .pointerInput(duration) {
                    detectHorizontalDragGestures(
                        onDragStart = { o -> if (duration > 0) drag = (o.x / size.width).coerceIn(0f, 1f) },
                        onDragEnd = {
                            drag?.let { MediaHub.seekTo((it * duration).toLong()) }
                            drag = null
                        },
                        onDragCancel = { drag = null },
                    ) { change, amount ->
                        change.consume()
                        drag = ((drag ?: 0f) + amount / size.width).coerceIn(0f, 1f)
                    }
                }
                .semantics { contentDescription = "Posisi lagu ${clockText(pos)} dari ${clockText(duration)}" },
            contentAlignment = Alignment.CenterStart,
        ) {
            val thick = if (drag != null) 6.dp else 4.dp
            Box(Modifier.fillMaxWidth().height(thick).clip(CircleShape).background(Color(0xFF2C2C30)))
            Box(Modifier.fillMaxWidth(frac).height(thick).clip(CircleShape).background(accent))
        }
        BasicText("-" + clockText((duration - pos).coerceAtLeast(0)), style = TextStyle(Dim, 11.sp, fontFeatureSettings = "tnum"))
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
    val ambient = LocalAmbient.current
    Canvas(modifier) {
        // Satu putaran 9 detik. Jam ambient berdetak 30 fps dan berhenti saat dijeda/layar mati.
        val phase = if (playing) (ambient.value % 9000L) / 9000f * (2 * PI).toFloat() else 0.6f
        drawAurora(colors, phase, w.value.toPx(), h.value.toPx())
    }
}

/**
 * Tiga gumpal cahaya warna album yang mengalir menyusuri pil: bergeser kiri-kanan, naik-turun,
 * dan berdenyut. Frekuensinya kelipatan bulat dari satu putaran, jadi gerakannya mulus tanpa lompatan.
 */
private fun DrawScope.drawAurora(colors: List<Color>, phase: Float, w: Float, h: Float) {
    val left = (size.width - w) / 2f
    val base = h * 0.75f + w * 0.16f
    val fx = intArrayOf(1, 2, 1)
    val fy = intArrayOf(2, 1, 3)
    colors.take(3).forEachIndexed { i, c ->
        val cx = left + w * (0.5f + 0.42f * sin(phase * fx[i] + i * 2.1f))
        val cy = h * (0.9f + 0.28f * sin(phase * fy[i] + i * 1.3f))
        val radius = base * (0.85f + 0.2f * sin(phase * 2 + i))
        val alpha = 0.34f + 0.12f * sin(phase * 3 + i * 0.9f)
        drawCircle(
            Brush.radialGradient(listOf(c.copy(alpha = alpha), Color.Transparent), Offset(cx, cy), radius),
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
    val ambient = LocalAmbient.current
    Canvas(modifier) {
        val t = ambient.value
        drawBars(
            color,
            List(4) { i ->
                if (!playing) 0.25f
                else 0.25f + 0.75f * (0.5f + 0.5f * sin(t / BarPeriods[i] * 2f * PI.toFloat() + i * 1.7f))
            },
        )
    }
}

/** Periode tiap batang (ms), sengaja tidak seirama supaya terlihat hidup. */
private val BarPeriods = floatArrayOf(840f, 1120f, 760f, 1000f)

private fun DrawScope.drawBars(color: Color, levels: List<Float>) {
    val n = levels.size
    val gap = size.width * 0.12f
    val w = (size.width - gap * (n - 1)) / n
    levels.forEachIndexed { i, s ->
        val h = size.height * s
        drawRoundRect(color, Offset(i * (w + gap), (size.height - h) / 2), Size(w, h), CornerRadius(w / 2))
    }
}

private enum class GlyphKind { Play, Pause, Next, Previous, Stop }

/** Nama tombol ikon untuk TalkBack. */
private fun glyphLabel(k: GlyphKind) = when (k) {
    GlyphKind.Play -> "Putar"
    GlyphKind.Pause -> "Jeda"
    GlyphKind.Next -> "Berikutnya"
    GlyphKind.Previous -> "Sebelumnya"
    GlyphKind.Stop -> "Hentikan"
}

@Composable
private fun Glyph(kind: GlyphKind, size: Dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size + 20.dp).clip(CircleShape).clickable(onClick = onClick)
            .semantics { contentDescription = glyphLabel(kind) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) { drawGlyph(kind) }
    }
}

private fun DrawScope.drawGlyph(kind: GlyphKind, white: Color = Color.White) {
    val w = size.width
    val h = size.height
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
        GlyphKind.Stop -> drawRoundRect(white, Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.72f), CornerRadius(w * 0.14f))
        GlyphKind.Previous -> {
            drawPath(Path().apply {
                moveTo(w * 0.92f, h * 0.12f); lineTo(w * 0.28f, h * 0.5f); lineTo(w * 0.92f, h * 0.88f); close()
            }, white)
            drawRect(white, Offset(w * 0.1f, h * 0.12f), Size(w * 0.14f, h * 0.76f))
        }
    }
}

/**
 * Panel shortcut (tahan pil): empat aksi sistem dan sampai empat app favorit.
 * Semua target sentuh 48dp, ikon vektor dengan label di bawahnya.
 */
@Composable
private fun ShortcutsPanel(favorites: List<FavoriteApp>, collapse: () -> Unit) {
    val torchOn by Shortcuts.torchOn.collectAsState()
    fun act(a: Action) {
        // Senter tetap membiarkan panel terbuka supaya statusnya terlihat; aksi lain menutup panel.
        if (a != Action.Flashlight) collapse()
        Shortcuts.run(a)
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            if (Shortcuts.hasTorch) {
                ActionTile("Senter", SystemIcon.Torch, active = torchOn) { act(Action.Flashlight) }
            }
            ActionTile("Screenshot", SystemIcon.Screenshot) { act(Action.Screenshot) }
            ActionTile("Kunci", SystemIcon.Lock) { act(Action.Lock) }
            ActionTile("Notifikasi", SystemIcon.Bell) { act(Action.Notifications) }
        }
        Spacer(Modifier.height(12.dp))
        if (favorites.isEmpty()) {
            BasicText(
                "Tambah app favorit di Pengaturan Panon.",
                style = TextStyle(Dim, 12.sp, textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                favorites.take(4).forEach { app ->
                    Column(
                        Modifier.width(64.dp).clip(RoundedCornerShape(14.dp)).clickable { act(Action.App(app.pkg)) }
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Artwork(app.icon, Chip, 40.dp, 12.dp)
                        BasicText(
                            app.label, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = TextStyle(Dim, 11.sp, textAlign = TextAlign.Center),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        )
                    }
                }
                repeat(4 - favorites.size.coerceAtMost(4)) { Spacer(Modifier.width(64.dp)) }
            }
        }
    }
}

private enum class SystemIcon { Torch, Screenshot, Lock, Bell }

@Composable
private fun ActionTile(label: String, icon: SystemIcon, active: Boolean = false, onClick: () -> Unit) {
    val bg = if (active) Color(0xFFFFD60A) else Chip
    val fg = if (active) Color.Black else Color.White
    Column(
        Modifier.width(64.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(20.dp)) { drawSystemIcon(icon, fg) }
        }
        BasicText(
            label, maxLines = 1,
            style = TextStyle(Dim, 11.sp, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
    }
}

/** Ikon garis 1.8dp ujung bulat, satu gaya dengan ikon fase. */
private fun DrawScope.drawSystemIcon(icon: SystemIcon, color: Color) {
    val w = size.width
    val h = size.height
    val st = Stroke(width = w * 0.09f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round)
    when (icon) {
        SystemIcon.Torch -> {
            val head = Path().apply {
                moveTo(w * 0.22f, h * 0.06f); lineTo(w * 0.78f, h * 0.06f); lineTo(w * 0.78f, h * 0.2f)
                lineTo(w * 0.64f, h * 0.4f); lineTo(w * 0.36f, h * 0.4f); lineTo(w * 0.22f, h * 0.2f); close()
            }
            drawPath(head, color, style = st)
            drawRoundRect(color, Offset(w * 0.36f, h * 0.4f), Size(w * 0.28f, h * 0.54f), CornerRadius(w * 0.06f), style = st)
            drawLine(color, Offset(w * 0.5f, h * 0.55f), Offset(w * 0.5f, h * 0.66f), st.width, StrokeCap.Round)
        }
        SystemIcon.Screenshot -> {
            val l = w * 0.3f
            listOf(
                Triple(Offset(w * 0.08f, h * 0.08f), 1f, 1f), Triple(Offset(w * 0.92f, h * 0.08f), -1f, 1f),
                Triple(Offset(w * 0.08f, h * 0.92f), 1f, -1f), Triple(Offset(w * 0.92f, h * 0.92f), -1f, -1f),
            ).forEach { (p, dx, dy) ->
                drawLine(color, p, Offset(p.x + l * dx, p.y), st.width, StrokeCap.Round)
                drawLine(color, p, Offset(p.x, p.y + l * dy), st.width, StrokeCap.Round)
            }
            drawCircle(color, w * 0.12f, Offset(w / 2, h / 2), style = st)
        }
        SystemIcon.Lock -> {
            drawArc(color, 180f, 180f, false, Offset(w * 0.28f, h * 0.06f), Size(w * 0.44f, h * 0.5f), style = st)
            drawLine(color, Offset(w * 0.28f, h * 0.31f), Offset(w * 0.28f, h * 0.44f), st.width, StrokeCap.Round)
            drawLine(color, Offset(w * 0.72f, h * 0.31f), Offset(w * 0.72f, h * 0.44f), st.width, StrokeCap.Round)
            drawRoundRect(color, Offset(w * 0.16f, h * 0.44f), Size(w * 0.68f, h * 0.5f), CornerRadius(w * 0.1f), style = st)
            drawCircle(color, w * 0.05f, Offset(w / 2, h * 0.68f))
        }
        SystemIcon.Bell -> {
            val bell = Path().apply {
                moveTo(w * 0.14f, h * 0.76f)
                lineTo(w * 0.86f, h * 0.76f)
                quadraticTo(w * 0.76f, h * 0.64f, w * 0.76f, h * 0.48f)
                quadraticTo(w * 0.76f, h * 0.12f, w * 0.5f, h * 0.12f)
                quadraticTo(w * 0.24f, h * 0.12f, w * 0.24f, h * 0.48f)
                quadraticTo(w * 0.24f, h * 0.64f, w * 0.14f, h * 0.76f)
                close()
            }
            drawPath(bell, color, style = st)
            drawLine(color, Offset(w * 0.42f, h * 0.9f), Offset(w * 0.58f, h * 0.9f), st.width, StrokeCap.Round)
        }
    }
}
/**
 * Geser pada pil: kiri/kanan (geser ke bawah sengaja tidak dipakai: bentrok dengan tarik panel notifikasi sistem). Pil ikut bergeser sedikit mengikuti jari (maks. 24dp)
 * lalu kembali dengan pegas, supaya terasa responsif. Ambang 36dp mencegah ketuk biasa terbaca geser.
 */
private fun Modifier.swipeGestures(
    nudge: Animatable<Float, AnimationVector1D>,
    scope: CoroutineScope,
    onLeft: (() -> Unit)? = null,
    onRight: (() -> Unit)? = null,
    onDown: (() -> Unit)? = null,
): Modifier = pointerInput(onLeft != null, onRight != null, onDown != null) {
    var dx = 0f
    var dy = 0f
    val threshold = 36.dp.toPx()
    val limit = 24.dp.toPx()
    detectDragGestures(
        onDragStart = { dx = 0f; dy = 0f },
        onDragEnd = {
            when {
                abs(dx) > threshold && abs(dx) > abs(dy) -> if (dx < 0) onLeft?.invoke() else onRight?.invoke()
                dy > threshold && dy > abs(dx) -> onDown?.invoke()
            }
            scope.launch { nudge.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 500f)) }
        },
        onDragCancel = { scope.launch { nudge.animateTo(0f) } },
    ) { change, amount ->
        change.consume()
        dx += amount.x
        dy += amount.y
        if (onLeft != null || onRight != null) scope.launch { nudge.snapTo((dx * 0.35f).coerceIn(-limit, limit)) }
    }
}
/** Baterai: garis luar, ujung kutub, isi sesuai level. */
private fun DrawScope.drawBattery(color: Color, level: Float) {
    val w = size.width
    val h = size.height
    val st = 1.4.dp.toPx()
    val body = Size(w * 0.88f, h)
    drawRoundRect(color, Offset.Zero, body, CornerRadius(h * 0.28f), style = Stroke(st))
    drawRoundRect(color, Offset(w * 0.9f, h * 0.3f), Size(w * 0.1f, h * 0.4f), CornerRadius(h * 0.1f))
    val pad = st * 1.6f
    drawRoundRect(
        color, Offset(pad, pad), Size((body.width - pad * 2) * level.coerceIn(0.06f, 1f), h - pad * 2),
        CornerRadius(h * 0.16f),
    )
}

/** Getar: ponsel dengan dua gelombang di kiri dan kanan. */
private fun DrawScope.drawVibrate(color: Color) {
    val w = size.width
    val h = size.height
    val st = Stroke(w * 0.09f, cap = StrokeCap.Round)
    drawRoundRect(color, Offset(w * 0.32f, h * 0.1f), Size(w * 0.36f, h * 0.8f), CornerRadius(w * 0.07f), style = st)
    listOf(0.16f to 1f, 0.84f to -1f).forEach { (x, dir) ->
        drawLine(color, Offset(w * x, h * 0.32f), Offset(w * x, h * 0.68f), st.width, StrokeCap.Round)
        drawLine(color, Offset(w * (x - 0.1f * dir), h * 0.4f), Offset(w * (x - 0.1f * dir), h * 0.6f), st.width, StrokeCap.Round)
    }
}