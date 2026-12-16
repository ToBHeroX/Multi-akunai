# Multiakun AI

Aplikasi Android gaya WhatsApp untuk banyak akun AI dalam satu tempat:
tiap chat satu akun AI (bebas tambah berapa saja), grup chat semua AI gabung
dan saling lihat, email + tempmail, backup GitHub.

## Fitur
- Sambutan pertama pakai (daftar chat kosong, tidak terisi akun contoh)
- Daftar chat gaya WA + pencarian, tab CHAT / GRUP / EMAIL
- Tombol + gaya WA: Grup baru, Akun AI baru, Provider bebas, Email baru, Tempmail
- Preset provider: Muse, Gemini, ChatGPT, DeepSeek, Google, Yahoo/lainnya,
  plus provider bebas OpenAI-compatible (nama, alamat API, model, kepribadian)
- Grup: semua akun AI membalas bergiliran dalam satu utas, saling lihat
  riwayat, kepribadian masing-masing; `@nama` memanggil satu AI saja
- Email terdaftar (Gmail/Yahoo/lainnya) + tempmail sungguhan (mail.tm)
  untuk menerima kode verifikasi di dalam aplikasi
- Backup/pulih GitHub ke repo privat (riwayat, grup, daftar email/akun —
  tanpa kata sandi/kunci); ganti HP tinggal login GitHub lalu login ulang akun
- Kirim file gaya WA (galeri/dokumen teks dibaca AI), notifikasi Android,
  pengaturan + ikon keluarga Meta, logo bubble hijau, ikon outline minimalis
- Kunci akses terenkripsi Android Keystore (AES-256/GCM)

## Cara kerja akun (jujur)
Akun AI dihubungkan dengan **kunci akses resmi provider** (API key), bukan
login cookie. Daftar akun baru tetap di situs resmi provider dengan verifikasi
email oleh pengguna sendiri, lalu hubungkan di aplikasi. Inbox Gmail/Yahoo
penuh belum dibaca aplikasi (baru daftar alamat; tempmail yang bisa terima
sungguhan). Grup membalas bergiliran, bukan serentak; kuota tergantung provider.

## Struktur kode (terstruktur per modul)
- `app/src/main/java/com/airyaazetlist/multiakunai/MainActivity.java` — UI gaya WA
- `.../Store.java` — penyimpanan lokal (akun, grup, riwayat, email, backup)
- `.../Net.java` — jaringan provider AI (Claude/Gemini/OpenAI-compatible),
  tempmail mail.tm, backup GitHub
- `.../Crypto.java` — enkripsi kunci via Android Keystore
- `.../App.java` — channel notifikasi

Pola ditiru (amati–tiru–modifikasi) dari WhatsApp-clone-compose
(GetStream, Apache-2.0), talkio (MIT), dan aplikasi chat AI BYOK open source;
kode ditulis sendiri untuk repo ini.

## Build
- Android 8+ (minSdk 26), target 34, satu APK universal semua merek/chipset
- Gradle 8.7 + Android Gradle Plugin 8.5.2 + AndroidX Material/AppCompat/RecyclerView
- Lokal: `./build.sh` · CI: `.github/workflows/build.yml`

Lisensi MIT.

---
dibuat oleh @airyaazetlist
