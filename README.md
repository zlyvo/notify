# Notify

Aplikasi Android native (Kotlin + Jetpack Compose) untuk menerima **webhook** dan menampilkannya sebagai notifikasi. Di dalamnya ada HTTP server lokal, pengaturan endpoint, token, template notifikasi, preset tema, riwayat, dan build APK otomatis lewat GitHub Actions.

## Fitur

- **Webhook receiver lokal** — HTTP server (foreground service) di port yang bisa diatur (default `8080`, path `/webhook`), bound ke `0.0.0.0` sehingga bisa diakses dari perangkat lain di jaringan yang sama.
- **Custom URL** — path bebas (mis. `/api/v1/hooks/abc`), port bebas, dan field **Custom URL publik** untuk URL tunnel/reverse proxy (mis. `https://notify.domain.com/webhook`) yang dipakai saat share endpoint dan contoh curl.
- **CORS siap pakai** — `OPTIONS` preflight dan header `Access-Control-Allow-Origin: *`, jadi bisa dipanggil langsung dari `fetch()` di web.
- **Endpoint**:
  - `POST /webhook` (atau `/`) — menerima JSON, form-urlencoded, atau teks biasa.
  - `GET /health` — health check.
- **Token opsional** — validasi lewat header `X-Webhook-Token`, `Authorization: Bearer <token>`, atau query `?token=`.
- **Notifikasi custom**:
  - Preset: Default, Chat, Urgent, Silent, Minimal.
  - Template `title` dan `body` dengan placeholder: `{{title}}`, `{{message}}`, `{{body}}`, `{{json}}`, `{{raw}}`, `{{source}}`, `{{time}}`, dan field JSON apa pun misalnya `{{order.id}}`.
  - Importance, sound, vibration, warna notifikasi/LED, pilihan ikon.
  - Opsi menampilkan raw JSON di notifikasi yang diperluas.
- **Riwayat** — 200 notifikasi terakhir tersimpan, bisa lihat payload, copy, hapus.
- **Tema aplikasi** — desain monochrome gelap/terang mengikuti [codespace.cv](https://codespace.cv) (dotted grid background, card bergaris tipis, font **Space Grotesk** untuk body dan **Stack Sans Notch** untuk judul/label), plus pilihan warna aksen.
- **Berjalan di background** — foreground service + wake lock + Wi-Fi lock, opsional auto-start saat boot dan panduan menonaktifkan battery optimization.
- **Inbox / polling (opsional)** — polling event dari server webhook publik (mis. secure-signed `https://codespace.cv/api/inbox`) sehingga tidak perlu tunnel. Event diambil berkala, ditampilkan sebagai notifikasi, lalu di-ack otomatis.
- **Dua bahasa** — English (default) dan Bahasa Indonesia, bisa diganti di Settings → Appearance → Language.
- **Test notification** langsung dari aplikasi.

## Cara kerja (penting)

Aplikasi ini **adalah server webhook** yang berjalan di HP. Jadi web pengirim harus bisa menjangkau HP:

1. **Jaringan yang sama (LAN/Wi-Fi)** — kirim request ke `http://<ip-hp>:8080/webhook` (URL ditampilkan di halaman Home).
2. **Dari internet** — karena HP tidak punya IP publik, gunakan tunnel yang meneruskan ke port HP, misalnya Cloudflare Tunnel (`cloudflared tunnel --url http://localhost:8080`) atau ngrok. Arahkan URL webhook publik ke tunnel tersebut.

Contoh request dari web / curl:

```bash
curl -X POST "http://192.168.1.10:8080/webhook" \
  -H "Content-Type: application/json" \
  -d '{"title":"Order baru","message":"Pesanan #123","amount":50000}'
```

Jika token diisi, tambahkan header `X-Webhook-Token: <token>`.

Dari browser:

```js
fetch("http://192.168.1.10:8080/webhook", {
  method: "POST",
  headers: { "Content-Type": "application/json" },
  body: JSON.stringify({ title: "Hello", message: "From the web" })
});
```

Field `title`/`message` (juga `subject`, `name`, `body`, `text`, dll.) dipakai otomatis. Field lain bisa diakses lewat template, mis. title template `Order {{order.id}}`.

## Mode inbox / polling (tanpa tunnel)

Jika memakai router webhook publik seperti `secure-signed` (`POST https://codespace.cv/api/webhook`), event disimpan di D1 dan aplikasi mengambilnya sendiri:

1. Di **Settings → Inbox (polling)**, aktifkan **Aktifkan polling inbox**.
2. Isi **Inbox URL / base URL** dengan `https://codespace.cv` (otomatis memakai `/api/inbox` dan `/api/inbox/ack`).
3. Isi **Inbox token** dengan nilai `WEBHOOK_INBOX_TOKEN` di `wrangler.toml` server.
4. Atur **Route** (default `default`) dan interval polling (default 5 detik).
5. Pastikan tombol server di Home berstatus **Running**.

Alur: web → `POST https://codespace.cv/api/webhook` → tersimpan di D1 → app polling `GET /api/inbox` → notifikasi tampil → `POST /api/inbox/ack`. URL webhook publik yang dipakai pengirim ditampilkan di Home.

## Build APK di GitHub Actions (tanpa Android Studio)

Workflow ada di `.github/workflows/build.yml`.

1. Push project ke repo GitHub (branch `main`).
2. Buka tab **Actions** → workflow **Build APK** → tunggu selesai.
3. Download APK dari bagian **Artifacts** → `notify-debug-apk` (`app-debug.apk`), lalu install di HP (izinkan "Install unknown apps").

### Release otomatis (opsional)

Buat tag yang diawali `v`, misalnya:

```bash
git tag v1.0.0
git push origin v1.0.0
```

Workflow akan membuat **GitHub Release** berisi APK. Tanpa signing key, APK release memakai build debug. Untuk APK release bertanda tangan sendiri, tambahkan secrets berikut di **Settings → Secrets and variables → Actions**:

| Secret | Isi |
| --- | --- |
| `KEYSTORE_BASE64` | hasil `base64 -w0 release.keystore` |
| `KEYSTORE_PASSWORD` | password keystore |
| `KEY_ALIAS` | alias key |
| `KEY_PASSWORD` | password key |

Buat keystore dengan `keytool` (ada di JDK):

```bash
keytool -genkey -v -keystore release.keystore -alias notify \
  -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 release.keystore > keystore.b64
```

## Usage di aplikasi

1. Buka aplikasi → izinkan notifikasi.
2. Halaman **Home** → aktifkan switch **Server**.
3. Salin endpoint (`http://<ip>:8080/webhook`) atau bagikan.
4. Uji dengan tombol **Send test notification** atau kirim curl/`fetch` dari perangkat lain.
5. Atur tampilan notifikasi di tab **Settings** → bagian **Notification** (preset, template, warna, ikon, importance).
6. Untuk URL custom: ubah **Custom path** dan/atau isi **Custom URL publik** di bagian **Server** pada tab Settings.
6. Matikan battery optimization agar service tidak dimatikan sistem. Opsional aktifkan **Start otomatis saat boot**.

APK debug yang sudah ter-build juga tersedia di `notify-debug.apk` (tidak di-commit ke git).

## Struktur project

```
app/src/main/java/com/zlyvo/notify/
├── data/         AppSettings, SettingsRepository, HistoryStore
├── notify/       NotificationHelper, CopyReceiver
├── server/       WebhookServer, WebhookService, BootReceiver, ServerState
├── ui/           MainActivity, HomeScreen, HistoryScreen, SettingsScreen, Theme, Ui
└── util/         Template, Network
```

Spesifikasi: Kotlin 2.0.21, AGP 8.7.3, Gradle 8.9, compileSdk 35, targetSdk 34, minSdk 26 (Android 8.0+).

## Build lokal (opsional)

Butuh JDK 17 dan Android SDK (platform 35, build-tools 35.0.0):

```bash
./gradlew assembleDebug
# hasil: app/build/outputs/apk/debug/app-debug.apk
```
