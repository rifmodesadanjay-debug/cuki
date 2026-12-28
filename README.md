# NOVA MOUSE 0.3.0: Gaming Keyboard & Mouse Keymapper

Kotlin, Compose, Material 3, MVVM, DataStore. Android 8.0+.

## Struktur (app/src/main/java/app/novamouse)
- `engine`: mapping engine murni Kotlin (input menjadi perintah sentuh) dan kontrak `InputBackend`.
- `input`: penerima keyboard dan mouse fisik.
- `data`, `domain`: profil (JSON di DataStore) dan pengaturan.
- `presentation`, `navigation`, `components`: UI.

## Berfungsi menurut kode (BELUM dikompilasi/diuji)
- Profil: buat, pilih, ubah nama, hapus; profil per game.
- Editor: tambah, geser, ubah ukuran, hapus, binding, simpan.
- Uji mapping di dalam aplikasi: tombol, WASD ke joystick, kamera (sensitivitas dan akselerasi).

## Belum ada
- **Injeksi sentuhan ke game lain.** Belum ada satu pun backend sistem.
- Overlay di atas game, ganti profil otomatis, pelepasan kamera saat mouse diam, scroll wheel.

## Batasan Android dan rencana backend
- Aplikasi biasa hanya menerima input saat fokus, dan tidak boleh menyuntikkan event ke aplikasi lain.
- AccessibilityService (`dispatchGesture`) tidak dipakai: gestur baru dapat membatalkan sentuhan yang
  berlangsung, sehingga kurang cocok untuk stick, kamera, dan tombol serentak.
- Rencana: proses berhak shell lewat **Shizuku** atau ADB/Wireless debugging (Android 11+ tanpa PC)
  yang membaca input dan menyuntikkan multi-touch, sebagai implementasi `InputBackend`.
  Pengguna harus mengaktifkannya sendiri dan biasanya mengulang setelah reboot.
- Game atau anti-cheat dapat melarang keymapper; ada risiko akun dikenai sanksi.

## Build
Android Studio (JDK 17/21), atau GitHub Actions **Build APK** (menjalankan unit test lalu build).

## Uji manual
Pasang keyboard/mouse (OTG atau Bluetooth) > buat profil > tambah Stick, Kamera, Tombol > Simpan >
aktifkan Mode uji input > ketuk bar > tekan WASD, klik, gerakkan mouse.
Jika sebelumnya memakai 0.2.0, nonaktifkan izin Aksesibilitas NOVA MOUSE (layanan sudah dihapus).
