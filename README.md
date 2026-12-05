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
- **Timer dan sesi fokus**: ketuk Panon saat diam untuk mulai timer 5/10/25 menit atau sesi fokus
  (25 + 5 menit, 4 putaran). Pil menampilkan cincin progres dan sisa waktu; getar dan bunyi saat habis.
- **Tampilan**: Aurora warna album yang mengalir, bayangan lembut di bawah pil (bisa dimatikan).
- **Gestur**: ketuk untuk membuka, tahan untuk shortcut, geser kiri/kanan untuk ganti lagu, seret progress untuk seek.
- **Pill tambahan**: baterai lemah (20% dan 10%), mode senyap/getar.
- **Tahu diri**: bersembunyi saat HP landscape (video, game); opsi tampil di layar kunci.
- **Shortcut**: tahan pil untuk senter, screenshot, kunci layar, notifikasi, dan sampai 4 app favorit.
- **Ukuran dan posisi**: lebar, tinggi, geser horizontal/vertikal, terpisah untuk saat diam dan saat terbuka.
- **Pengaturan**: saklar per pill, tampilkan lirik, lirik online, sembunyikan banner sistem, pulihkan otomatis.

## Izin
| Izin | Untuk |
|---|---|
| Aksesibilitas | Menggambar Panon di atas status bar. Isi layar tidak dibaca. |
| Akses notifikasi | Membaca lagu yang diputar dan notifikasi untuk pill. |
| Internet | Hanya mengambil lirik dari LRCLIB (judul, artis, album, durasi). Bisa dimatikan di Pengaturan. |
| `WRITE_SECURE_SETTINGS` (opsional, lewat ADB) | Menyembunyikan banner notifikasi sistem, dan menyalakan Panon lagi kalau ROM mematikannya. |

Izin opsional diberikan sekali dari komputer:

```powershell
adb shell pm grant dev.kreativa.panon android.permission.WRITE_SECURE_SETTINGS
```

Isi notifikasi hanya ditampilkan di layar, tidak disimpan dan tidak dikirim. Saat layar terkunci, isi pesan disembunyikan.

## Pasang dari APK
Android 13+ membatasi izin aksesibilitas untuk app yang dipasang dari file. Setelah memasang:
1. Pengaturan → Aplikasi → Panon → ⋮ → **Izinkan setelan terbatas**
2. Aksesibilitas → Panon → aktifkan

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
