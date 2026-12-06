# Panon 0.1.0 (Early Access)

*Panon* (bahasa Sunda): **mata**. Pil kecil di sekitar kamera untuk musik, lirik, panggilan, dan pesan.
Tanpa root, tanpa iklan, tanpa telemetri. Diuji di Infinix Smart 9 HD (Android 14 Go).

## Fitur
- **Musik dari semua player**: cover, visualizer, Aurora warna album, panel dengan kontrol; seret seek bar untuk pindah posisi.
  Ketuk pil saat ada lagu selalu membuka kontrol musik.
- **Gaya musik**: seek bar standar, tipis, gelombang, atau keriting (3 ketebalan); latar panel Aurora, warna album, atau sampul kabur.
- **Lirik sinkron** dari LRCLIB atau file `.lrc` sendiri: baris di pil, lirik bergulir di panel, pilihan font dan ukuran,
  romanisasi (tanpa internet), dan terjemahan (opsional).
- **Balas cepat**: tarik notifikasi WhatsApp, Telegram, SMS, dan app lain ke bawah untuk membalas. Pesan baru langsung muncul,
  bisa membalas berkali-kali, tersusun seperti chat.
- **Panggilan**: angkat atau tolak dari island; saat berlangsung, ketuk pil durasi untuk bisukan atau akhiri.
- **Panel shortcut**: senter, screenshot, kunci layar, mode suara (bunyi, getar, senyap), dan sampai 4 app favorit.
- **Gestur bisa diatur**: ketuk, ketuk dua kali, dan tahan; geser kiri/kanan untuk ganti lagu.
- **Layar kunci**: gembok di pil, bergoyang kalau belum terbuka, lalu membuka saat HP terbuka.
- **Timer dan sesi fokus** dengan cincin progres; getar dan bunyi saat habis.
- **Pil sistem**: mulai mengisi daya, earbuds/speaker tersambung, baterai lemah, mode dering.
- **Ukuran dan posisi** pil bisa diatur, terpisah untuk saat diam dan saat terbuka.
- **Hemat baterai**: animasi 30 fps, berhenti total saat layar mati; bersembunyi saat landscape.

## Cara pasang
1. Unduh `Panon-0.1.0.apk` di bawah, lalu cocokkan sidik jarinya (opsional):
   `Get-FileHash .\Panon-0.1.0.apk -Algorithm SHA256` harus sama dengan isi file `.sha256`.
2. Buka APK di HP. Kalau Play Protect bertanya, pilih **Tetap instal**.
3. **Android 13+**: Pengaturan → Aplikasi → Panon → ⋮ → **Izinkan setelan terbatas**.
4. Buka Panon, aktifkan **Aksesibilitas** dan **Akses notifikasi**.

Opsional, dari komputer (untuk menyembunyikan banner notifikasi sistem dan pemulihan otomatis):
`adb shell pm grant dev.kreativa.panon android.permission.WRITE_SECURE_SETTINGS`

## Privasi
Panon tidak mengumpulkan atau mengirim data pribadi. Isi notifikasi dan pesan hanya ditampilkan di layar.
Koneksi internet hanya untuk:
- pencarian lirik ke LRCLIB (judul, artis, album, durasi), bisa dimatikan;
- terjemahan lirik ke Google Translate (teks lirik saja), mati secara bawaan.

Kodenya bisa diaudit di repositori ini.

## Lisensi
Source-available, hanya untuk dibaca dan diaudit. Lihat `LICENSE.md`.
