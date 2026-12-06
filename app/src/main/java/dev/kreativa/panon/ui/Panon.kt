package dev.kreativa.panon.ui

import android.app.ActivityOptions
import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.compose.ui.platform.LocalView
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import dev.kreativa.panon.pills.Pill
import dev.kreativa.panon.reply.Replies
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
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import dev.kreativa.panon.pills.Calls
import dev.kreativa.panon.pills.Call
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.key
import dev.kreativa.panon.shortcuts.Gestures
import androidx.compose.animation.core.snap
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalDensity
import dev.kreativa.panon.reply.Frame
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
import dev.kreativa.panon.lyrics.LyricExtras
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import dev.kreativa.panon.media.MediaHub
import dev.kreativa.panon.media.Track
import dev.kreativa.panon.overlay.Anchor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.PI
import kotlin.math.sin

private enum class Mode { Idle, Compact, Session, Pill, Expanded, Call, CallPill, Lock }

/** Pil kunci: tampil saat layar menyala dan masih terkunci, lalu membuka saat HP terbuka. */
private enum class LockPhase { None, Locked, Held, Opening }

/** Isi panel terbuka: musik, sesi timer/fokus yang berjalan, atau panel cepat untuk memulai sesi. */
private enum class PanelKind { Music, Session, Quick, Shortcuts, Notice }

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
val PanelSize = DpSize(344.dp, 300.dp)

/** Tinggi jendela gambar: cukup untuk panel terbesar + geser vertikal terjauh. Lebarnya selebar layar. */
val DrawHeight = PanelSize.height * 1.3f + 60.dp + 40.dp

private fun sizeOf(mode: Mode, anchor: Anchor, lyrics: Boolean): DpSize = when (mode) {
    Mode.Idle -> DpSize(anchor.idleWidth, anchor.pillHeight)
    Mode.Compact -> if (lyrics) DpSize(300.dp, LyricPill.height) else DpSize(214.dp, anchor.pillHeight)
    Mode.Session -> DpSize(214.dp, anchor.pillHeight)
    Mode.Expanded -> if (lyrics) PanelSize else DpSize(PanelSize.width, 160.dp)
    Mode.Pill -> DpSize(214.dp, anchor.pillHeight) // diganti pillSize() saat ada pill
    Mode.Call -> DpSize(PanelSize.width, 84.dp)
    Mode.CallPill -> DpSize(214.dp, anchor.pillHeight)
    Mode.Lock -> DpSize(maxOf(anchor.idleWidth + 64.dp, 150.dp), anchor.pillHeight)
}

private fun panelSize(kind: PanelKind, lyrics: Boolean): DpSize = when (kind) {
    PanelKind.Music -> if (lyrics) PanelSize else DpSize(PanelSize.width, 160.dp)
    PanelKind.Session -> DpSize(PanelSize.width, 172.dp)
    PanelKind.Quick -> DpSize(PanelSize.width, 172.dp)
    PanelKind.Shortcuts -> DpSize(PanelSize.width, 222.dp)
    PanelKind.Notice -> DpSize(PanelSize.width, 160.dp) // diganti NoticeMetrics.expanded()
}

private fun pillSize(p: Pill, anchor: Anchor): DpSize = when (p) {
    is Pill.Notice -> NoticeMetrics.collapsed
    is Pill.Charging -> DpSize(214.dp, anchor.pillHeight)
    is Pill.Device -> DpSize(260.dp, anchor.pillHeight)
    is Pill.Done -> DpSize(300.dp, 86.dp)
    is Pill.Battery -> DpSize(214.dp, anchor.pillHeight)
    is Pill.Ringer -> DpSize(214.dp, anchor.pillHeight)
}

private fun pillCorner(p: Pill, anchor: Anchor): Dp = when (p) {
    is Pill.Notice -> NoticeMetrics.corner
    is Pill.Done -> 28.dp
    is Pill.Charging, is Pill.Ringer, is Pill.Device, is Pill.Battery -> anchor.pillHeight / 2
}

private fun cornerOf(mode: Mode, anchor: Anchor, lyrics: Boolean): Dp = when {
    mode == Mode.Expanded -> 34.dp
    mode == Mode.Call -> 32.dp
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
    val replying by Replies.showing.collectAsState()
    val call by Calls.current.collectAsState()
    val callMin by Calls.minimized.collectAsState()
    val callOpen by Calls.expanded.collectAsState()
    val callMuted by Calls.muted.collectAsState()
    var lastCall by remember { mutableStateOf<Call?>(null) }
    if (call != null) lastCall = call
    val replyActive by Replies.active.collectAsState()
    val replyReady by Replies.ready.collectAsState()
    // Notifikasi yang dibuka dengan tarik ke bawah.
    val noticeOpen = remember { mutableStateOf<Pill.Notice?>(null) }
    var lastNotice by remember { mutableStateOf<Pill.Notice?>(null) }
    if (noticeOpen.value != null) lastNotice = noticeOpen.value
    // Telepon berdering: tutup panel yang sedang terbuka.
    LaunchedEffect(call?.key, call?.incoming) {
        if (call?.incoming == true) {
            expanded.value = false
            shortcuts.value = false
            noticeOpen.value = null
        }
    }
    // Kunci: layar menyala tapi masih terkunci = ikon gembok; tetap terkunci 1,4 detik kemudian (wajah/sidik jari
    // belum cocok) = pil bergoyang dan bergetar; terbuka = gembok membuka lalu pil kembali seperti biasa.
    var lockPhase by remember { mutableStateOf(LockPhase.None) }
    val lockShake = remember { Animatable(0f) }
    val view = LocalView.current
    LaunchedEffect(screenOn, locked) {
        when {
            !screenOn -> lockPhase = LockPhase.None
            locked -> {
                lockPhase = LockPhase.Locked
                delay(1_400)
                if (Screen.locked.value) {
                    view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS)
                    lockShake.animateTo(0f, keyframes {
                        durationMillis = 520
                        -14f at 60
                        12f at 140
                        -9f at 220
                        6f at 300
                        -3f at 380
                        0f at 520
                    })
                }
                delay(1_800)
                // Setelah itu musik/timer/panggilan kembali tampil; gembok tetap ada kalau tidak ada yang lain.
                lockPhase = LockPhase.Held
            }
            lockPhase != LockPhase.None -> {
                lockPhase = LockPhase.Opening
                delay(1_000)
                lockPhase = LockPhase.None
            }
        }
    }
    var lastLockOpen by remember { mutableStateOf(false) }
    // Sembunyi saat landscape (kamera pindah ke samping; video/game layar penuh) atau terkunci (kalau dimatikan).
    val hidden = !previewOpen && (landscape || replying || (locked && !showOnLock))
    LaunchedEffect(hidden) {
        if (hidden) {
            expanded.value = false
            shortcuts.value = false
            // Layar balas mengambil alih: island kembali ke ukuran diam di belakang layar.
            noticeOpen.value = null
        }
    }
    val mode = when {
        previewOpen -> Mode.Expanded
        // Panggilan masuk mengalahkan semuanya, kecuali kartunya sudah disingkirkan.
        call?.incoming == true && !callMin -> Mode.Call
        // Panggilan berlangsung yang diketuk: kartu dengan bisukan dan akhiri.
        call?.incoming == false && callOpen -> Mode.Call
        expanded.value || shortcuts.value || noticeOpen.value != null -> Mode.Expanded
        pill != null -> Mode.Pill
        lockPhase == LockPhase.Locked || lockPhase == LockPhase.Opening ||
            (lockPhase == LockPhase.Held && call == null && session == null && track == null) -> Mode.Lock
        call != null -> Mode.CallPill
        session != null -> Mode.Session
        track == null -> Mode.Idle
        else -> Mode.Compact
    }
    val livePanel = when {
        noticeOpen.value != null && !previewOpen -> PanelKind.Notice
        shortcuts.value && !previewOpen -> PanelKind.Shortcuts
        session != null -> PanelKind.Session
        track != null -> PanelKind.Music
        else -> PanelKind.Quick
    }
    // Isi panel tetap sama selama memudar keluar, tidak berganti ke panel lain.
    var panel by remember { mutableStateOf(livePanel) }
    if (mode == Mode.Expanded) panel = livePanel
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
            // Sedang membalas: layar balas yang menutup.
            if (panel == PanelKind.Notice && Replies.active.value != null) return@LaunchedEffect
            delay(if (panel == PanelKind.Music) 8_000 else 12_000)
            expanded.value = false
            shortcuts.value = false
            noticeOpen.value = null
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
    // Durasi panggilan berjalan.
    val callWall = rememberWallClock(running = screenOn && (mode == Mode.CallPill || mode == Mode.Call) && call?.incoming == false)
    // Kartu panggilan berlangsung menutup sendiri setelah 6 detik tanpa disentuh.
    LaunchedEffect(callOpen, callMuted) {
        if (callOpen) {
            delay(6_000)
            Calls.expanded.value = false
        }
    }
    val wall = rememberWallClock(running = screenOn && s != null && !s.paused && (mode == Mode.Session || mode == Mode.Expanded))
    // Animasi ambient hanya saat layar menyala, lagu diputar, dan animasi sistem tidak dimatikan.
    val motion = remember(screenOn) { ValueAnimator.areAnimatorsEnabled() }
    val ambient = rememberAmbientClock(screenOn && !hidden && motion && playing && (mode == Mode.Compact || mode == Mode.Expanded))

    // Pengaturan tampilan, ukuran, dan posisi.
    val auroraOn by Prefs.aurora.flow.collectAsState()
    val musicBg by Prefs.musicBg.flow.collectAsState()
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

    val isOpen = mode == Mode.Expanded || mode == Mode.Call
    val lay = if (isOpen) open else idle
    val lyricsHere = if (isOpen) lyricPanel else lyricPill
    val activePill = pill
    val noticeSize = lastNotice?.let { NoticeMetrics.expanded(it) }
    val base = when {
        mode == Mode.Pill && activePill != null -> pillSize(activePill, anchor)
        mode == Mode.Expanded && panel == PanelKind.Notice && noticeSize != null -> noticeSize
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
    // Serah-terima dengan layar balas harus seketika (panel yang sama digambar di dua jendela).
    val shown = animateFloatAsState(
        if (hidden) 0f else 1f,
        if (replyActive != null || replying) snap() else tween(if (hidden) 120 else 220),
        label = "shown",
    )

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
    val callAlpha = animateFloatAsState(if (mode == Mode.Call) 1f else 0f, fade(mode == Mode.Call, ""), label = "call")
    val lockAlpha = animateFloatAsState(if (mode == Mode.Lock) 1f else 0f, fade(mode == Mode.Lock, ""), label = "lock")
    val showLock by remember { derivedStateOf { lockAlpha.value > 0.01f } }
    if (mode == Mode.Lock) lastLockOpen = lockPhase == LockPhase.Opening
    val lockOpen by animateFloatAsState(
        if (lastLockOpen) 1f else 0f, spring(dampingRatio = 0.55f, stiffness = 300f), label = "lockOpen",
    )
    val callPillAlpha = animateFloatAsState(if (mode == Mode.CallPill) 1f else 0f, fade(mode == Mode.CallPill, ""), label = "callPill")
    val panelAlpha = animateFloatAsState(
        if (mode == Mode.Expanded) 1f else 0f,
        if (mode == Mode.Expanded) tween(240, delayMillis = 80) else tween(90), label = "p",
    )
    val showPill by remember { derivedStateOf { pillAlpha.value > 0.01f } }
    val showCompact by remember { derivedStateOf { compactAlpha.value > 0.01f } }
    val showSession by remember { derivedStateOf { sessionAlpha.value > 0.01f } }
    val showCall by remember { derivedStateOf { callAlpha.value > 0.01f } }
    val showCallPill by remember { derivedStateOf { callPillAlpha.value > 0.01f } }
    val showPanel by remember { derivedStateOf { panelAlpha.value > 0.01f } }
    // Tarik pill dengan jari: ke bawah meregang (lalu terbuka), ke atas menyusut (lalu hilang).
    val pull = remember { Animatable(0f) }
    val context = LocalContext.current

    val albumColor = t?.accent?.let { Color(it) } ?: Fallback
    // Tepi berwarna album hanya saat pil menampilkan musik (ringkas atau panel musik).
    val musicShown = t != null && t.accent != null && s == null &&
        (mode == Mode.Compact || (mode == Mode.Expanded && panel == PanelKind.Music))
    val rimTint = animateFloatAsState(if (musicShown) 1f else 0f, tween(320), label = "rim")
    val accent = albumColor
    val aurora = t?.palette?.map { Color(it) }.orEmpty().ifEmpty { listOf(albumColor) }
    val anchorX = anchor.offsetX.toFloat()
    val collapse = {
        expanded.value = false
        shortcuts.value = false
        noticeOpen.value = null
    }
    val density = LocalDensity.current
    var rootW by remember { mutableIntStateOf(0) }

    // Posisi panel balas dan posisi island saat diam, untuk layar balas (piksel layar).
    val homeMode = when {
        call != null -> Mode.CallPill
        s != null -> Mode.Session
        t == null -> Mode.Idle
        else -> Mode.Compact
    }
    val homeSize = scaled(sizeOf(homeMode, anchor, homeMode == Mode.Compact && lyricPill), idle, false)
    val homeCorner = (cornerOf(homeMode, anchor, homeMode == Mode.Compact && lyricPill) * idle.sy).coerceAtMost(homeSize.height / 2)
    LaunchedEffect(rootW, target, corner, offX, offY, homeSize, homeCorner, panel, mode) {
        if (rootW == 0) return@LaunchedEffect
        with(density) {
            fun frame(size: DpSize, c: Dp, l: Layout) = Frame(
                left = rootW / 2f + anchor.offsetX + l.dx.toPx() - size.width.toPx() / 2f,
                top = anchor.topGap.toPx() + l.dy.toPx(),
                w = size.width.toPx(), h = size.height.toPx(), r = c.toPx(),
            )
            if (mode == Mode.Expanded && panel == PanelKind.Notice) Replies.card.value = frame(target, corner, open)
            Replies.home.value = frame(homeSize, homeCorner, idle)
        }
    }
    // Island selesai membesar dan layar balas siap: serahkan.
    LaunchedEffect(replyReady, panel) {
        if (!replyReady || panel != PanelKind.Notice) return@LaunchedEffect
        snapshotFlow {
            abs(w.value.value - target.width.value) < 0.6f && abs(h.value.value - target.height.value) < 0.6f &&
                panelAlpha.value > 0.99f
        }.collectLatest {
            // Pegas sempat melewati ukuran akhirnya; tunggu sampai benar-benar diam.
            if (it) {
                delay(120)
                Replies.handoff.value = true
            }
        }
    }
    // Tahan pil: panel shortcut, dengan getar singkat sebagai tanda.
    val haptic = LocalHapticFeedback.current
    val nudge = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    // Gestur pil bisa diatur di Pengaturan (ketuk, ketuk dua kali, tahan).
    val tapId by Prefs.gestureTap.flow.collectAsState()
    val doubleId by Prefs.gestureDouble.flow.collectAsState()
    val holdId by Prefs.gestureHold.flow.collectAsState()
    fun act(id: String, feel: HapticFeedbackType?) {
        val ran = Gestures.run(id, openPanel = { expanded.value = true }, openShortcuts = { shortcuts.value = true })
        if (ran && feel != null) haptic.performHapticFeedback(feel)
    }
    val onTap = { act(tapId, null) }
    // Ketuk dua kali hanya aktif kalau dipasang: kalau tidak, ketuk biasa tidak perlu menunggu.
    val onDouble: (() -> Unit)? = if (doubleId == Gestures.NONE) null else ({ act(doubleId, HapticFeedbackType.TextHandleMove) })
    val onHold: (() -> Unit)? = if (holdId == Gestures.NONE) null else ({ act(holdId, HapticFeedbackType.LongPress) })

    CompositionLocalProvider(LocalAmbient provides ambient) {
    Box(Modifier.fillMaxSize().onSizeChanged { rootW = it.width }.graphicsLayer { alpha = shown.value }) {
    // Bayangan di luar pil (tidak ikut terpotong bentuk pil) untuk kesan kedalaman.
    if (shadowOn) {
        Canvas(Modifier.fillMaxSize()) {
            val ww = w.value.toPx()
            val left = size.width / 2f + anchorX + lockShake.value.dp.toPx() + x.value.toPx() - ww / 2f
            drawIslandShadow(left, anchor.topGap.toPx() + y.value.toPx(), ww, pulledHeight(h.value.toPx(), pull.value, anchor.pillHeight.toPx()), r.value.toPx())
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                val ww = w.value.toPx()
                val left = size.width / 2f + anchorX + lockShake.value.dp.toPx() + x.value.toPx() - ww / 2f
                val top = anchor.topGap.toPx() + y.value.toPx()
                shape = PanonShape(left, top, ww, pulledHeight(h.value.toPx(), pull.value, anchor.pillHeight.toPx()), r.value.toPx(), r.value.toPx())
                clip = true
            }
            .background(Color.Black),
    ) {
        // Isi digeser ke posisi pil.
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationX = anchorX + lockShake.value.dp.toPx() + x.value.toPx()
                    translationY = anchor.topGap.toPx() + y.value.toPx()
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            if (t != null && auroraOn && s == null && !(mode == Mode.Expanded && panel == PanelKind.Notice) &&
                mode != Mode.Call && mode != Mode.CallPill
            ) {
                Aurora(aurora, playing, w, h, Modifier.matchParentSize())
            }

            // Saat diam: ketuk Panon untuk panel cepat (mulai timer atau sesi fokus).
            if (mode == Mode.Idle || mode == Mode.Lock) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(target)
                        .combinedClickable(
                            remember { MutableInteractionSource() }, indication = null,
                            onLongClick = onHold, onDoubleClick = onDouble, onClick = onTap,
                        ),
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
                        ) { collapse() }
                        .swipeUp(enabled = showPanel && panel == PanelKind.Music, onUp = collapse),
                ) {
                    if (musicBg != "aurora") {
                        val amb = LocalAmbient.current
                        MusicBackdrop(musicBg, t.art, aurora, playing) { amb.value }
                    }
                    Expanded(t, accent, synced, lineIndex, clock, active = mode == Mode.Expanded && panel == PanelKind.Music) {
                        collapse()
                        MediaHub.openPlayer(context)
                    }
                }
            }
            val shownNotice = lastNotice
            if (showPanel && panel == PanelKind.Notice && shownNotice != null) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(scaled(NoticeMetrics.expanded(shownNotice), open, true))
                        .graphicsLayer {
                            alpha = panelAlpha.value
                            val k = 0.94f + 0.06f * panelAlpha.value
                            scaleX = k
                            scaleY = k
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        }
                        // Tanpa kolom balas: ketuk untuk membuka app, geser ke atas untuk menutup.
                        .clickable(remember { MutableInteractionSource() }, indication = null) {
                            if (shownNotice.reply == null) shownNotice.intent?.let { openNotice(context, it) }
                            collapse()
                        }
                        .swipeUp(enabled = true, onUp = collapse),
                ) {
                    NoticeExpanded(
                        shownNotice,
                        field = if (shownNotice.reply != null) {
                            { ReplyBox("Balas ke ${shownNotice.title}", canSend = false) { } }
                        } else null,
                    )
                }
            }
            // Panel timer, sesi, dan shortcut selalu disiapkan (tak terlihat, berukuran 0) supaya saat dibuka
            // tidak ada komposisi baru di tengah animasi: itu yang membuat animasi buka patah.
            // Ukuran 0 saat tidak dipakai, supaya tidak menghalangi sentuhan ke pil.
            for (kind in listOf(PanelKind.Quick, PanelKind.Shortcuts, PanelKind.Session)) {
                if (kind == PanelKind.Session && s == null) continue
                val active = showPanel && panel == kind
                key(kind) {
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .size(if (active) scaled(panelSize(kind, false), open, true) else DpSize.Zero)
                            .graphicsLayer {
                                val a = if (panel == kind) panelAlpha.value else 0f
                                alpha = a
                                val k = 0.94f + 0.06f * a
                                scaleX = k
                                scaleY = k
                                transformOrigin = TransformOrigin(0.5f, 0f)
                            }
                            .clickable(remember { MutableInteractionSource() }, indication = null, enabled = active) { collapse() }
                            .swipeUp(enabled = active, onUp = collapse),
                    ) {
                        when (kind) {
                            PanelKind.Shortcuts -> ShortcutsPanel(favorites, collapse)
                            PanelKind.Session -> if (s != null) SessionPanel(s, wall, collapse)
                            else -> QuickPanel(collapse)
                        }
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
                            val k = 0.9f + 0.1f * compactAlpha.value
                            scaleX = k
                            scaleY = k
                            translationX = nudge.value
                        }
                        .swipeGestures(
                            onLeft = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); MediaHub.next() },
                            onRight = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); MediaHub.previous() },
                            nudge = nudge, scope = scope,
                        )
                        .combinedClickable(
                            remember { MutableInteractionSource() }, indication = null,
                            onLongClick = onHold, onDoubleClick = onDouble,
                            // Ada lagu di pil: ketuk selalu membuka kontrol media dulu (kecuali video pendek seperti TikTok).
                            onClick = { if (t.shortVideo) onTap() else expanded.value = true },
                        )
                        .semantics {
                            contentDescription = "Sedang diputar: ${t.title}, ${t.artist}. Ketuk untuk membuka, geser untuk ganti lagu."
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // Bawah lubang kamera, relatif terhadap atas pil (kamera kira-kira di tengah area cutout).
                    val camBottom = (anchor.cutoutHeight / 2 + 6.dp - anchor.topGap - idle.dy).coerceAtLeast(0.dp)
                    Compact(t, accent, anchor.pillHeight * idle.sy, if (lyricPill) synced else null, lineIndex, camBottom)
                }
            }
            if (showSession && s != null) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(scaled(sizeOf(Mode.Session, anchor, false), idle, false))
                        .graphicsLayer {
                            alpha = sessionAlpha.value
                            val k = 0.9f + 0.1f * sessionAlpha.value
                            scaleX = k
                            scaleY = k
                        }
                        .combinedClickable(
                            remember { MutableInteractionSource() }, indication = null,
                            onLongClick = onHold, onDoubleClick = onDouble, onClick = onTap,
                        )
                        .semantics { contentDescription = "Timer berjalan, sisa ${countdown(s.left())}. Ketuk untuk kontrol." },
                ) {
                    SessionPill(s, wall, anchor.pillHeight * idle.sy)
                }
            }
            // Panggilan masuk: kartu besar dengan tombol tolak dan angkat. Ketuk kartu = buka layar panggilan,
            // geser ke atas = kecilkan jadi pil (telepon tetap berdering).
            val c = lastCall
            if (showCall && c != null) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(scaled(sizeOf(Mode.Call, anchor, false), open, true))
                        .graphicsLayer {
                            alpha = callAlpha.value
                            val k = 0.92f + 0.08f * callAlpha.value
                            scaleX = k
                            scaleY = k
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        }
                        .clickable(remember { MutableInteractionSource() }, indication = null) {
                            Calls.expanded.value = false
                            Calls.send(context, c.open)
                        }
                        .swipeUp(enabled = mode == Mode.Call) {
                            if (c.incoming) Calls.minimized.value = true else Calls.expanded.value = false
                        }
                        .semantics {
                            contentDescription = if (c.incoming) "Panggilan masuk dari ${c.name}" else "Panggilan dengan ${c.name}"
                        },
                ) {
                    CallCard(
                        c, callWall, callMuted,
                        onMute = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            Calls.toggleMute(context)
                        },
                        onEnd = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            Calls.expanded.value = false
                            Calls.send(context, c.hangUp ?: c.decline)
                        },
                        onAnswer = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            Calls.send(context, c.answer)
                        },
                        onDecline = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            Calls.send(context, c.decline ?: c.hangUp)
                        },
                    )
                }
            }
            // Panggilan berlangsung (atau kartu yang dikecilkan): ikon telepon hijau dan durasi.
            if (showCallPill && c != null) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(scaled(sizeOf(Mode.CallPill, anchor, false), idle, false))
                        .graphicsLayer {
                            alpha = callPillAlpha.value
                            val k = 0.9f + 0.1f * callPillAlpha.value
                            scaleX = k
                            scaleY = k
                        }
                        .clickable(remember { MutableInteractionSource() }, indication = null) {
                            if (c.incoming) Calls.minimized.value = false else Calls.expanded.value = true
                        }
                        .semantics {
                            contentDescription = if (c.incoming) "Panggilan masuk dari ${c.name}. Ketuk untuk menjawab."
                            else "Panggilan dengan ${c.name}. Ketuk untuk bisukan atau akhiri."
                        },
                ) {
                    CallPill(c, callWall, anchor.pillHeight * idle.sy)
                }
            }
            // Gembok di bawah kamera saat layar terkunci; membuka dengan pegas saat HP terbuka.
            if (showLock) {
                val cap = anchor.pillHeight * idle.sy / 2
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(scaled(sizeOf(Mode.Lock, anchor, false), idle, false))
                        .graphicsLayer {
                            alpha = lockAlpha.value
                            val k = 0.9f + 0.1f * lockAlpha.value
                            scaleX = k
                            scaleY = k
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        }
                        // Gembok di sisi kanan kamera, berpusat di ujung bulat kanan.
                        .padding(end = cap - 6.dp)
                        .semantics { contentDescription = if (lastLockOpen) "Terbuka" else "Terkunci" },
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Canvas(
                        Modifier.size(12.dp, 15.dp).graphicsLayer {
                            // Sedikit membesar saat membuka, lalu kembali.
                            val pop = 1f + 0.06f * sin(PI.toFloat() * lockOpen.coerceIn(0f, 1f))
                            scaleX = pop
                            scaleY = pop
                        },
                    ) { drawPadlock(Color.White, lockOpen) }
                }
            }
            // Pill paling atas.
            // Ketuk = buka. Tarik ke bawah = buka notifikasi (dan kolom balas). Geser ke atas = singkirkan.
            val p = shownPill
            if (showPill && p != null) {
                val expandable = p is Pill.Notice && (p.lines.isNotEmpty() || p.reply != null)
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .size(scaled(pillSize(p, anchor), idle, false))
                        .graphicsLayer {
                            alpha = pillAlpha.value * (1f + pull.value / 90.dp.toPx()).coerceIn(0f, 1f)
                            val k = 0.9f + 0.1f * pillAlpha.value
                            scaleX = k
                            scaleY = k
                        }
                        .pointerInput(p) {
                            awaitEachGesture {
                                val down = awaitFirstDown()
                                PillHub.hold()
                                var dy = 0f
                                var dragging = false
                                var armed = false
                                val slop = viewConfiguration.touchSlop
                                val reach = 44.dp.toPx()
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!c.pressed) {
                                        c.consume()
                                        break
                                    }
                                    dy += c.positionChange().y
                                    if (!dragging && abs(dy) > slop) dragging = true
                                    if (dragging) {
                                        c.consume()
                                        // Meregang dengan hambatan, seperti karet.
                                        val shown = if (dy > 0) (if (expandable) dy * 0.5f else dy * 0.15f).coerceAtMost(70.dp.toPx())
                                        else dy * 0.6f
                                        scope.launch { pull.snapTo(shown) }
                                        val nowArmed = expandable && dy > reach
                                        if (nowArmed && !armed) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        armed = nowArmed
                                    }
                                }
                                when {
                                    !dragging -> {
                                        if (p is Pill.Notice) p.intent?.let { openNotice(context, it) }
                                        PillHub.dismiss()
                                    }
                                    armed && p is Pill.Notice -> {
                                        noticeOpen.value = p
                                        lastNotice = p
                                        PillHub.dismiss()
                                        if (p.reply != null) Replies.open(context, p)
                                    }
                                    dy < -reach -> PillHub.dismiss()
                                    else -> PillHub.resume()
                                }
                                scope.launch { pull.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 380f)) }
                            }
                        }
                        .semantics {
                            contentDescription = when (p) {
                                is Pill.Notice -> "${p.appLabel}: ${p.title}, ${p.text}. Ketuk untuk membuka" +
                                    (if (expandable) ", tarik ke bawah untuk " + (if (p.reply != null) "membalas" else "melihat semua") else "") + "."
                                else -> "Pemberitahuan. Ketuk atau geser ke atas untuk menutup."
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    PillContent(p, anchor.pillHeight * idle.sy)
                }
            }
        }
    }
    // Garis tepi tipis: island tetap terbaca di atas latar gelap, hilang dengan sendirinya di latar terang.
    Canvas(Modifier.fillMaxSize()) {
        val ww = w.value.toPx()
        val left = size.width / 2f + anchorX + lockShake.value.dp.toPx() + x.value.toPx() - ww / 2f
        drawIslandRim(
            left, anchor.topGap.toPx() + y.value.toPx(), ww,
            pulledHeight(h.value.toPx(), pull.value, anchor.pillHeight.toPx()), r.value.toPx(),
            tint = albumColor, tintAmount = rimTint.value,
        )
    }
    }
    }
}

/**
 * Gembok: badan terisi, gagang garis. [open] 0 = terkunci, 1 = terbuka (kaki kiri gagang terangkat keluar
 * dari badan, kaki kanan tetap tertancap). Nilai di atas 1 dari pegas membuat gagang memantul sedikit.
 */
private fun DrawScope.drawPadlock(color: Color, open: Float) {
    val w = size.width
    val h = size.height
    val st = w * 0.14f
    val bodyTop = h * 0.45f
    drawRoundRect(color, Offset(0f, bodyTop), Size(w, h - bodyTop), CornerRadius(w * 0.18f))
    // Gagang terangkat sedikit saja (dibatasi), supaya tetap di dalam pil walau pegas memantul.
    val lift = h * 0.16f * open.coerceIn(0f, 1.15f)
    val left = w * 0.2f
    val right = w * 0.8f
    val arcTop = h * 0.04f - lift
    val r = (right - left) / 2f
    val path = Path().apply {
        moveTo(left, bodyTop + st * 0.4f - lift)
        lineTo(left, arcTop + r)
        arcTo(Rect(left, arcTop, right, arcTop + 2 * r), 180f, 180f, false)
        lineTo(right, bodyTop + st * 0.4f)
    }
    drawPath(path, color, style = Stroke(st, cap = StrokeCap.Round))
}

/**
 * Kartu panggilan ala iPhone: foto di kiri, nama di tengah, tombol bulat di kanan.
 * Berdering: tolak (merah) dan angkat (hijau). Berlangsung: durasi, bisukan, dan akhiri (merah).
 */
@Composable
private fun CallCard(
    c: Call, wall: State<Long>, muted: Boolean,
    onMute: () -> Unit, onEnd: () -> Unit, onAnswer: () -> Unit, onDecline: () -> Unit,
) {
    Row(
        Modifier.fillMaxSize().padding(start = 16.dp, end = 14.dp, top = 18.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CallAvatar(c, 50.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            if (c.incoming) {
                val phoneApp = listOf("caller", "phone", "telepon", "dialer", "panggilan").any { c.appLabel.lowercase().contains(it) }
                BasicText(
                    if (phoneApp) "Panggilan masuk" else c.appLabel, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(Dim, 12.sp),
                )
            } else {
                BasicText(
                    callDuration(wall.value - c.since) + if (muted) "  ·  Dibisukan" else "",
                    maxLines = 1,
                    style = TextStyle(if (muted) Color(0xFFFF9F0A) else Green, 12.sp, FontWeight.Medium, fontFeatureSettings = "tnum"),
                )
            }
            BasicText(
                c.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = TextStyle(Color.White, 17.sp, FontWeight.SemiBold),
            )
        }
        Spacer(Modifier.width(8.dp))
        if (c.incoming) {
            CallButton(Color(0xFFFF3B30), "Tolak", declined = true, onClick = onDecline)
            if (c.answer != null) {
                Spacer(Modifier.width(12.dp))
                CallButton(Color(0xFF30D158), "Angkat", declined = false, onClick = onAnswer)
            }
        } else {
            // Bisukan: abu-abu, putih saat aktif (seperti tombol di layar panggilan iPhone).
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(if (muted) Color.White else Chip)
                    .clickable(onClickLabel = if (muted) "Nyalakan mikrofon" else "Bisukan", onClick = onMute)
                    .semantics { contentDescription = if (muted) "Mikrofon dibisukan" else "Bisukan" },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(22.dp)) { drawMic(if (muted) Color.Black else Color.White, muted) }
            }
            if (c.hangUp != null || c.decline != null) {
                Spacer(Modifier.width(12.dp))
                CallButton(Color(0xFFFF3B30), "Akhiri", declined = true, onClick = onEnd)
            }
        }
    }
}

private fun callDuration(ms: Long): String {
    val secs = (ms / 1000).coerceAtLeast(0)
    return if (secs >= 3600) "%d:%02d:%02d".format(secs / 3600, secs / 60 % 60, secs % 60) else "%d:%02d".format(secs / 60, secs % 60)
}

/** Mikrofon garis, dengan coretan saat dibisukan. */
private fun DrawScope.drawMic(color: Color, slashed: Boolean) {
    val w = size.width
    val h = size.height
    val st = w * 0.09f
    drawRoundRect(color, Offset(w * 0.36f, h * 0.06f), Size(w * 0.28f, h * 0.5f), CornerRadius(w * 0.14f))
    drawArc(color, 0f, 180f, false, Offset(w * 0.22f, h * 0.2f), Size(w * 0.56f, h * 0.52f), style = Stroke(st, cap = StrokeCap.Round))
    drawLine(color, Offset(w * 0.5f, h * 0.72f), Offset(w * 0.5f, h * 0.9f), st, StrokeCap.Round)
    drawLine(color, Offset(w * 0.34f, h * 0.92f), Offset(w * 0.66f, h * 0.92f), st, StrokeCap.Round)
    if (slashed) {
        drawLine(Color.White, Offset(w * 0.14f, h * 0.08f), Offset(w * 0.86f, h * 0.92f), st * 2.2f, StrokeCap.Round)
        drawLine(color, Offset(w * 0.14f, h * 0.08f), Offset(w * 0.86f, h * 0.92f), st, StrokeCap.Round)
    }
}

@Composable
private fun CallAvatar(c: Call, size: Dp) {
    val bmp = c.avatar
    if (bmp != null) {
        val img = remember(bmp) { bmp.asImageBitmap() }
        Image(img, null, Modifier.size(size).clip(CircleShape), contentScale = ContentScale.Crop)
    } else {
        Box(Modifier.size(size).clip(CircleShape).background(Color(0xFF636366)), contentAlignment = Alignment.Center) {
            BasicText(
                c.name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "?",
                style = TextStyle(Color.White, (size.value * 0.42f).sp, FontWeight.SemiBold),
            )
        }
    }
}

@Composable
private fun CallButton(color: Color, label: String, declined: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(color)
            .clickable(onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(24.dp)) { drawHandset(Color.White, if (declined) 135f else 0f) }
    }
}

/** Pil panggilan: telepon hijau di kiri kamera; nama (berdering) atau durasi (berlangsung) di kanan. */
@Composable
private fun CallPill(c: Call, wall: State<Long>, pillHeight: Dp) {
    val cap = pillHeight / 2
    Row(
        Modifier.fillMaxSize().padding(start = cap - 9.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(18.dp)) { drawHandset(Green, 0f) }
        Spacer(Modifier.weight(1f))
        if (c.incoming) {
            BasicText(
                c.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = TextStyle(Color.White, 13.sp, FontWeight.SemiBold, textAlign = TextAlign.End),
                modifier = Modifier.width(96.dp),
            )
        } else {
            BasicText(
                callDuration(wall.value - c.since),
                style = TextStyle(Green, 13.sp, FontWeight.SemiBold, fontFeatureSettings = "tnum"),
            )
        }
    }
}

/** Gagang telepon (ikon "call" Material Icons, Apache 2.0), bisa diputar untuk tombol tolak. */
private val HandsetPath by lazy {
    PathParser().parsePathString(
        "M6.62,10.79c1.44,2.83 3.76,5.14 6.59,6.59l2.2,-2.2c0.27,-0.27 0.67,-0.36 1.02,-0.24 1.12,0.37 2.33,0.57 3.57,0.57 " +
            "0.55,0 1,0.45 1,1V20c0,0.55 -0.45,1 -1,1 -9.39,0 -17,-7.61 -17,-17 0,-0.55 0.45,-1 1,-1h3.5c0.55,0 1,0.45 1,1 " +
            "0,1.25 0.2,2.45 0.57,3.57 0.11,0.35 0.03,0.74 -0.25,1.02l-2.2,2.2z",
    ).toPath()
}

private fun DrawScope.drawHandset(color: Color, rotation: Float) {
    withTransform({
        rotate(rotation, Offset(size.width / 2, size.height / 2))
        scale(size.width / 24f, size.height / 24f, Offset.Zero)
    }) { drawPath(HandsetPath, color) }
}

/** Tinggi island saat ditarik: ke bawah bertambah, ke atas menyusut sampai setinggi pil. */
private fun pulledHeight(h: Float, pull: Float, min: Float): Float = (h + pull).coerceAtLeast(minOf(h, min))

/** Geser ke atas untuk menutup panel (tidak mengganggu ketuk dan geser kiri-kanan di dalamnya). */
private fun Modifier.swipeUp(enabled: Boolean, onUp: () -> Unit): Modifier = composed {
    val action by rememberUpdatedState(onUp)
    if (!enabled) this
    else pointerInput(Unit) {
        var total = 0f
        detectVerticalDragGestures(
            onDragStart = { total = 0f },
            onDragEnd = { if (total < -32.dp.toPx()) action() },
        ) { _, amount -> total += amount }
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
private fun Compact(t: Track, accent: Color, pillHeight: Dp, lyrics: Lyrics?, index: Int?, camBottom: Dp) {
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
    Box(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = LyricPill.inset, end = LyricPill.inset, top = LyricPill.inset)
                .height(LyricPill.icon),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Artwork(t.art, accent, LyricPill.icon, 7.dp)
            Spacer(Modifier.weight(1f))
            Bars(accent, t.playing, Modifier.size(LyricPill.icon, 14.dp))
        }
        // Baris lirik tepat di tengah antara bawah kamera dan bawah pil.
        Box(
            Modifier.fillMaxSize().padding(top = camBottom, start = LyricPill.inset + 6.dp, end = LyricPill.inset + 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            LyricLine(
                text = index?.let { lyrics.lines[it].text }.orEmpty(),
                key = index ?: -1,
                style = TextStyle(
                    Color.White, 13.sp, FontWeight.Medium, textAlign = TextAlign.Center,
                    fontFamily = lyricFamily(Prefs.lyricFont.flow.collectAsState().value),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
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
                Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp)
                    .semantics { contentDescription = "Mengisi daya, ${p.level} persen" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Baterai hijau terisi sesuai level, petir kecil di sebelahnya.
                Canvas(Modifier.size(24.dp, 12.dp)) { drawBattery(Green, p.level / 100f) }
                Spacer(Modifier.width(3.dp))
                Canvas(Modifier.size(8.dp, 11.dp)) { drawBolt(Green) }
                Spacer(Modifier.weight(1f))
                BasicText("${p.level}%", style = TextStyle(Green, 13.sp, FontWeight.SemiBold, fontFeatureSettings = "tnum"))
            }
        }
        // Pil ringkas ala island: ikon di kiri kamera, keterangan singkat di kanan kamera.
        is Pill.Device -> {
            val cap = pillHeight / 2
            Row(
                Modifier.fillMaxSize().padding(start = cap - 9.dp, end = 12.dp)
                    .semantics { contentDescription = "${p.name} tersambung" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(18.dp)) { drawHeadphones(Blue) }
                Spacer(Modifier.weight(1f))
                BasicText(
                    p.name, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = TextStyle(Color.White, 13.sp, FontWeight.SemiBold, textAlign = TextAlign.End),
                    modifier = Modifier.width(96.dp),
                )
            }
        }
        is Pill.Battery -> {
            val red = if (p.level <= 10) Color(0xFFFF453A) else Orange
            val cap = pillHeight / 2
            Row(
                Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp)
                    .semantics { contentDescription = "Baterai lemah, sisa ${p.level} persen" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(24.dp, 12.dp)) { drawBattery(red, p.level / 100f) }
                Spacer(Modifier.weight(1f))
                BasicText("${p.level}%", style = TextStyle(red, 13.sp, FontWeight.SemiBold, fontFeatureSettings = "tnum"))
            }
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
        is Pill.Notice -> NoticeCollapsed(p)
    }
}

/** Headphone: bando setengah lingkaran dan dua bantalan telinga. */
private fun DrawScope.drawHeadphones(color: Color) {
    val w = size.width
    val h = size.height
    val st = w * 0.11f
    drawArc(color, 180f, 180f, false, Offset(w * 0.12f, h * 0.1f), Size(w * 0.76f, h * 0.8f), style = Stroke(st, cap = StrokeCap.Round))
    drawRoundRect(color, Offset(w * 0.06f, h * 0.5f), Size(w * 0.24f, h * 0.42f), CornerRadius(w * 0.08f))
    drawRoundRect(color, Offset(w * 0.7f, h * 0.5f), Size(w * 0.24f, h * 0.42f), CornerRadius(w * 0.08f))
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
            Spacer(Modifier.height(4.dp))
            AppleLyrics(lyrics, index, Modifier.fillMaxWidth().weight(1f))
            Spacer(Modifier.height(4.dp))
        } else {
            Spacer(Modifier.height(10.dp))
        }
        Progress(t, clock, accent, active)
        if (lyrics == null) Spacer(Modifier.weight(1f)) else Spacer(Modifier.height(2.dp))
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

/**
 * Lirik ala Apple Music: teks besar tebal rata kiri, baris yang sedang dinyanyikan putih terang,
 * baris lain redup dan sedikit kabur (makin jauh makin kabur), menggulir halus dengan pegas.
 * Baris sebelumnya masih mengintip di atas, tepi atas dan bawah memudar.
 */
@Composable
private fun AppleLyrics(lyrics: Lyrics, index: Int?, modifier: Modifier) {
    val lines = lyrics.lines
    val tops = remember(lyrics) { mutableStateMapOf<Int, Float>() }
    val sub = LyricExtras.sub.collectAsState().value?.takeIf { it.of === lyrics }?.lines
    val family = lyricFamily(Prefs.lyricFont.flow.collectAsState().value)
    val fontSize = lyricSize(Prefs.lyricSize.flow.collectAsState().value)
    val i = index ?: -1
    val density = LocalDensity.current
    val anchorPx = with(density) { 26.dp.toPx() }
    val target = if (i >= 0) tops[i] ?: 0f else 0f
    val scroll by animateFloatAsState(target, spring(dampingRatio = 0.92f, stiffness = 95f), label = "lyricScroll")
    Box(
        modifier
            .clipToBounds()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Transparent, 0.22f to Color.Black, 0.78f to Color.Black, 1f to Color.Transparent,
                    ),
                    blendMode = BlendMode.DstIn,
                )
            },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .wrapContentHeight(Alignment.Top, unbounded = true)
                .graphicsLayer { translationY = anchorPx - scroll },
        ) {
            lines.forEachIndexed { k, line ->
                AppleLyricLine(
                    text = line.text.ifBlank { "•  •  •" },
                    sub = sub?.getOrNull(k),
                    family = family,
                    fontSize = fontSize,
                    distance = if (i < 0) k + 1 else k - i,
                    modifier = Modifier.onPlaced { tops[k] = it.positionInParent().y },
                )
            }
        }
    }
}

@Composable
private fun AppleLyricLine(text: String, sub: String?, family: FontFamily, fontSize: TextUnit, distance: Int, modifier: Modifier) {
    val current = distance == 0
    val alpha by animateFloatAsState(
        when {
            current -> 1f
            distance < 0 -> 0.26f
            else -> 0.42f
        },
        tween(420), label = "lyricAlpha",
    )
    val scale by animateFloatAsState(if (current) 1f else 0.965f, spring(dampingRatio = 0.8f, stiffness = 260f), label = "lyricScale")
    // Kabur hanya di Android 12+ (RenderEffect); di bawahnya cukup redup.
    val blur = if (current) 0.dp else (abs(distance).coerceAtMost(3) * 1.1f).dp
    Column(
        modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 6.dp, end = 12.dp)
            .graphicsLayer {
                this.alpha = alpha
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0.5f)
            }
            .then(if (blur > 0.dp) Modifier.blur(blur, BlurredEdgeTreatment.Unbounded) else Modifier),
    ) {
        BasicText(
            text,
            style = TextStyle(
                Color.White, fontSize, FontWeight.Bold, fontFamily = family,
                lineHeight = fontSize * 1.25f, letterSpacing = (-0.2).sp,
            ),
        )
        // Romanisasi / terjemahan: lebih kecil dan redup, seperti Apple Music.
        if (sub != null) {
            BasicText(
                sub,
                style = TextStyle(Color.White.copy(alpha = 0.62f), fontSize * 0.7f, FontWeight.Medium, fontFamily = family, lineHeight = fontSize * 0.9f),
                modifier = Modifier.padding(top = 2.dp),
            )
        }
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
    val style = Prefs.seekStyle.flow.collectAsState().value.let { if (it == "line") "standard" else it }
    val thickPref = Prefs.seekThick.flow.collectAsState().value
    val ambient = LocalAmbient.current
    // Gelombang merata saat dijeda atau diseret.
    val wave by animateFloatAsState(if (isWaveStyle(style) && t.playing && active && drag == null) 1f else 0f, tween(450), label = "wave")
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
            val base = seekThickness(style, thickPref)
            val thick by animateDpAsState((if (drag != null) base * 1.5f else base).dp, label = "thick")
            Canvas(Modifier.fillMaxWidth().height(28.dp)) {
                drawSeek(frac, accent, style, thick.toPx(), drag != null, wave) { ambient.value }
            }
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
    val ringer by Shortcuts.ringer.collectAsState()
    val context = LocalContext.current
    fun act(a: Action) {
        // Senter dan mode suara membiarkan panel terbuka supaya statusnya terlihat; aksi lain menutup panel.
        if (a != Action.Flashlight && a != Action.Ringer) collapse()
        Shortcuts.run(a)
    }
    val tiles = buildList {
        if (Shortcuts.hasTorch) add(Tile("Senter", if (torchOn) "Nyala" else "Mati", SystemIcon.Torch, Action.Flashlight, torchOn))
        add(Tile("Screenshot", "Ambil layar", SystemIcon.Screenshot, Action.Screenshot))
        add(Tile("Kunci", "Matikan layar", SystemIcon.Lock, Action.Lock))
        add(
            when (ringer) {
                AudioManager.RINGER_MODE_SILENT -> Tile("Senyap", "Jangan Ganggu", SystemIcon.BellOff, Action.Ringer, true, Color(0xFFFF453A))
                AudioManager.RINGER_MODE_VIBRATE -> Tile("Getar", "Ketuk: senyap", SystemIcon.Vibrate, Action.Ringer, true, Orange)
                else -> Tile("Bunyi", "Ketuk: getar", SystemIcon.Bell, Action.Ringer)
            },
        )
    }
    Column(Modifier.fillMaxSize().padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 10.dp)) {
        // Aksi sistem: kotak besar dengan ikon, nama, dan keterangan; mudah dibedakan dari app.
        tiles.chunked(2).forEachIndexed { i, row ->
            if (i > 0) Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { tile -> ActionTile(tile, Modifier.weight(1f)) { act(tile.action) } }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(12.dp))
        // App favorit: ikon bulat seperti di layar utama, plus tombol tambah kalau belum 4.
        Row(Modifier.fillMaxWidth()) {
            favorites.take(4).forEach { app ->
                AppSlot(app.label, Modifier.weight(1f), onClick = { act(Action.App(app.pkg)) }) {
                    Artwork(app.icon, Chip, 44.dp, 13.dp)
                }
            }
            if (favorites.size < 4) {
                AppSlot("Tambah", Modifier.weight(1f), onClick = { act(Action.App(context.packageName)) }) {
                    Canvas(Modifier.size(44.dp)) {
                        drawRoundRect(
                            Color(0xFF48484A), cornerRadius = CornerRadius(13.dp.toPx()),
                            style = Stroke(1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 6f))),
                        )
                        val c = Offset(size.width / 2, size.height / 2)
                        val l = 8.dp.toPx()
                        drawLine(Dim, Offset(c.x - l, c.y), Offset(c.x + l, c.y), 2.dp.toPx(), StrokeCap.Round)
                        drawLine(Dim, Offset(c.x, c.y - l), Offset(c.x, c.y + l), 2.dp.toPx(), StrokeCap.Round)
                    }
                }
            }
            repeat((4 - favorites.size).coerceAtLeast(0).let { if (it > 0) it - 1 else 0 }) { Spacer(Modifier.weight(1f)) }
        }
    }
}

private enum class SystemIcon { Torch, Screenshot, Lock, Bell, BellOff, Vibrate }

private class Tile(
    val title: String, val sub: String, val icon: SystemIcon, val action: Action,
    val active: Boolean = false, val tint: Color = Yellow,
)

private val TileBg = Color(0xFF1C1C1E)
private val Yellow = Color(0xFFFFD60A)

/** Kotak aksi: ikon dalam lingkaran, nama, dan keterangan/status. Aktif (senter nyala) = lingkaran kuning. */
@Composable
private fun ActionTile(tile: Tile, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(56.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(TileBg)
            .clickable(onClickLabel = tile.title, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(if (tile.active) tile.tint else Chip),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(18.dp)) {
                drawSystemIcon(tile.icon, if (tile.active && tile.tint == Yellow) Color.Black else Color.White)
            }
        }
        Column(Modifier.padding(start = 10.dp)) {
            BasicText(tile.title, maxLines = 1, style = TextStyle(Color.White, 13.sp, FontWeight.SemiBold))
            BasicText(tile.sub, maxLines = 1, style = TextStyle(if (tile.active && tile.tint == Yellow) Yellow else Dim, 11.sp))
        }
    }
}

@Composable
private fun AppSlot(label: String, modifier: Modifier, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(14.dp)).clickable(onClickLabel = label, onClick = onClick).padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        icon()
        BasicText(
            label, maxLines = 1, overflow = TextOverflow.Ellipsis,
            style = TextStyle(Dim, 11.sp, textAlign = TextAlign.Center),
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 2.dp, end = 2.dp),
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
        SystemIcon.BellOff -> {
            drawSystemIcon(SystemIcon.Bell, color)
            drawLine(color, Offset(w * 0.1f, h * 0.08f), Offset(w * 0.9f, h * 0.94f), st.width, StrokeCap.Round)
        }
        SystemIcon.Vibrate -> drawVibrate(color)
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