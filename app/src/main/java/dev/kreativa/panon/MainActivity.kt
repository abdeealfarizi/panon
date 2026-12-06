package dev.kreativa.panon

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Color as AColor
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import dev.kreativa.panon.sessions.Sessions
import dev.kreativa.panon.settings.Preview
import dev.kreativa.panon.settings.Prefs
import dev.kreativa.panon.settings.SelfHeal
import dev.kreativa.panon.settings.SystemBanner
import dev.kreativa.panon.shortcuts.Gestures
import dev.kreativa.panon.shortcuts.Shortcuts
import dev.kreativa.panon.ui.Kit
import dev.kreativa.panon.ui.MusicChoices
import dev.kreativa.panon.ui.NavRow
import dev.kreativa.panon.ui.OptionRow
import dev.kreativa.panon.ui.PanonDialog
import dev.kreativa.panon.ui.PanonSlider
import dev.kreativa.panon.ui.PillButton
import dev.kreativa.panon.ui.RowDivider
import dev.kreativa.panon.ui.Section
import dev.kreativa.panon.ui.Segmented
import dev.kreativa.panon.ui.StatusDot
import dev.kreativa.panon.ui.TextAction
import dev.kreativa.panon.ui.ToggleRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Layar app, satu bahasa visual dengan island: latar hitam, kartu abu gelap, sakelar kapsul, tombol pil.
 * Urutan: status dan izin, cara pakai, lalu pengaturan per topik.
 */
class MainActivity : ComponentActivity() {

    private val overlayOn = mutableStateOf(false)
    private val mediaOn = mutableStateOf(false)
    private val bannerCanChange = mutableStateOf(false)
    private val bannerHidden = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            Box(Modifier.fillMaxSize().background(Kit.Bg)) {
                Column(
                    Modifier.safeDrawingPadding().verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                ) {
                    Spacer(Modifier.height(12.dp))
                    Hero(active = overlayOn.value && mediaOn.value)
                    Permissions(
                        overlayOn = overlayOn.value,
                        mediaOn = mediaOn.value,
                        openOverlay = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                        openMedia = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                    )
                    HowTo()
                    AppearanceSettings()
                    MusicSettings()
                    LyricSettings()
                    PillSettings(
                        bannerCanChange = bannerCanChange.value,
                        bannerHidden = bannerHidden.value,
                        onBanner = { hide ->
                            if (SystemBanner.setHidden(this@MainActivity, hide)) bannerHidden.value = hide
                        },
                        copyGrant = {
                            getSystemService(ClipboardManager::class.java)
                                .setPrimaryClip(ClipData.newPlainText("adb", SystemBanner.GRANT_COMMAND))
                            Toast.makeText(this@MainActivity, "Perintah ADB disalin", Toast.LENGTH_SHORT).show()
                        },
                    )
                    GestureSettings()
                    ShortcutSettings()
                    TimerSettings()
                    LayoutSettings()
                    if (bannerCanChange.value) SystemSettings()
                    Footer()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        SelfHeal.ensureOverlay(this)
        val a11y = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        overlayOn.value = a11y.contains("$packageName/")
        mediaOn.value = NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)
        bannerCanChange.value = SystemBanner.canChange(this)
        bannerHidden.value = SystemBanner.isHidden(this)
    }
}

/**
 * Kartu pembuka: pratinjau island kecil (cover, visualizer) di atas, nama app dan status di bawah.
 * Latarnya cahaya lembut seperti Aurora.
 */
@Composable
private fun Hero(active: Boolean) {
    val t = rememberInfiniteTransition(label = "hero")
    val phase by t.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(6000, easing = LinearEasing), RepeatMode.Restart), label = "phase")
    Box(
        Modifier.fillMaxWidth().height(208.dp).clip(RoundedCornerShape(30.dp)).background(Kit.Card)
            .border(0.75.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.Transparent)), RoundedCornerShape(30.dp)),
    ) {
        // Cahaya Aurora di belakang island.
        Canvas(Modifier.fillMaxSize()) {
            val cols = listOf(Kit.Indigo, Kit.Pink, Kit.Teal)
            cols.forEachIndexed { i, c ->
                val cx = size.width * (0.5f + 0.3f * sin(phase + i * 2.1f))
                val cy = size.height * (0.3f + 0.08f * sin(phase * 2 + i))
                val r = size.width * 0.42f
                drawCircle(Brush.radialGradient(listOf(c.copy(alpha = 0.28f), Color.Transparent), Offset(cx, cy), r), r, Offset(cx, cy))
            }
        }
        // Island mini.
        Box(
            Modifier.align(Alignment.TopCenter).padding(top = 30.dp).size(176.dp, 44.dp).clip(CircleShape)
                .background(Color.Black)
                .border(0.75.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f))), CircleShape),
        ) {
            Row(Modifier.fillMaxSize().padding(horizontal = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(28.dp).clip(RoundedCornerShape(9.dp))
                        .background(Brush.linearGradient(listOf(Kit.Orange, Kit.Pink, Kit.Indigo))),
                )
                Spacer(Modifier.weight(1f))
                // Kamera.
                Box(Modifier.size(14.dp).clip(CircleShape).background(Color(0xFF0E0E10)))
                Spacer(Modifier.weight(1f))
                Canvas(Modifier.size(22.dp, 16.dp).padding(end = 2.dp)) {
                    val n = 4
                    val gap = size.width * 0.12f
                    val w = (size.width - gap * (n - 1)) / n
                    repeat(n) { i ->
                        val s = 0.3f + 0.7f * (0.5f + 0.5f * sin(phase * (2 + i) + i * 1.7f))
                        val h = size.height * s
                        drawRoundRect(Kit.Pink, Offset(i * (w + gap), (size.height - h) / 2), Size(w, h), CornerRadius(w / 2))
                    }
                }
            }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 18.dp)) {
            BasicText("Panon", style = TextStyle(Kit.Text, 34.sp, FontWeight.Bold, letterSpacing = (-0.5).sp))
            BasicText(
                "Musik, lirik, panggilan, dan pemberitahuan di sekitar kamera.",
                style = TextStyle(Kit.Dim, 14.sp), modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
            )
            StatusDot(active, "Aktif", "Perlu izin")
        }
    }
}

@Composable
private fun Permissions(overlayOn: Boolean, mediaOn: Boolean, openOverlay: () -> Unit, openMedia: () -> Unit) {
    if (overlayOn && mediaOn) return
    Section("Perlu izin", Icons.Filled.Lock, Kit.Orange, footer = "Isi notifikasi hanya ditampilkan di layar, tidak disimpan dan tidak dikirim.") {
        PermissionRow(
            "Tampilkan Panon",
            "Aksesibilitas → Panon → aktifkan. Hanya untuk menggambar di atas status bar; isi layar tidak dibaca.",
            overlayOn, openOverlay,
        )
        RowDivider()
        PermissionRow(
            "Baca musik dan notifikasi",
            "Akses notifikasi → Panon → izinkan. Untuk lagu dari semua player dan pil notifikasi.",
            mediaOn, openMedia,
        )
    }
}

@Composable
private fun PermissionRow(title: String, body: String, done: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            BasicText(title, style = Kit.title)
            BasicText(body, style = Kit.body, modifier = Modifier.padding(top = 2.dp))
        }
        if (done) StatusDot(true, "Aktif", "") else PillButton("Izinkan", primary = true, onClick = onClick)
    }
}

/** Ringkasan gestur: gestur di kapsul kiri, akibatnya di kanan. */
@Composable
private fun HowTo() {
    Section("Cara pakai", Icons.Filled.Info, Kit.Blue, footer = "Panon bersembunyi saat HP miring (landscape), misalnya saat menonton video atau main game.") {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                "Ketuk" to "Buka panel musik atau timer",
                "Tarik ke bawah" to "Buka notifikasi dan langsung balas",
                "Geser ke atas" to "Tutup panel atau singkirkan pil",
                "Tahan" to "Panel shortcut",
                "Geser kiri / kanan" to "Lagu berikutnya / sebelumnya",
                "Ketuk di luar" to "Tutup panel",
            ).forEach { (gesture, action) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(132.dp)) {
                        BasicText(
                            gesture, style = TextStyle(Kit.Text, 13.sp, FontWeight.SemiBold),
                            modifier = Modifier.clip(CircleShape).background(Kit.Raised).padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    BasicText(action, style = TextStyle(Kit.Dim, 14.sp), modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AppearanceSettings() {
    val aurora by Prefs.aurora.flow.collectAsState()
    val shadow by Prefs.shadow.flow.collectAsState()
    val onLock by Prefs.showOnLock.flow.collectAsState()
    Section("Tampilan", Icons.Filled.Star, Kit.Purple) {
        ToggleRow("Aurora", "Cahaya warna album yang mengalir di dalam pil saat lagu diputar.", aurora) { Prefs.aurora.set(it) }
        RowDivider()
        ToggleRow("Bayangan", "Bayangan lembut di bawah pil supaya terlihat melayang.", shadow) { Prefs.shadow.set(it) }
        RowDivider()
        ToggleRow("Tampil di layar kunci", "Gembok di pil; isi notifikasi tetap disembunyikan.", onLock) { Prefs.showOnLock.set(it) }
    }
}

@Composable
private fun MusicSettings() {
    Section("Musik", Icons.Filled.PlayArrow, Kit.Pink) {
        ChoiceRow("Gaya seek bar", "seek", Prefs.seekStyle)
        RowDivider()
        ChoiceRow("Ketebalan seek bar", "thick", Prefs.seekThick)
        RowDivider()
        ChoiceRow("Latar panel musik", "bg", Prefs.musicBg)
    }
}

@Composable
private fun LyricSettings() {
    val show by Prefs.showLyrics.flow.collectAsState()
    val online by Prefs.lyricsOnline.flow.collectAsState()
    val roman by Prefs.lyricRoman.flow.collectAsState()
    val translate by Prefs.lyricTranslate.flow.collectAsState()
    Section(
        "Lirik", Icons.Filled.Edit, Kit.Indigo,
        footer = "Lirik sendiri: taruh \"Artis - Judul.lrc\" di Android/data/dev.kreativa.panon/files/lyrics/.",
    ) {
        ToggleRow("Tampilkan lirik", "Baris lirik di pil dan lirik bergulir di panel musik.", show) { Prefs.showLyrics.set(it) }
        RowDivider()
        ToggleRow(
            "Cari lirik online", "Dari LRCLIB; hanya judul, artis, album, dan durasi yang dikirim.",
            checked = online, enabled = show,
        ) { Prefs.lyricsOnline.set(it) }
        RowDivider()
        ChoiceRow("Font lirik", "font", Prefs.lyricFont)
        RowDivider()
        ChoiceRow("Ukuran lirik", "size", Prefs.lyricSize)
        RowDivider()
        ToggleRow(
            "Romanisasi", "Korea, Jepang (kana), Mandarin, Rusia, dll. juga ditulis dengan huruf Latin. Tanpa internet.",
            checked = roman, enabled = show,
        ) { Prefs.lyricRoman.set(it) }
        RowDivider()
        ToggleRow(
            "Terjemahan", "Ke bahasa HP, di bawah tiap baris. Teks lirik dikirim ke Google Translate, sekali per lagu.",
            checked = translate, enabled = show,
        ) { Prefs.lyricTranslate.set(it) }
    }
}

/** Baris pilihan: nilai sekarang di kanan, ketuk untuk memilih. */
@Composable
private fun ChoiceRow(title: String, group: String, pref: Prefs.Text) {
    val options = MusicChoices.getValue(group)
    val current by pref.flow.collectAsState()
    var open by remember { mutableStateOf(false) }
    NavRow(title, options.firstOrNull { it.first == current || (it.first == "standard" && current == "line") }?.second ?: options.first().second) { open = true }
    if (open) {
        PanonDialog(title, onDismiss = { open = false }) {
            options.forEach { (id, label) ->
                OptionRow(label, current == id) {
                    pref.set(id)
                    open = false
                }
            }
        }
    }
}

@Composable
private fun PillSettings(
    bannerCanChange: Boolean,
    bannerHidden: Boolean,
    onBanner: (Boolean) -> Unit,
    copyGrant: () -> Unit,
) {
    val notice by Prefs.pillNotice.flow.collectAsState()
    val charging by Prefs.pillCharging.flow.collectAsState()
    val device by Prefs.pillDevice.flow.collectAsState()
    val battery by Prefs.pillBattery.flow.collectAsState()
    val ringerOn by Prefs.pillRinger.flow.collectAsState()
    val quickReply by Prefs.quickReply.flow.collectAsState()
    val call by Prefs.pillCall.flow.collectAsState()
    Section("Pemberitahuan", Icons.Filled.Notifications, Kit.Red) {
        ToggleRow("Notifikasi", "Isi pesan disembunyikan saat layar terkunci.", notice) { Prefs.pillNotice.set(it) }
        RowDivider()
        ToggleRow(
            "Balas cepat", "Tarik notifikasi WhatsApp, Telegram, SMS, dll. ke bawah untuk membalas.",
            quickReply, enabled = notice,
        ) { Prefs.quickReply.set(it) }
        RowDivider()
        ToggleRow("Panggilan", "Angkat, tolak, bisukan, dan akhiri dari island.", call) { Prefs.pillCall.set(it) }
        RowDivider()
        ToggleRow("Mulai mengisi daya", null, charging) { Prefs.pillCharging.set(it) }
        RowDivider()
        ToggleRow("Earbuds dan speaker", null, device) { Prefs.pillDevice.set(it) }
        RowDivider()
        ToggleRow("Baterai lemah", "Saat turun ke 20% dan 10%.", battery) { Prefs.pillBattery.set(it) }
        RowDivider()
        ToggleRow("Mode dering", "Saat berganti bunyi, getar, atau senyap.", ringerOn) { Prefs.pillRinger.set(it) }
        RowDivider()
        ToggleRow(
            "Sembunyikan banner sistem", "Supaya notifikasi tidak muncul dua kali. Tetap masuk ke panel notifikasi.",
            checked = bannerHidden, enabled = bannerCanChange, onChange = onBanner,
        )
        if (!bannerCanChange) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                BasicText("Butuh izin sekali lewat ADB dari komputer:", style = Kit.body)
                BasicText(
                    SystemBanner.GRANT_COMMAND,
                    style = TextStyle(Kit.Text, 12.sp, fontFamily = FontFamily.Monospace),
                    modifier = Modifier.padding(vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(Kit.Raised).padding(12.dp),
                )
                PillButton("Salin perintah", onClick = copyGrant)
            }
        }
    }
}

/** Gestur pil yang bisa diatur: ketuk, ketuk dua kali, tahan. */
@Composable
private fun GestureSettings() {
    val ctx = LocalContext.current
    val tap by Prefs.gestureTap.flow.collectAsState()
    val double by Prefs.gestureDouble.flow.collectAsState()
    val hold by Prefs.gestureHold.flow.collectAsState()
    var editing by remember { mutableStateOf<Pair<String, Prefs.Text>?>(null) }
    Section(
        "Gestur pil", Icons.Filled.ThumbUp, Kit.Orange,
        footer = "Saat ada lagu, ketuk selalu membuka kontrol musik (kecuali video pendek seperti TikTok).",
    ) {
        NavRow("Ketuk", Gestures.label(ctx, tap)) { editing = "Ketuk" to Prefs.gestureTap }
        RowDivider()
        NavRow("Ketuk dua kali", Gestures.label(ctx, double)) { editing = "Ketuk dua kali" to Prefs.gestureDouble }
        RowDivider()
        NavRow("Tahan", Gestures.label(ctx, hold)) { editing = "Tahan" to Prefs.gestureHold }
    }
    editing?.let { (title, pref) -> GesturePicker(title, pref) { editing = null } }
}

/** Pilih aksi untuk satu gestur, atau pilih app yang dibuka. */
@Composable
private fun GesturePicker(title: String, pref: Prefs.Text, close: () -> Unit) {
    val ctx = LocalContext.current
    val current by pref.flow.collectAsState()
    var pickApp by remember { mutableStateOf(false) }
    if (pickApp) {
        AppPicker(exclude = emptyList(), onDismiss = { pickApp = false }) { pkg ->
            pref.set(Gestures.APP + pkg)
            close()
        }
        return
    }
    PanonDialog(title, onDismiss = close) {
        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
            Gestures.choices.forEach { (id, label) ->
                OptionRow(label, current == id) {
                    pref.set(id)
                    close()
                }
            }
            OptionRow(
                if (current.startsWith(Gestures.APP)) Gestures.label(ctx, current) + "…" else "Buka app…",
                current.startsWith(Gestures.APP),
            ) { pickApp = true }
            if (pref === Prefs.gestureDouble) {
                BasicText(
                    "Kalau diisi, ketuk biasa sedikit lebih lambat karena menunggu ketukan kedua.",
                    style = Kit.body, modifier = Modifier.padding(horizontal = 22.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/** Daftar app yang bisa dibuka, untuk gestur dan app favorit. */
@Composable
private fun AppPicker(exclude: List<String>, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val ctx = LocalContext.current
    var apps by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
    LaunchedEffect(Unit) { apps = withContext(Dispatchers.IO) { Shortcuts.launchableApps(ctx) } }
    PanonDialog("Pilih app", onDismiss = onDismiss) {
        val list = apps
        if (list == null) {
            BasicText("Memuat daftar app…", style = Kit.body, modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp))
        } else {
            LazyColumn(Modifier.heightIn(max = 440.dp)) {
                items(list.filter { it.first !in exclude }, key = { it.first }) { (pkg, label) ->
                    OptionRow(label, false) { onPick(pkg) }
                }
            }
        }
    }
}

@Composable
private fun ShortcutSettings() {
    val ctx = LocalContext.current
    val favorites by Shortcuts.favorites.collectAsState()
    var picking by remember { mutableStateOf(false) }

    fun save(pkgs: List<String>) {
        Prefs.favoriteApps.set(pkgs.joinToString(","))
        Shortcuts.reloadFavorites(ctx)
    }

    Section(
        "Shortcut", Icons.Filled.Favorite, Kit.Teal,
        footer = "Panel shortcut berisi senter, screenshot, kunci layar, mode suara, dan sampai 4 app favorit.",
    ) {
        favorites.forEachIndexed { i, app ->
            if (i > 0) RowDivider()
            Row(
                Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                app.icon?.let {
                    Image(it.asImageBitmap(), null, Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)))
                }
                BasicText(app.label, style = Kit.title, modifier = Modifier.weight(1f).padding(start = 12.dp))
                TextAction("Hapus", Kit.Red) { save(Shortcuts.favoritePackages() - app.pkg) }
            }
        }
        if (favorites.isNotEmpty()) RowDivider()
        Row(
            Modifier.fillMaxWidth().heightIn(min = 54.dp)
                .clickable(enabled = favorites.size < 4) { picking = true }.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Add, null, tint = if (favorites.size < 4) Kit.Blue else Kit.Dim, modifier = Modifier.size(22.dp))
            BasicText(
                if (favorites.size < 4) "Tambah app favorit" else "Sudah 4 app (maksimal)",
                style = TextStyle(if (favorites.size < 4) Kit.Blue else Kit.Dim, 16.sp, FontWeight.Medium),
                modifier = Modifier.padding(start = 10.dp),
            )
        }
    }

    if (picking) {
        AppPicker(exclude = Shortcuts.favoritePackages(), onDismiss = { picking = false }) { pkg ->
            save(Shortcuts.favoritePackages() + pkg)
            picking = false
        }
    }
}

@Composable
private fun TimerSettings() {
    val session by Sessions.current.collectAsState()
    Section("Timer dan fokus", Icons.Filled.DateRange, Kit.Orange, footer = "Bisa juga dimulai dengan mengetuk Panon saat diam.") {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 25).forEach { m ->
                    PillButton("$m mnt", Modifier.weight(1f)) { Sessions.startTimer(m) }
                }
            }
            PillButton("Mulai sesi fokus · 25 + 5 menit", Modifier.fillMaxWidth(), color = Kit.Green, textColor = Color.Black) {
                Sessions.startFocus()
            }
            if (session != null) {
                PillButton("Hentikan yang sedang berjalan", Modifier.fillMaxWidth(), textColor = Kit.Red) { Sessions.stop() }
            }
        }
    }
}

/** Ukuran dan posisi, terpisah untuk saat diam dan saat terbuka. Tab Terbuka menampilkan panel sebagai pratinjau. */
@Composable
private fun LayoutSettings() {
    var openTab by remember { mutableStateOf(false) }
    DisposableEffect(openTab) {
        Preview.open.value = openTab
        onDispose { Preview.open.value = false }
    }
    Section(
        "Ukuran dan posisi", Icons.Filled.Edit, Kit.Blue,
        footer = if (openTab) "Panel terbuka tampil di atas layar sebagai pratinjau." else "Lihat pil di atas layar saat menggeser.",
    ) {
        Column(Modifier.padding(16.dp)) {
            Segmented(listOf("Saat diam", "Saat terbuka"), if (openTab) 1 else 0, { openTab = it == 1 })
            Spacer(Modifier.height(8.dp))
            val (wPref, hPref, xPref, yPref) = if (openTab) Prefs.openLayout else Prefs.idleLayout
            SliderRow("Lebar", wPref, percent = true)
            SliderRow("Tinggi", hPref, percent = true)
            SliderRow("Geser horizontal", xPref, percent = false)
            SliderRow("Geser vertikal", yPref, percent = false)
            TextAction("Kembalikan bawaan", modifier = Modifier.padding(top = 4.dp)) {
                (if (openTab) Prefs.openLayout else Prefs.idleLayout).forEach { it.reset() }
            }
        }
    }
}

@Composable
private fun SliderRow(label: String, pref: Prefs.Num, percent: Boolean) {
    val value by pref.flow.collectAsState()
    Column(Modifier.padding(top = 10.dp)) {
        Row(Modifier.padding(horizontal = 2.dp)) {
            BasicText(label, style = TextStyle(Kit.Text, 15.sp), modifier = Modifier.weight(1f))
            BasicText(
                if (percent) "${(value * 100).roundToInt()}%" else "${value.roundToInt()} dp",
                style = TextStyle(Kit.Dim, 15.sp, fontFeatureSettings = "tnum"),
            )
        }
        PanonSlider(value, pref.range, label) { pref.set(it) }
    }
}

@Composable
private fun SystemSettings() {
    val restore by Prefs.autoRestore.flow.collectAsState()
    val ctx = LocalContext.current
    Section("Sistem", Icons.Filled.Settings, Color(0xFF636366)) {
        ToggleRow(
            "Pulihkan otomatis",
            "Nyalakan Panon lagi kalau sistem mematikannya. Matikan dulu kalau ingin menonaktifkan Panon lewat Aksesibilitas.",
            restore,
        ) {
            Prefs.autoRestore.set(it)
            if (it) SelfHeal.ensureOverlay(ctx)
        }
    }
}

@Composable
private fun Footer() {
    val ctx = LocalContext.current
    val version = remember {
        runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull().orEmpty()
    }
    BasicText(
        "Panon $version · tanpa iklan, tanpa telemetri",
        style = TextStyle(Kit.Dim, 12.sp),
        modifier = Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 24.dp),
    )
}
