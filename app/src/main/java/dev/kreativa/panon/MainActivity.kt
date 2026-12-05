package dev.kreativa.panon

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat

/** Layar pengaturan awal: dua izin yang dibutuhkan Panon. */
class MainActivity : ComponentActivity() {

    private val overlayOn = mutableStateOf(false)
    private val mediaOn = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val ctx = LocalContext.current
            val scheme = if (isSystemInDarkTheme()) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
            MaterialTheme(colorScheme = scheme) {
                Surface(Modifier.fillMaxSize()) {
                    Setup(
                        overlayOn = overlayOn.value,
                        mediaOn = mediaOn.value,
                        openOverlay = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                        openMedia = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val a11y = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        overlayOn.value = a11y.contains("$packageName/")
        mediaOn.value = NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)
    }
}

@Composable
private fun Setup(overlayOn: Boolean, mediaOn: Boolean, openOverlay: () -> Unit, openMedia: () -> Unit) {
    Column(
        Modifier.safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(24.dp))
        Text("Panon", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)
        Text(
            "Panon di sekitar kamera: musik, lirik dan pemberitahuan. Tanpa iklan, tanpa telemetri.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Step(
            title = "1. Tampilkan Panon",
            body = "Aksesibilitas → Panon → aktifkan. Hanya untuk menggambar Panon di atas status bar; isi layar tidak dibaca.",
            done = overlayOn,
            onClick = openOverlay,
        )
        Step(
            title = "2. Baca musik yang diputar",
            body = "Akses notifikasi → Panon → izinkan. Dibutuhkan Android untuk membaca lagu dari semua player.",
            done = mediaOn,
            onClick = openMedia,
        )
        if (overlayOn && mediaOn) {
            Text("Siap. Putar lagu, lalu ketuk Panon di atas layar.", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun Step(title: String, body: String, done: Boolean, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text(if (done) "✓ Aktif" else "Belum", color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
            }
            Text(body, style = MaterialTheme.typography.bodyMedium)
            if (!done) Button(onClick = onClick) { Text("Buka pengaturan") }
        }
    }
}
