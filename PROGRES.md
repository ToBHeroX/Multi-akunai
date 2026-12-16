# Multiakun AI — progres
- [x] Mockup final (logo 1, outline minimalis, watermark @airyaazetlist)
- [x] Toolchain lokal: JDK17 + Android platform 34 + build-tools 34 (tools/)
- [x] Aplikasi v1.0: splash+watermark, daftar chat gaya WA, grup (semua akun balas berurutan, saling lihat riwayat), tambah akun (Claude/Gemini/ChatGPT/DeepSeek/Google/Yahoo), provider bebas OpenAI-compatible, email terdaftar + tempmail mail.tm, backup/pulih GitHub (tanpa kunci), pengaturan + ikon Meta, notifikasi Android, kirim file/gambar
- [x] APK universal MultiakunAI-v1.0.apk (21 KB, minSdk 26/Android 8, target 34, tanpa native lib = semua arsitektur/merek)
- [x] Uji: apksigner verify v2/v3 OK, aapt badging OK, node --check JS OK, API mail.tm hidup
- [ ] Uji di HP Surya (itel RS4) — install & chat pertama
Build ulang: ./build.sh (keystore.jks lokal, jangan dibagikan)
Catatan jujur: akun AI terhubung lewat API key resmi provider (bukan login cookie Muse); daftar akun baru tetap di situs resmi provider + verifikasi email user. Email terdaftar hanya daftar alamat (belum baca inbox Gmail/Yahoo). Grup membalas berurutan, bukan serentak.
- [x] v1.0.1 (versionCode 2): Surya bilang v1.0 gabisa dipasang. Perbaikan: tambah versionCode/versionName (sebelumnya kosong), ikon PNG semua density + adaptive icon (sebelumnya vector saja), zipalign -p, debuggable/extractNativeLibs eksplisit. Uji: apksigner v2+v3 OK, zipalign OK, aapt badging versionCode=2, unzip -t OK. APK 87.679 byte, sha256 1c2907f272550d09009e9c9f31fe6ae7ed8f0011715af4a37b696d77e2b346f1
