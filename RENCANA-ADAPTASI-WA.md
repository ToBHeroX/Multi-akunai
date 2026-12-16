# Rencana Adaptasi Multiakun AI dari WhatsApp Clone Open Source

## Repo pilihan utama (referensi workflow, bukan fork mentah)
- **GetStream/whatsApp-clone-compose** — https://github.com/GetStream/WhatsApp-clone-compose
  - Kotlin + Jetpack Compose, Apache-2.0, minSdk 21, multi-modul: `app`, `core/{data,database,designsystem,model,navigation,network,uistate}`, `features/{chats,calls,camera,status,video}`, `build-logic` convention plugins, Gradle wrapper.
  - Workflow: UI Compose mengamati UiState dari ViewModel; ViewModel ambil data dari Repository (Flow); Repository gabung Room + network. Navigasi terpusat `core/navigation`. Tema/ikon di `core/designsystem`.
  - Kelemahan untuk kita: chat-nya bergantung Stream Chat/Video SDK + API key Stream. Kita **tidak** pakai Stream; ganti lapisan data dengan Room lokal + klien API AI sendiri. Ambil pola arsitektur + tampilan WA-nya saja, tulis kode sendiri agar lisensi repo Surya tetap MIT bersih (Apache-2.0 sebenarnya boleh dipakai dengan atribusi, tapi menulis ulang lebih rapi).

## Repo pembanding (tidak dipilih)
- **adithyanlabs/WhatsGo** — Kotlin Compose + Room, tapi klien WhatsApp tidak resmi (protokol WA Web), GPL-3.0, risiko akun dibatasi/dibanned. Tolak.
- **North-Abyss/abyss_chat** — Flutter P2P WebRTC gaya WA, CI GitHub Actions build APK universal. Menarik untuk workflow CI, tapi P2P tidak relevan; lisensi perlu dicek sebelum pakai kode.
- **UplinkMessenger/Uplink** — Flutter MIT, messenger multi-network, tapi alpha dan sangat kompleks (bridge WhatsApp/Telegram/dll).
- **newo-ether/Agora** — Android BYOK multi-provider LLM, Kotlin Compose + Room + OkHttp/SSE, tapi GPL-3.0; hanya referensi pola provider, jangan salin kode ke repo MIT.
- **salmanashraf/android-ai-chat-sdk** — MIT, Compose chat UI + Room + OpenAI/Gemini/Claude/Grok. Kandidat dependensi/referensi provider; cek kualitas & keamanan penyimpanan key sebelum dipakai.

## Adaptasi ke Multiakun AI (repo ToBHeroX/Multi-akunai, MIT)
Struktur modul mengikuti pola GetStream, disederhanakan:
- `app` — splash logo pilihan 1, navigasi utama, tema WA, watermark dibuat oleh @airyaazetlist.
- `core/designsystem` — warna WA, ikon outline minimalis, bubble chat, panel lampiran.
- `core/database` — Room: akun AI, provider bebas, grup, anggota grup, pesan, email terdaftar, tempmail.
- `core/data` — repository: ChatRepository, AccountRepository, GroupRepository, EmailRepository, BackupRepository.
- `core/network` — OkHttp: klien OpenAI-compatible (provider bebas), Gemini, Claude; mail.tm untuk tempmail; GitHub API untuk backup.
- `core/security` — EncryptedSharedPreferences/Android Keystore untuk API key & token GitHub; tidak pernah ikut backup.
- `features/chats` — daftar chat + pencarian + tombol + (Pilih akun gaya WA).
- `features/chat` — ruang chat 1 akun, kirim file/gambar, notifikasi.
- `features/group` — grup semua AI: pesan user + riwayat grup dikirim bergiliran ke tiap AI, balasan tampil satu utas nama+provider, kepribadian masing-masing.
- `features/accounts` — tambah akun (preset Muse/Gemini/ChatGPT/DeepSeek/Google/Yahoo + provider bebas nama/API/model/ikon), login/daftar lewat halaman resmi provider, verifikasi oleh user.
- `features/email` — tab EMAIL, email terdaftar, tempmail terima kode.
- `features/settings` — pengaturan gaya WA, ikon Meta, watermark di bawah, backup GitHub.

## Workflow build (GitHub Actions)
- Push ke repo → Actions: JDK 17, Gradle `assembleRelease`, minSdk 26 (Android 8+), universal APK (tanpa native lib / semua ABI), signing keystore dari GitHub Secrets, artifact APK + release.
- Uji sebelum serah: apksigner verify, aapt badging, installability; progres dicatat agar limit tidak mengulang.

## Batas jujur
- Akun AI lewat API key resmi provider, bukan login cookie Muse; tanpa impor cookie/auto-approve.
- Inbox Gmail/Yahoo penuh butuh OAuth resmi; tempmail bisa terima sungguhan.
- Grup membalas bergiliran, bukan serentak; kuota tergantung tiap provider.
