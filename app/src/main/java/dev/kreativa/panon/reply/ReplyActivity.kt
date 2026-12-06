package dev.kreativa.panon.reply

import android.app.ActivityOptions
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.mutableStateListOf
import dev.kreativa.panon.ui.NoticeMetrics
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dev.kreativa.panon.pills.Pill
import dev.kreativa.panon.settings.Prefs
import dev.kreativa.panon.ui.Ink
import dev.kreativa.panon.ui.NoticeExpanded
import dev.kreativa.panon.ui.ReplyBox
import dev.kreativa.panon.ui.SentBox
import dev.kreativa.panon.ui.drawIslandRim
import dev.kreativa.panon.ui.drawIslandShadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Layar balas: jendela transparan yang menggambar panel balas tepat di posisi island,
 * supaya keyboard bisa dipakai (jendela overlay aksesibilitas tidak bisa menerima ketikan dengan benar).
 * Tidak ada tombol tutup: geser panel ke atas, ketuk di luar, atau tombol kembali.
 */
class ReplyActivity : ComponentActivity() {
    private val closing = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val n = Replies.active.value
        if (n == null || n.reply == null || Replies.card.value == null) {
            end()
            return
        }
        window.setWindowAnimations(0)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
        // Panel menempati area status bar, seperti island: sembunyikan ikon status bar selama membalas.
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.statusBars())
        }
        onBackPressedDispatcher.addCallback(this) { closing.value = true }
        setContent { ReplyScreen(n, closing, ::end, ::openApp) }
    }

    override fun onStop() {
        super.onStop()
        // Ditinggal ke app lain atau layar mati: tutup tanpa animasi.
        if (!isFinishing) end()
    }

    private fun end() {
        Replies.done()
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    private fun openApp(n: Pill.Notice) {
        n.intent?.let { pi ->
            runCatching {
                val opts = if (Build.VERSION.SDK_INT >= 34) {
                    ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                        .toBundle()
                } else null
                pi.send(this, 0, null, null, null, null, opts)
            }
        }
        end()
    }
}

@Composable
private fun ReplyScreen(
    n: Pill.Notice,
    closing: MutableState<Boolean>,
    end: () -> Unit,
    openApp: (Pill.Notice) -> Unit,
) {
    val card = Replies.card.collectAsState().value ?: return
    val home by Replies.home.collectAsState()
    val handoff by Replies.handoff.collectAsState()
    val context = LocalContext.current
    val density = LocalDensity.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    var text by remember { mutableStateOf("") }
    // false = gagal kirim (tampil sebentar). Berhasil tidak menutup layar: bisa membalas lagi.
    var sent by remember { mutableStateOf<Boolean?>(null) }
    var justSent by remember { mutableStateOf(false) }
    // Isi percakapan ikut notifikasi terbaru: pesan baru dari pengirim langsung muncul di sini.
    val live by Replies.active.collectAsState()
    var cur by remember { mutableStateOf(n) }
    live?.let { if (it.key == n.key) cur = it }
    // Riwayat selama layar ini terbuka. App pesan sering membuang pesan lama dari notifikasinya setelah dibalas,
    // jadi semua pesan yang pernah terlihat disimpan di sini, lalu diurutkan menurut waktu seperti chat.
    val seen = remember { mutableStateListOf<Line>() }
    // Balasan yang dikirim dari sini (waktu = saat dikirim), sampai app pengirim mencatatnya di notifikasi.
    val pending = remember { mutableStateListOf<Line>() }
    // Langsung saat komposisi (bukan efek), supaya frame pertama sudah sama dengan panel di island.
    remember(cur) {
        cur.lines.ifEmpty { listOf(Line(null, cur.text)) }.forEach { l ->
            val line = if (l.time > 0) l else l.copy(time = cur.time)
            if (seen.none { it.mine == line.mine && it.text == line.text && it.time == line.time }) seen.add(line)
        }
        cur
    }
    val lines = (
        seen + pending.filter { p -> seen.none { it.mine && it.text.trim() == p.text.trim() && abs(it.time - p.time) < 120_000 } }
        ).sortedBy { it.time }
    var visible by remember { mutableStateOf(false) }
    // 1 = panel balas, 0 = island diam. drag = geser jari (negatif ke atas).
    val p = remember { Animatable(1f) }
    val drag = remember { Animatable(0f) }

    // Frame pertama tergambar (belum terlihat): beri tahu Panon.
    LaunchedEffect(Unit) {
        withFrameNanos { }
        Replies.ready.value = true
    }
    // Panon sudah selesai membesar: tampilkan panel ini, baru Panon bersembunyi (dua frame kemudian).
    LaunchedEffect(handoff) {
        if (visible) return@LaunchedEffect
        if (!handoff) {
            // Pengaman: kalau Panon tidak memberi tanda dalam 1,2 detik, tampilkan saja.
            val signalled = withTimeoutOrNull(1_200) { while (!Replies.handoff.value) delay(16) } != null
            if (signalled) return@LaunchedEffect
        }
        visible = true
        withFrameNanos { }
        withFrameNanos { }
        Replies.showing.value = true
        focus.requestFocus()
        keyboard?.show()
    }

    // Tutup: panel mengecil kembali ke island, Panon muncul, lalu layar ini selesai.
    LaunchedEffect(closing.value) {
        if (!closing.value) return@LaunchedEffect
        keyboard?.hide()
        if (!visible || home == null) {
            end()
            return@LaunchedEffect
        }
        launch { drag.animateTo(0f, spring(dampingRatio = 0.9f, stiffness = 500f)) }
        p.animateTo(0f, spring(dampingRatio = 0.86f, stiffness = 420f, visibilityThreshold = 0.004f))
        Replies.showing.value = false
        withFrameNanos { }
        withFrameNanos { }
        end()
    }

    LaunchedEffect(sent) {
        if (sent == false) {
            delay(2_500)
            sent = null
        }
    }
    LaunchedEffect(justSent) {
        if (justSent) {
            delay(1_500)
            justSent = false
        }
    }

    fun send() {
        val msg = text.trim()
        val r = cur.reply ?: n.reply ?: return
        if (msg.isEmpty()) return
        val ok = Replies.send(context, n.key, r, msg)
        if (ok) {
            pending.add(Line(null, msg, mine = true, time = System.currentTimeMillis()))
            text = ""
            justSent = true
        } else {
            sent = false
        }
    }

    // Tinggi panel ikut jumlah pesan (maks. 5 setelah terlihat; saat serah-terima sama dengan island: 3).
    val limit = if (visible) 5 else 3
    val baseH = NoticeMetrics.expanded(n).height
    val nowH = NoticeMetrics.expanded(lines.size.coerceAtMost(limit), cur.reply != null || n.reply != null).height
    val cardH by animateFloatAsState(card.h * (nowH / baseH), spring(dampingRatio = 0.8f, stiffness = 380f), label = "cardH")

    val h0 = home ?: card
    fun lerp(a: Float, b: Float) = b + (a - b) * p.value
    val left = lerp(card.left, h0.left)
    val top = lerp(card.top, h0.top) + drag.value * p.value
    val w = lerp(card.w, h0.w)
    val h = lerp(cardH, h0.h)
    val r = lerp(card.r, h0.r)
    // Isi memudar lebih cepat dari bentuknya, seperti island.
    val contentAlpha = ((p.value - 0.55f) / 0.45f).coerceIn(0f, 1f)

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { closing.value = true } },
    ) {
        if (!visible) return@Box
        if (Prefs.shadow.value) {
            Canvas(Modifier.fillMaxSize()) { drawIslandShadow(left, top, w, h, r) }
        }
        with(density) {
            Box(
                Modifier
                    .offset { IntOffset(left.roundToInt(), top.roundToInt()) }
                    .size(w.toDp(), h.toDp())
                    .clip(RoundedCornerShape(r.toDp()))
                    .background(Color.Black)
                    .pointerInput(Unit) {
                        // Geser ke atas untuk menutup; ke bawah hanya meregang sedikit.
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (drag.value < -40.dp.toPx()) closing.value = true
                                else scope.launch { drag.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 400f)) }
                            },
                            onDragCancel = { scope.launch { drag.animateTo(0f) } },
                        ) { change, amount ->
                            change.consume()
                            val k = if (drag.value + amount > 0) 0.2f else 1f
                            scope.launch { drag.snapTo(drag.value + amount * k) }
                        }
                    }
                    .pointerInput(Unit) { detectTapGestures { } },
            ) {
                Box(
                    Modifier
                        .wrapContentSize(Alignment.TopCenter, unbounded = true)
                        .requiredSize(card.w.toDp(), cardH.toDp())
                        .graphicsLayer { alpha = contentAlpha },
                ) {
                    // Glow ikut digambar oleh NoticeExpanded, sama seperti di island.
                    NoticeExpanded(
                        cur,
                        header = Modifier.clickable(
                            remember { MutableInteractionSource() }, indication = null, onClickLabel = "Buka ${n.appLabel}",
                        ) { openApp(cur) },
                        lines = lines,
                        maxLines = limit,
                    ) {
                        when (val s = sent) {
                            null -> ReplyBox(
                                placeholder = when {
                                    text.isNotEmpty() -> ""
                                    justSent -> "Terkirim ✓"
                                    else -> "Balas ke ${n.title}"
                                },
                                canSend = text.isNotBlank(),
                                sendModifier = Modifier
                                    .clickable(enabled = text.isNotBlank(), onClickLabel = "Kirim") { send() }
                                    .semantics { contentDescription = "Kirim" },
                            ) {
                                BasicTextField(
                                    value = text,
                                    onValueChange = { text = it },
                                    singleLine = true,
                                    textStyle = TextStyle(Color.White, 15.sp),
                                    cursorBrush = SolidColor(Ink.Blue),
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send,
                                    ),
                                    keyboardActions = KeyboardActions(onSend = { send() }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focus)
                                        .semantics { contentDescription = "Balasan untuk ${n.title}" },
                                )
                            }
                            else -> SentBox(s, n.appLabel)
                        }
                    }
                }
            }
        }
        // Tepi tipis seperti di island, di atas panel.
        Canvas(Modifier.fillMaxSize()) { drawIslandRim(left, top, w, h, r) }
    }
}
