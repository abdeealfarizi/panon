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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import dev.kreativa.panon.settings.Prefs
import dev.kreativa.panon.settings.Preset
import dev.kreativa.panon.settings.SelfHeal
import dev.kreativa.panon.settings.SystemBanner

/** Layar app: izin yang dibutuhkan, lalu pengaturan. */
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
                        Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Spacer(Modifier.height(16.dp))
                        Text("Panon", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Musik, lirik dan pemberitahuan di sekitar kamera. Tanpa iklan, tanpa telemetri.",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Permissions(
                            overlayOn = overlayOn.value,
                            mediaOn = mediaOn.value,
                            openOverlay = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                            openMedia = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                        )
                        Appearance()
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
                        LyricsSettings()
                        if (bannerCanChange.value) RestoreSettings()
                        Spacer(Modifier.height(24.dp))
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

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            content()
        }
    }
}

@Composable
private fun Toggle(title: String, body: String?, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (body != null) Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

@Composable
private fun Permissions(overlayOn: Boolean, mediaOn: Boolean, openOverlay: () -> Unit, openMedia: () -> Unit) {
    if (overlayOn && mediaOn) return
    Section("Izin") {
        PermissionRow(
            "1. Tampilkan Panon",
            "Aksesibilitas → Panon → aktifkan. Hanya untuk menggambar di atas status bar; isi layar tidak dibaca.",
            overlayOn, openOverlay,
        )
        PermissionRow(
            "2. Baca musik dan notifikasi",
            "Akses notifikasi → Panon → izinkan. Untuk lagu dari semua player dan pill notifikasi.",
            mediaOn, openMedia,
        )
    }
}

@Composable
private fun PermissionRow(title: String, body: String, done: Boolean, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                if (done) "✓ Aktif" else "Belum",
                color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }
        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (!done) Button(onClick = onClick) { Text("Buka pengaturan") }
    }
}

@Composable
private fun Appearance() {
    val preset by Prefs.preset.collectAsState()
    val aurora by Prefs.aurora.flow.collectAsState()
    Section("Tampilan") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Preset.entries.forEach { p ->
                FilterChip(selected = preset == p, onClick = { Prefs.setPreset(p) }, label = { Text(p.label) })
            }
        }
        Text(
            when (preset) {
                Preset.Default -> "Hitam dengan warna album."
                Preset.Stealth -> "Hitam polos dan putih. Paling hemat baterai."
                Preset.Neon -> "Hitam dengan tepi yang menyala warna album."
            },
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Toggle(
            "Aurora", "Cahaya lembut warna album saat lagu diputar.",
            checked = aurora && preset != Preset.Stealth, enabled = preset != Preset.Stealth,
        ) { Prefs.aurora.set(it) }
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
    Section("Pills") {
        Toggle("Notifikasi", "Isi pesan disembunyikan saat layar terkunci.", notice) { Prefs.pillNotice.set(it) }
        Toggle("Mulai mengisi daya", null, charging) { Prefs.pillCharging.set(it) }
        Toggle("Earbuds dan speaker tersambung", null, device) { Prefs.pillDevice.set(it) }
        Toggle(
            "Sembunyikan banner notifikasi sistem",
            "Supaya notifikasi tidak muncul dua kali. Notifikasi tetap masuk ke panel notifikasi.",
            checked = bannerHidden, enabled = bannerCanChange, onChange = onBanner,
        )
        if (!bannerCanChange) {
            Text(
                "Butuh izin sekali lewat ADB dari komputer:",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(SystemBanner.GRANT_COMMAND, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            OutlinedButton(onClick = copyGrant) { Text("Salin perintah") }
        }
    }
}

@Composable
private fun RestoreSettings() {
    val restore by Prefs.autoRestore.flow.collectAsState()
    val ctx = LocalContext.current
    Section("Sistem") {
        Toggle(
            "Pulihkan otomatis",
            "Nyalakan Panon lagi kalau sistem mematikannya (force stop, bersihkan RAM). Matikan ini kalau ingin menonaktifkan Panon lewat Aksesibilitas.",
            restore,
        ) {
            Prefs.autoRestore.set(it)
            if (it) SelfHeal.ensureOverlay(ctx)
        }
    }
}

@Composable
private fun LyricsSettings() {
    val online by Prefs.lyricsOnline.flow.collectAsState()
    Section("Lirik") {
        Toggle(
            "Cari lirik online (LRCLIB)",
            "Hanya judul, artis, album dan durasi yang dikirim. Mati = hanya file .lrc di Android/data/dev.kreativa.panon/files/lyrics/.",
            online,
        ) { Prefs.lyricsOnline.set(it) }
    }
}
