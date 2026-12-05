package dev.kreativa.panon

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import dev.kreativa.panon.sessions.Sessions
import dev.kreativa.panon.shortcuts.Shortcuts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import dev.kreativa.panon.settings.Prefs
import dev.kreativa.panon.settings.Preview
import dev.kreativa.panon.settings.SelfHeal
import dev.kreativa.panon.settings.SystemBanner
import kotlin.math.roundToInt

/** Layar app: izin yang dibutuhkan, lalu pengaturan yang dikelompokkan per topik. */
class MainActivity : ComponentActivity() {

    private val overlayOn = mutableStateOf(false)
    private val mediaOn = mutableStateOf(false)
    private val bannerCanChange = mutableStateOf(false)
    private val bannerHidden = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val ctx = LocalContext.current
            val scheme = if (isSystemInDarkTheme()) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
            MaterialTheme(colorScheme = scheme) {
                Surface(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.safeDrawingPadding().verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Spacer(Modifier.height(24.dp))
                        Text(
                            "Panon", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        )
                        Text(
                            "Musik, lirik, timer dan pemberitahuan di sekitar kamera.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                        Permissions(
                            overlayOn = overlayOn.value,
                            mediaOn = mediaOn.value,
                            openOverlay = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                            openMedia = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                        )
                        HowTo()
                        AppearanceSettings()
                        MusicSettings()
                        TimerSettings()
                        ShortcutSettings()
                        LayoutSettings()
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
                        if (bannerCanChange.value) SystemSettings()
                        Spacer(Modifier.height(32.dp))
                    }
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

/** Judul grup di luar kartu + kartu berisi baris pengaturan. */
@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Text(
        title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp, top = 24.dp, bottom = 8.dp),
    )
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(vertical = 4.dp)) { content() }
    }
}

@Composable
private fun Divider() = HorizontalDivider(
    Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
)

@Composable
private fun Hint(text: String, modifier: Modifier = Modifier) = Text(
    text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = modifier,
)

/** Seluruh baris bisa diketuk (bukan hanya saklarnya), minimal setinggi 56dp. */
@Composable
private fun ToggleRow(title: String, body: String?, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .alpha(if (enabled) 1f else 0.45f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (body != null) Hint(body)
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
private fun Permissions(overlayOn: Boolean, mediaOn: Boolean, openOverlay: () -> Unit, openMedia: () -> Unit) {
    if (overlayOn && mediaOn) return
    Group("Perlu izin") {
        PermissionRow(
            "Tampilkan Panon",
            "Aksesibilitas → Panon → aktifkan. Hanya untuk menggambar di atas status bar; isi layar tidak dibaca.",
            overlayOn, openOverlay,
        )
        Divider()
        PermissionRow(
            "Baca musik dan notifikasi",
            "Akses notifikasi → Panon → izinkan. Untuk lagu dari semua player dan pill notifikasi.",
            mediaOn, openMedia,
        )
    }
}

@Composable
private fun PermissionRow(title: String, body: String, done: Boolean, onClick: () -> Unit) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                if (done) "Aktif" else "Belum aktif",
                style = MaterialTheme.typography.labelLarge,
                color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }
        Hint(body)
        if (!done) Button(onClick = onClick) { Text("Buka pengaturan") }
    }
}

@Composable
private fun AppearanceSettings() {
    val aurora by Prefs.aurora.flow.collectAsState()
    val shadow by Prefs.shadow.flow.collectAsState()
    val onLock by Prefs.showOnLock.flow.collectAsState()
    Group("Tampilan") {
        ToggleRow("Aurora", "Cahaya warna album yang mengalir di dalam pil saat lagu diputar.", aurora) { Prefs.aurora.set(it) }
        Divider()
        ToggleRow("Bayangan", "Bayangan lembut di bawah pil supaya terlihat melayang.", shadow) { Prefs.shadow.set(it) }
        Divider()
        ToggleRow("Tampil di layar kunci", "Isi notifikasi tetap disembunyikan saat terkunci.", onLock) { Prefs.showOnLock.set(it) }
    }
}

@Composable
private fun MusicSettings() {
    val show by Prefs.showLyrics.flow.collectAsState()
    val online by Prefs.lyricsOnline.flow.collectAsState()
    Group("Musik") {
        ToggleRow("Tampilkan lirik", "Baris lirik di pil dan tiga baris di panel saat lagu diputar.", show) { Prefs.showLyrics.set(it) }
        Divider()
        ToggleRow(
            "Cari lirik online",
            "Dari LRCLIB; hanya judul, artis, album dan durasi yang dikirim. Mati = hanya file .lrc di Android/data/dev.kreativa.panon/files/lyrics/.",
            checked = online, enabled = show,
        ) { Prefs.lyricsOnline.set(it) }
    }
}

@Composable
private fun TimerSettings() {
    val session by Sessions.current.collectAsState()
    Group("Timer dan fokus") {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Hint("Ketuk Panon saat diam untuk memulai cepat, atau mulai dari sini.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 25).forEach { m ->
                    FilledTonalButton(onClick = { Sessions.startTimer(m) }, modifier = Modifier.weight(1f)) { Text("$m mnt") }
                }
            }
            Button(onClick = { Sessions.startFocus() }, modifier = Modifier.fillMaxWidth()) {
                Text("Mulai sesi fokus · 25 + 5 menit, 4 putaran")
            }
            if (session != null) {
                TextButton(onClick = { Sessions.stop() }) { Text("Hentikan yang sedang berjalan") }
            }
        }
    }
}

/** App favorit untuk panel shortcut (tahan pil). Maksimal 4. */
@Composable
private fun ShortcutSettings() {
    val ctx = LocalContext.current
    val favorites by Shortcuts.favorites.collectAsState()
    var picking by remember { mutableStateOf(false) }

    fun save(pkgs: List<String>) {
        Prefs.favoriteApps.set(pkgs.joinToString(","))
        Shortcuts.reloadFavorites(ctx)
    }

    Group("Shortcut") {
        Hint(
            "Tahan pil Panon untuk membuka senter, screenshot, kunci layar, notifikasi, dan app favorit.",
            Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
        )
        favorites.forEach { app ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                app.icon?.let {
                    Image(it.asImageBitmap(), null, Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)))
                }
                Text(app.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f).padding(start = 12.dp))
                TextButton(onClick = { save(Shortcuts.favoritePackages() - app.pkg) }) { Text("Hapus") }
            }
        }
        TextButton(
            onClick = { picking = true },
            enabled = favorites.size < 4,
            modifier = Modifier.padding(start = 8.dp, bottom = 4.dp),
        ) { Text(if (favorites.size < 4) "Tambah app favorit" else "Sudah 4 app (maksimal)") }
    }

    if (picking) {
        var apps by remember { mutableStateOf<List<Pair<String, String>>?>(null) }
        LaunchedEffect(Unit) { apps = withContext(Dispatchers.IO) { Shortcuts.launchableApps(ctx) } }
        AlertDialog(
            onDismissRequest = { picking = false },
            confirmButton = { TextButton(onClick = { picking = false }) { Text("Tutup") } },
            title = { Text("Pilih app") },
            text = {
                val list = apps
                if (list == null) {
                    Text("Memuat daftar app…")
                } else {
                    LazyColumn(Modifier.heightIn(max = 420.dp)) {
                        items(list.filter { it.first !in Shortcuts.favoritePackages() }, key = { it.first }) { (pkg, label) ->
                            Text(
                                label,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.fillMaxWidth()
                                    .clickable {
                                        save(Shortcuts.favoritePackages() + pkg)
                                        picking = false
                                    }
                                    .padding(vertical = 14.dp),
                            )
                        }
                    }
                }
            },
        )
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
    Group("Ukuran dan posisi") {
        Column(Modifier.padding(16.dp)) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Saat diam", "Saat terbuka").forEachIndexed { i, label ->
                    SegmentedButton(
                        selected = openTab == (i == 1),
                        onClick = { openTab = i == 1 },
                        shape = SegmentedButtonDefaults.itemShape(i, 2),
                    ) { Text(label) }
                }
            }
            Hint(
                if (openTab) "Panel terbuka tampil di atas layar sebagai pratinjau." else "Lihat pil di atas layar saat menggeser.",
                Modifier.padding(top = 8.dp, bottom = 4.dp),
            )
            val (wPref, hPref, xPref, yPref) = if (openTab) Prefs.openLayout else Prefs.idleLayout
            SliderRow("Lebar", wPref, percent = true)
            SliderRow("Tinggi", hPref, percent = true)
            SliderRow("Geser horizontal", xPref, percent = false)
            SliderRow("Geser vertikal", yPref, percent = false)
            TextButton(onClick = { (if (openTab) Prefs.openLayout else Prefs.idleLayout).forEach { it.reset() } }) {
                Text("Kembalikan bawaan")
            }
        }
    }
}

@Composable
private fun SliderRow(label: String, pref: Prefs.Num, percent: Boolean) {
    val value by pref.flow.collectAsState()
    Column(Modifier.padding(top = 8.dp)) {
        Row {
            Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                if (percent) "${(value * 100).roundToInt()}%" else "${value.roundToInt()} dp",
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(value = value, onValueChange = { pref.set(it) }, valueRange = pref.range)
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
    Group("Pemberitahuan") {
        ToggleRow("Notifikasi", "Isi pesan disembunyikan saat layar terkunci.", notice) { Prefs.pillNotice.set(it) }
        Divider()
        ToggleRow("Mulai mengisi daya", null, charging) { Prefs.pillCharging.set(it) }
        Divider()
        ToggleRow("Earbuds dan speaker tersambung", null, device) { Prefs.pillDevice.set(it) }
        Divider()
        ToggleRow("Baterai lemah", "Saat baterai turun ke 20% dan 10%.", battery) { Prefs.pillBattery.set(it) }
        Divider()
        ToggleRow("Mode senyap dan getar", "Saat mode dering berubah.", ringerOn) { Prefs.pillRinger.set(it) }
        Divider()
        ToggleRow(
            "Sembunyikan banner sistem",
            "Supaya notifikasi tidak muncul dua kali. Notifikasi tetap masuk ke panel notifikasi.",
            checked = bannerHidden, enabled = bannerCanChange, onChange = onBanner,
        )
        if (!bannerCanChange) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Hint("Butuh izin sekali lewat ADB dari komputer:")
                Text(SystemBanner.GRANT_COMMAND, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                TextButton(onClick = copyGrant) { Text("Salin perintah") }
            }
        }
    }
}

@Composable
private fun SystemSettings() {
    val restore by Prefs.autoRestore.flow.collectAsState()
    val ctx = LocalContext.current
    Group("Sistem") {
        ToggleRow(
            "Pulihkan otomatis",
            "Nyalakan Panon lagi kalau sistem mematikannya. Matikan ini dulu kalau ingin menonaktifkan Panon lewat Aksesibilitas.",
            restore,
        ) {
            Prefs.autoRestore.set(it)
            if (it) SelfHeal.ensureOverlay(ctx)
        }
    }
}

/** Ringkasan gestur di bagian atas Pengaturan. */
@Composable
private fun HowTo() {
    Group("Cara pakai") {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(
                "Ketuk" to "Buka panel: musik, timer, atau mulai cepat saat diam",
                "Tahan" to "Shortcut: senter, screenshot, kunci layar, app favorit",
                "Geser kiri / kanan" to "Lagu berikutnya / sebelumnya",
            ).forEach { (gesture, action) ->
                Row {
                    Text(
                        gesture, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(0.42f),
                    )
                    Text(action, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(0.58f))
                }
            }
            Hint("Panon bersembunyi saat HP miring (landscape), misalnya saat menonton video atau main game.")
        }
    }
}