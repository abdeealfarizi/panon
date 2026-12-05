# Panon

*Panon* (bahasa Sunda): **mata**.

Pil kecil yang hidup di sekitar kamera punch-hole HP Android: musik, lirik sinkron, dan pemberitahuan,
cukup dilihat sekilas. Tanpa root, tanpa iklan, tanpa telemetri.

> Early access. Diuji di Infinix Smart 9 HD (Android 14 Go).

## Fitur
- **Pas di kamera**: posisi dibaca dari cutout layar.
- **Musik** dari semua player (MediaSession): cover, visualizer, panel dengan progress dan kontrol.
- **Lirik sinkron** dari file `.lrc` lokal atau [LRCLIB](https://lrclib.net).
- **Aurora**: cahaya warna album di bawah pil.
- **Pills**: notifikasi masuk (ketuk untuk membuka), mulai mengisi daya, perangkat audio tersambung.

## Izin
| Izin | Untuk |
|---|---|
| Aksesibilitas | Menggambar Panon di atas status bar. Isi layar tidak dibaca. |
| Akses notifikasi | Membaca lagu yang diputar dan notifikasi untuk pill. |
| Internet | Hanya mengambil lirik dari LRCLIB (judul, artis, album, durasi). |

Isi notifikasi hanya ditampilkan di layar, tidak disimpan dan tidak dikirim. Saat layar terkunci, isi pesan disembunyikan.

## Lirik sendiri
Taruh `Artis - Judul.lrc` di `Android/data/dev.kreativa.panon/files/lyrics/`.

## Build
Butuh JDK 17 dan Android SDK 35.

```powershell
.\gradlew.bat assembleRelease
adb install -r app\build\outputs\apk\release\app-release.apk
```

Uji kelancaran animasi selalu dengan build release; Compose versi debug jauh lebih lambat.

## Struktur
| Path | Isi |
|---|---|
| `overlay/` | AccessibilityService, jendela gambar (ukuran tetap) dan jendela sentuh |
| `ui/Panon.kt` | Semua tampilan dan animasinya |
| `media/` | Sesi media dari semua player |
| `lyrics/` | Parser LRC, klien LRCLIB, cache |
| `pills/` | Notifikasi, charging, perangkat audio |
