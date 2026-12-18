# Panduan polling Notify

Polling cocok jika server Anda sudah menyimpan pesan untuk diambil perangkat. Ponsel cukup terhubung ke internet dan bisa berada di jaringan berbeda. Setiap selesai memeriksa server, Notify menunggu sesuai interval sebelum memeriksa lagi.

**Hanya punya Worker FCM Notify?** Pilih **Beranda → FCM** untuk menerima push. Worker tersebut tidak menyediakan API inbox. Polling memerlukan server lain yang mendukung pengambilan dan konfirmasi pesan.

## Mulai dari ponsel

1. Izinkan notifikasi. Di **Beranda → Jaringan**, pasang token server lokal karena polling juga menyalakan server HTTP di ponsel.
2. Buka **Beranda → Polling**. Ketuk **Panduan polling** untuk melihat langkah singkat.
3. Isi kolom berikut dengan informasi dari pengelola server inbox.

| Kolom | Contoh | Kegunaan |
| --- | --- | --- |
| Inbox URL | `https://inbox.example.com` | Ganti dengan alamat HTTPS server Anda. Notify menambahkan `/api/inbox` secara otomatis. |
| Inbox token | Token baca privat dari server | Gunakan token yang diizinkan membaca dan mengonfirmasi pesan. |
| Route | `default` | Nama antrean yang sama dengan tujuan pengirim. Bisa juga `order/paid`. |
| Interval polling | `5` | Waktu tunggu dalam detik, dari 2 hingga 300. Interval pendek memakai lebih banyak baterai dan data. |

4. Aktifkan **Polling inbox**. Tunggu sampai waktu pemeriksaan terakhir muncul.
5. Kirim pesan melalui server inbox ke rute yang sama. Jika server memakai jalur standar, salin URL **Webhook publik** dari menu Polling. Ikuti aturan autentikasi pengirim dari penyedia server. Jangan bagikan token baca.
6. Periksa **Riwayat**. Untuk berhenti, matikan polling. Matikan juga server di **Jaringan** jika sudah tidak dibutuhkan.

## Uji server inbox

Untuk memeriksa antrean dari terminal, isi variabel lingkungan `INBOX_URL` dan `INBOX_TOKEN` secara privat. Matikan polling sementara agar ponsel tidak lebih dulu mengambil pesan uji.

```sh
curl -i "$INBOX_URL/api/inbox?route=default&limit=20" \
  -H "X-Inbox-Token: $INBOX_TOKEN" \
  -H "Authorization: Bearer $INBOX_TOKEN"
```

Contoh respons HTTP 200 untuk satu pesan yang menunggu di server

```json
{"events":[{"id":"evt-1","route":"default","payload":"{\"title\":\"Pesanan\",\"message\":\"Pembayaran diterima\"}"}]}
```

Nyalakan polling kembali. Notify memproses setiap pesan yang memiliki ID, menyimpannya ke Riwayat, lalu mengirim konfirmasi ke `POST /api/inbox/ack` dengan kedua header token dan badan JSON `{"route":"default","ids":["evt-1"]}`. Server sebaiknya mengembalikan `{"acked":1}` dan menghapus ID tersebut dari antrean aktif.

## Jika pesan belum masuk

- **401 atau 403** — Periksa token baca dan hak akses rute.
- **404** — Pastikan server memiliki API inbox. Gunakan URL dasar tanpa `/api/webhook`.
- **200 dengan `{"events":[]}`** — Server dapat dihubungi. Periksa rute pengirim dan coba kirim pesan baru.
- **Pesan berulang** — Periksa apakah server menerima konfirmasi dan menghapus ID pesan dari antrean.
- **Waktu pemeriksaan berhenti berubah** — Ketuk **Lanjutkan polling** jika tersedia. Periksa jaringan dan pembatasan baterai Android.
- **Pesan ada di Riwayat tetapi tidak tampil** — Periksa izin notifikasi dan pengaturan suara Android.
