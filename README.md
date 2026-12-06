<p align="center">
  <img src="docs/logo.png" width="120" alt="Logo Panon: pil hitam dengan lensa kamera di tengah">
</p>

<h1 align="center">Panon</h1>

<p align="center">
  <i>Panon</i> (bahasa Sunda): <b>mata</b>.<br>
  Pil kecil yang hidup di sekitar kamera punch-hole HP Android: musik, lirik, panggilan, dan pesan,
  cukup dilihat sekilas.<br>
  Tanpa root, tanpa iklan, tanpa telemetri.
</p>

> Early access. Diuji di Infinix Smart 9 HD (Android 14 Go).

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/pills.png" width="260"><br><sub>Pil ringkas: musik, lirik, panggilan, timer, mengisi daya</sub></td>
    <td align="center"><img src="docs/screenshots/lyrics.png" width="260"><br><sub>Lirik sinkron ala Apple Music</sub></td>
    <td align="center"><img src="docs/screenshots/music-panel.png" width="260"><br><sub>Panel musik, seek bar gelombang</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/notice.png" width="260"><br><sub>Notifikasi masuk</sub></td>
    <td align="center"><img src="docs/screenshots/reply.png" width="260"><br><sub>Tarik ke bawah, langsung balas</sub></td>
    <td align="center"><img src="docs/screenshots/shortcuts.png" width="260"><br><sub>Panel shortcut</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/call.png" width="260"><br><sub>Panggilan masuk</sub></td>
    <td align="center"><img src="docs/screenshots/call-ongoing.png" width="260"><br><sub>Panggilan berlangsung: bisukan, akhiri</sub></td>
    <td align="center"><img src="docs/screenshots/settings.png" width="200"><br><sub>Pengaturan</sub></td>
  </tr>
</table>

<sub>Semua screenshot memakai data dummy dari layar demo build debug (`app/src/debug`): lagu, lirik, chat, dan nama penelepon fiktif.</sub>

## Fitur
- **Pas di kamera**: posisi dibaca dari cutout layar; bentuk dan gerak mengikuti Dynamic Island.
- **Musik** dari semua player (MediaSession): cover, visualizer, Aurora warna album, panel dengan kontrol.
  Ketuk pil saat ada lagu selalu membuka kontrol musik (kecuali video pendek seperti TikTok).
- **Seek bar** 4 gaya (standar, tipis, gelombang, keriting) dan 3 ketebalan; **latar panel** Aurora, warna album, atau sampul kabur.
- **Lirik sinkron** dari file `.lrc` lokal atau [LRCLIB](https://lrclib.net): baris di pil, lirik bergulir ala Apple Music di panel,
  pilihan font dan ukuran, **romanisasi** (luring) dan **terjemahan** (opsional).
- **Pesan**: notifikasi masuk sebagai pil; tarik ke bawah untuk membalas WhatsApp, Telegram, SMS, dan app lain.
  Pesan baru langsung muncul, bisa membalas berkali-kali, tersusun seperti chat.
- **Panggilan**: angkat atau tolak dari island; saat berlangsung, pil durasi bisa dibuka untuk bisukan atau akhiri.
  Telepon biasa, WhatsApp, dan Telegram, tanpa izin telepon tambahan.
- **Timer dan sesi fokus** (25 + 5 menit, 4 putaran) dengan cincin progres; getar dan bunyi saat habis.
- **Shortcut**: senter, screenshot, kunci layar, mode suara (bunyi, getar, senyap), dan sampai 4 app favorit.
- **Gestur bisa diatur**: ketuk, ketuk dua kali, tahan; geser kiri/kanan ganti lagu, geser ke atas untuk menutup.
- **Layar kunci**: gembok di pil, bergoyang kalau belum terbuka, lalu membuka saat HP terbuka.
- **Pil sistem**: mulai mengisi daya, earbuds tersambung, baterai lemah, mode dering.
- **Tahu diri**: bersembunyi saat landscape (video, game); hemat baterai, animasi berhenti saat layar mati.
- **Ukuran dan posisi** pil bisa diatur, terpisah untuk saat diam dan saat terbuka.

## Izin
| Izin | Untuk |
|---|---|
| Aksesibilitas | Menggambar Panon di atas status bar. Isi layar tidak dibaca. |
| Akses notifikasi | Membaca lagu yang diputar, notifikasi, aksi balas, dan aksi panggilan. |
| Internet | Lirik dari LRCLIB (judul, artis, album, durasi) dan, kalau dinyalakan, terjemahan lirik (teks lirik ke Google Translate). Keduanya bisa dimatikan. |
| Ubah pengaturan audio | Bisukan mikrofon saat panggilan dari island. |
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

## Screenshot README
Build debug punya layar demo dengan data dummy dan wallpaper buatan (status bar disembunyikan):

```powershell
.\gradlew.bat assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n dev.kreativa.panon/.DemoActivity --es scene lyrics
```

Adegan: `idle`, `music`, `lyrics`, `notice`, `call`, `ongoing`, `timer`, `charging`, `shortcuts`, lalu `clear` untuk selesai.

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
| `pills/` | Notifikasi, panggilan, charging, perangkat audio |
| `reply/` | Balas cepat: aksi balas notifikasi dan layar balas |
| `shortcuts/` | Panel shortcut dan gestur pil |
| `ui/SettingsKit.kt` | Komponen layar Pengaturan (satu gaya dengan island) |
| `app/src/debug/` | Layar demo berisi data dummy, hanya untuk screenshot |
| `tools/logo/` | Render logo ke PNG untuk README |

## Rilis (khusus pemilik)
Kunci rilis dibuat sekali dan **disimpan baik-baik**, karena tanpa kunci yang sama update tidak bisa dipasang di atas versi lama:

```powershell
keytool -genkeypair -v -keystore panon-release.jks -alias panon -keyalg RSA -keysize 4096 -validity 10000
```

Salin `keystore.properties.example` menjadi `keystore.properties`, isi kata sandinya, lalu:

```powershell
powershell -File tools\release.ps1
```

Hasilnya `dist\Panon-<versi>.apk` beserta sidik jari SHA-256-nya.

## Lisensi
**Source-available, bukan open source.** Kode ini dipublikasikan supaya siapa saja bisa membaca dan mengaudit bahwa
Panon tidak mengambil data. Boleh di-build untuk dipakai sendiri di HP sendiri. **Tidak boleh** disalin ke proyek lain,
disebarkan ulang, atau dikomersialkan tanpa izin tertulis. Lihat [LICENSE.md](LICENSE.md).

Copyright (c) 2026 Abdee Alfarizi.
