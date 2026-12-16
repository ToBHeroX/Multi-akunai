# Multiakun AI — progres (dibangun ulang dari awal, 2026-12-16)

Surya minta progres lama dihapus dan bikin lagi dari awal. Semua APK/source
lama (v1.0–v2.2, WebView & native tipis ~100 KB) dihapus; yang dipertahankan
hanya mockup (spesifikasi tampilan) dan toolchain di tools/.

## Workflow yang jelas
1. Amati: mockup 20 layar + pola repo orang (WhatsApp-clone-compose
   Apache-2.0 untuk UI WA, talkio MIT untuk mesin grup, BYOK untuk akun).
2. Tiru: struktur aplikasi Android standar — Gradle 8.7 + AGP 8.5.2 +
   AndroidX Material/AppCompat/RecyclerView/CardView/ConstraintLayout.
3. Modifikasi: fitur sesuai maunya Surya (multiakun bebas, grup, email/
   tempmail, backup GitHub, logo bubble hijau, watermark @airyaazetlist).
4. Tes sendiri: build, perbaiki error sendiri, verifikasi APK.

## Kode terstruktur
- MainActivity.java (UI), Store.java (data), Net.java (provider/tempmail/
  GitHub), Crypto.java (Keystore AES-GCM), App.java (notifikasi)

## Hasil
- [x] APK sungguhan: MultiakunAI-v1.0.apk — 1.815.103 byte (1,8 MB),
      universal, minSdk 26 (Android 8+), target 34, tanpa native library
      (semua merek/chipset: Mediatek/Snapdragon/Exynos/Unisoc)
- [x] Build: assembleRelease SUKSES (R8 minify + shrink resources)
- [x] Uji: apksigner v1+v2+v3 true, zipalign OK, aapt badging
      versionCode 1 / 1.0 / label "Multiakun AI", API mail.tm hidup
- [x] Bug yang ditemukan & diperbaiki sendiri saat build: dependensi
      AndroidX kurang (appcompat-resources, lifecycle, annotation),
      kelas Kotlin dobel (exclude stdlib-jdk7/8), daemon Gradle putus
      di VM (build in-process via GRADLE_OPTS)
- [ ] Uji pasang di itel RS4 Surya — penentu. Bila ditolak: izinkan
      "instal aplikasi tidak dikenal" untuk WhatsApp/pengelola file,
      Play Protect pilih "Tetap instal", kirim screenshot tulisan errornya.
- [ ] Push source baru ke GitHub ToBHeroX/Multi-akunai (menunggu kartu
      persetujuan Surya)

Batas jujur: akun AI lewat API key resmi (bukan cookie Muse); daftar akun
baru di situs resmi provider + verifikasi email user; inbox Gmail/Yahoo
penuh belum (daftar alamat; tempmail sungguhan); grup bergiliran.
Build ulang: ./build.sh
