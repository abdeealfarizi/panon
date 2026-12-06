# Panon 0.1.0 (Early Access)

*Panon* (bahasa Sunda): **mata**. Pil kecil di sekitar kamera untuk musik, lirik, timer, dan pemberitahuan.
Tanpa root, tanpa iklan, tanpa telemetri. Diuji di Infinix Smart 9 HD (Android 14 Go).

## Fitur
- **Musik dari semua player**: cover, visualizer, panel dengan kontrol, seret progress untuk seek, ketuk cover untuk membuka player
- **Lirik sinkron** dari LRCLIB atau file `.lrc` sendiri (bisa dimatikan)
- **Aurora** warna album yang mengalir dan **bayangan** lembut di bawah pil
- **Timer dan sesi fokus**: ketuk pil saat diam, getar dan bunyi saat habis
- **Shortcut**: tahan pil untuk senter, screenshot, kunci layar, notifikasi, dan 4 app favorit
- **Pills**: notifikasi (isi disembunyikan saat terkunci), mengisi daya, earbuds/speaker, baterai lemah, senyap/getar
- **Gestur**: geser pil kiri/kanan untuk ganti lagu
- **Ukuran dan posisi** pil bisa diatur, terpisah untuk saat diam dan saat terbuka
- **Hemat baterai**: animasi 30 fps, berhenti total saat layar mati; bersembunyi saat landscape

## Cara pasang
1. Unduh `Panon-0.1.0.apk` di bawah, lalu cocokkan sidik jarinya (opsional):
   `Get-FileHash .\Panon-0.1.0.apk -Algorithm SHA256` harus sama dengan isi file `.sha256`.
2. Buka APK di HP. Kalau Play Protect bertanya, pilih **Tetap instal**.
3. **Android 13+**: Pengaturan → Aplikasi → Panon → ⋮ → **Izinkan setelan terbatas**.
4. Buka Panon, aktifkan **Aksesibilitas** dan **Akses notifikasi**.

Opsional, dari komputer (untuk menyembunyikan banner notifikasi sistem dan pemulihan otomatis):
`adb shell pm grant dev.kreativa.panon android.permission.WRITE_SECURE_SETTINGS`

## Privasi
Panon tidak mengumpulkan atau mengirim data apa pun. Satu-satunya koneksi internet adalah pencarian lirik ke
LRCLIB (judul, artis, album, durasi), dan itu bisa dimatikan. Kodenya bisa diaudit di repositori ini.

## Lisensi
Source-available, hanya untuk dibaca dan diaudit. Lihat `LICENSE.md`.
