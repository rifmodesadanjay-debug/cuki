# NOVA MOUSE 0.7.1: Gaming Keyboard & Mouse Keymapper

Kotlin, Compose, Material 3, MVVM, DataStore. Android 8.0+ (minSdk 26).

## Tahap 4: Mouse Mapping

Mouse sekarang masuk ke Mapping Engine yang sama dengan keyboard. Tombol, gerak, dan wheel
diproses dalam satu engine, sehingga stick WASD, kamera mouse, dan klik bisa dipakai bersamaan
tanpa saling mengganggu (tiap kontrol memakai pointer sentuh sendiri).

### Yang didukung
- **Input**: gerak relatif (saat pointer ditangkap), klik kiri/kanan/tengah, back/forward,
  tekan dan lepas, wheel, posisi pointer (saat tidak ditangkap, dari hover), dan info perangkat
  (nama, vendor:product, sumber mouse/touchpad) dari `InputDevice`.
- **Mapping editor**: tambah, geser, ubah ukuran, hapus, ubah fungsi, dan simpan per profil game.
  Preset: LMB, RMB, MMB, Mouse back, Wheel naik, Wheel turun. Binding bisa juga dengan menekan
  tombol mouse langsung di bar input.
- **Indikator visual**: LMB/RMB/MMB menyala saat ditekan; titik sentuh di preview menyala
  saat mapping aktif.
- **Kamera**: sensitivitas horizontal dan vertikal, akselerasi, smoothing, preset (Presisi,
  Standar, Cepat, Halus), dan nilai kustom. Kamera lepas otomatis setelah mouse diam 100 ms.
- **Mouse Settings** (Settings > Mouse, disimpan permanen): pointer sensitivity (semua gerak),
  default horizontal, vertikal, akselerasi, smoothing (untuk kontrol Kamera baru), kecepatan
  scroll, dan balik arah horizontal/vertikal.

### Arsitektur
- `engine/CameraProcessor`: pemrosesan input kamera (sensitivitas, akselerasi, invert,
  smoothing). Terpisah dari `MappingEngine`, yang hanya meneruskan hasilnya ke sentuhan.
- `engine/MouseInputManager`: membaca status tombol, akumulasi wheel (putaran pecahan tidak hilang),
  dan posisi pointer.
- `engine/MouseKeys`: kode input mouse (`M:<bit>`, `S:<arah>`).
- `input/InputCaptureView`: menerima event dari `MotionEvent` (captured dan non-captured).
- Profil JSON: `smooth` per kontrol (`sm`). Profil dari 0.6.0 tetap terbaca dengan nilai 0.
- Pengaturan mouse disimpan sebagai satu JSON di DataStore (`mouse`).

## Batasan Android (penting)
- Aplikasi biasa hanya menerima input saat jendelanya fokus. Gerak mouse di aplikasi lain
  **tidak** diterima NOVA MOUSE, dan tidak ada cara resmi untuk mengirimkannya ke game lain.
- Pointer capture (`requestPointerCapture`) memberi gerak relatif, tetapi hanya di dalam
  jendela NOVA MOUSE. Tekan Esc untuk melepas.
- **Mouse di dalam game belum berfungsi.** Mapping mouse yang sekarang berjalan di dalam
  NOVA MOUSE (mode uji dan editor). Backend Shizuku (`InjectorService`) masih keyboard saja:
  belum membaca `EV_REL` atau tombol mouse dari `/dev/input`. Itu rencana tahap berikutnya,
  dan bergantung pada izin shell yang sama seperti keyboard.
- Wheel: dibaca dari `ACTION_SCROLL` dan `AXIS_VSCROLL`. Nilai per notch bisa berbeda antar
  perangkat dan produsen, jadi kecepatan scroll bisa disesuaikan di Mouse Settings.
- Beberapa kombinasi tombol sistem (Home, Recents, sebagian Meta/Alt) dikonsumsi Android.
- Tidak semua game menerima input mouse atau kamera lewat sentuhan. Beberapa game juga
  memblokir keymapper (anti-cheat). Risiko sanksi akun tetap ada.

## Status pengujian
Lingkungan pembuatan tidak punya Gradle dan Android SDK, sehingga status dibagi dua:

- **Diuji nyata (JVM, 45 unit test lulus)**: seluruh engine dan data murni, termasuk 15 test
  lama dan 30 test baru: kamera (sensitivitas X/Y, akselerasi, invert, aspect, smoothing yang
  tidak kehilangan gerak, preset), input mouse (klik, wheel dengan akumulasi dan batas, reset),
  integrasi keyboard + kamera + klik dalam satu engine, lepas kamera saat diam, konflik
  binding mouse, dan penyimpanan (pengaturan mouse, smoothing per kontrol, kompatibilitas profil lama).
  Test juga sudah dicek dengan mutasi: membalik invert atau mematikan lepas-saat-diam
  membuat test gagal.
- **Belum diuji**: kompilasi Gradle, dan semua kode Android/Compose (`EditorScreen`,
  `SettingsScreen`, `InputCaptureView`, `InputDevices`, DataStore). Kode ini sudah diperiksa
  sintaksnya, tetapi belum dikompilasi dengan Android SDK. Build dan test lewat GitHub Actions
  (`Build APK`) adalah pemeriksaan berikutnya.
- **Belum diuji di perangkat**: pointer capture, wheel di perangkat nyata, deteksi mouse
  Bluetooth/OTG, dan kompatibilitas antar perangkat.

## Keyboard Mapping (0.6.0, tetap ada)
- Keyboard Tester (dari Home), binding dengan menekan tombol atau memilih dari daftar, beberapa
  tombol per kontrol Tombol, satu tombol per arah Stick, dan preset Space, Enter, Esc, Shift,
  Ctrl, stick panah.
- Sensitivitas (jarak dorong) dan response (waktu stick mencapai tujuan). Autorepeat diabaikan.
- Mapping di game (eksperimental, keyboard saja): pasang Shizuku, jalankan lewat Wireless
  debugging (Android 11+), Home > **Muat profil aktif** > izinkan, buka game, tekan **F12**
  untuk aktif, F12 lagi untuk jeda (wajib sebelum mengetik chat).

## Build dan test
- Jalankan lokal: `gradle testDebugUnitTest assembleDebug`, atau Android Studio (JDK 17/21).
- GitHub Actions **Build APK** (`.github/workflows/build.yml`): JDK 17, Android SDK platform 35,
  Gradle 8.9, cek resolusi dependency, unit test, lalu `assembleDebug`. Hasil disimpan sebagai
  artifact: `nova-mouse-debug-apk`, `test-reports`, dan `dependency-tree`.
- Status build: lihat hasil run terakhir di tab Actions. Build belum dijalankan dari
  lingkungan pembuatan ZIP ini.

## Uji manual (Tahap 4)
1. Pasang mouse (OTG atau Bluetooth). Buka Mapping Editor, buat profil game.
2. Tambah Kamera, pilih preset, lalu aktifkan **Mode uji input**. Ketuk bar, gerakkan mouse.
   Titik kamera harus bergerak; setelah mouse diam, sentuhan harus lepas.
3. Tekan LMB, RMB, MMB, dan gulir wheel. Indikator harus menyala dan mapping harus aktif.
4. Ubah sensitivitas dan akselerasi, lalu uji lagi. Coba Balik arah di Settings.
5. Tutup aplikasi lalu buka lagi: semua nilai harus tetap.
